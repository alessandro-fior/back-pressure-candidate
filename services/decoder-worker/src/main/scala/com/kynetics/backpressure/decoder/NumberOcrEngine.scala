package com.kynetics.backpressure.decoder

import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Path}
import java.util.Base64

import scala.jdk.CollectionConverters.*
import scala.util.Try

final case class OcrObservation(decodedNumber: Option[Int], confidence: Double, rawText: String)

trait NumberOcrEngine {
  def decode(job: WorkloadJob): OcrObservation
}

object NumberOcrEngine {
  def tesseractCli(command: String): NumberOcrEngine =
    new TesseractCliNumberOcrEngine(command)
}

private final class TesseractCliNumberOcrEngine(command: String) extends NumberOcrEngine {
  verifyCommandAvailable()

  override def decode(job: WorkloadJob): OcrObservation = {
    val inputFile = Files.createTempFile("decoder-ocr-", ".png")

    try {
      Files.write(inputFile, Base64.getDecoder.decode(job.imagePngBase64))
      val output = runTesseract(inputFile)
      parseTsv(output)
    } finally {
      Files.deleteIfExists(inputFile)
    }
  }

  private def verifyCommandAvailable(): Unit = {
    val process = new ProcessBuilder(command, "--version")
      .redirectErrorStream(true)
      .start()
    val exitCode = process.waitFor()
    if (exitCode != 0) {
      val output = new String(process.getInputStream.readAllBytes(), StandardCharsets.UTF_8).trim
      val message = if (output.nonEmpty) output else s"$command exited with code $exitCode"
      throw new IllegalStateException(s"Unable to start OCR command '$command': $message")
    }
  }

  private def runTesseract(inputFile: Path): String = {
    val process = new ProcessBuilder(
      List(
        command,
        inputFile.toString,
        "stdout",
        "--psm",
        "7",
        "--oem",
        "1",
        "-c",
        "tessedit_char_whitelist=0123456789",
        "tsv"
      ).asJava
    ).redirectErrorStream(true).start()

    val output = new String(process.getInputStream.readAllBytes(), StandardCharsets.UTF_8)
    val exitCode = process.waitFor()
    if (exitCode != 0) {
      val message = output.trim match {
        case "" => s"$command exited with code $exitCode"
        case value => value
      }
      throw new IllegalStateException(s"OCR command failed: $message")
    }
    output
  }

  private def parseTsv(tsv: String): OcrObservation = {
    val rows = tsv
      .linesIterator
      .drop(1)
      .flatMap(parseRow)
      .filter(_.text.nonEmpty)
      .toVector

    val digits = rows.flatMap(_.text.filter(_.isDigit)).mkString
    val confidence = rows.flatMap(_.confidence).headOption match {
      case Some(_) =>
        val samples = rows.flatMap(_.confidence)
        samples.sum / samples.size.toDouble / 100.0
      case None => 0.0
    }

    OcrObservation(
      decodedNumber = Try(digits.toInt).toOption.filter(_ => digits.nonEmpty),
      confidence = confidence,
      rawText = rows.map(_.text).mkString(" ").trim
    )
  }

  private def parseRow(line: String): Option[TsvRow] = {
    val parts = line.split("\t", -1)
    if (parts.length < 12) {
      None
    } else {
      val text = parts.drop(11).mkString("\t").trim
      val confidence = parts(10).toDoubleOption.filter(_ >= 0.0)
      Some(TsvRow(text = text, confidence = confidence))
    }
  }

  private final case class TsvRow(text: String, confidence: Option[Double])
}
