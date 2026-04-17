package com.kynetics.backpressure.decoder

import java.awt.image.BufferedImage
import java.awt.{Color, Font, RenderingHints}
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.util.Base64
import javax.imageio.ImageIO

import org.junit.jupiter.api.Assertions.{assertEquals, assertTrue}
import org.junit.jupiter.api.{Assumptions, Test}

final class TesseractCliNumberOcrEngineTest {
  @Test
  def decodesRenderedDigitsWithRealTesseract(): Unit = {
    Assumptions.assumeTrue(isCommandAvailable("tesseract"), "tesseract not installed on host")

    val engine = NumberOcrEngine.tesseractCli("tesseract")
    val job = WorkloadJob(
      jobId = "ocr-test",
      scenarioId = "ocr-test",
      sequence = 1,
      expectedNumber = 527,
      imagePngBase64 = renderPngBase64(527, width = 160, height = 72),
      createdAt = Instant.now().toString
    )

    val observation = engine.decode(job)

    assertEquals(Some(527), observation.decodedNumber)
    assertTrue(observation.confidence >= 0.0 && observation.confidence <= 1.0)
    assertTrue(observation.rawText.nonEmpty)
  }

  private def isCommandAvailable(command: String): Boolean =
    try {
      val process = new ProcessBuilder(command, "--version").redirectErrorStream(true).start()
      process.waitFor() == 0
    } catch {
      case _: Throwable => false
    }

  private def renderPngBase64(number: Int, width: Int, height: Int): String = {
    val image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
    val graphics = image.createGraphics()

    try {
      graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
      graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
      graphics.setColor(Color.WHITE)
      graphics.fillRect(0, 0, width, height)
      graphics.setColor(new Color(16, 16, 16))
      graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 54))

      val label = number.toString
      val metrics = graphics.getFontMetrics
      val x = (width - metrics.stringWidth(label)) / 2
      val y = ((height - metrics.getHeight) / 2) + metrics.getAscent
      graphics.drawString(label, math.max(4, x), math.max(metrics.getAscent, y))
    } finally {
      graphics.dispose()
    }

    val output = new ByteArrayOutputStream()
    ImageIO.write(image, "png", output)
    Base64.getEncoder.encodeToString(output.toByteArray)
  }
}
