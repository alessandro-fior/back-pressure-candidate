# Reverse Engineering Notes and OCR Design

## What the system does today

The repository runs a local three-service topology:

- `control-plane` owns the dashboard, the editable scenario, and orchestration.
- `workload-generator` produces numbered PNG jobs at a target rate and backs off when the decoder rejects work.
- `decoder-worker` owns bounded queueing, parallel decode capacity, recent results, and decoder-side metrics.

The backpressure demo is visible because the generator and decoder expose separate metrics:

- the generator tracks requested rate, accepted/completed submissions, and rejection-driven rate adaptation
- the decoder tracks queue depth, in-flight work, p95 latency, and rejection count

The control plane keeps those concerns separate and only forwards scenario configuration downstream. That meant the OCR feature belonged in the decoder worker, not in the generator or the UI.

## Where OCR was integrated

The previous implementation simulated recognition inside `DecoderRuntime.simulateDecode`. That was the correct seam to replace because it already sat:

- after admission and queueing
- inside the bounded worker pipeline
- before result persistence and metrics updates

The decoder now uses a `NumberOcrEngine` abstraction:

- production wiring uses a real Tesseract CLI-backed implementation
- tests inject a deterministic fake engine so queueing and saturation tests stay stable

This preserves the existing HTTP contracts and keeps the runtime topology unchanged.

## Why Tesseract CLI

I chose the local `tesseract` binary instead of a broader architecture change because it keeps the solution small:

- no cloud service
- no database
- no extra service
- reproducible in Docker by installing `tesseract-ocr` in the decoder image

The OCR engine writes the incoming PNG bytes to a temporary file, invokes Tesseract in single-line mode (`--psm 7`) with a digit whitelist, parses TSV output, and maps the recognized digits back into the existing `DecoderResult` contract.

## Mapping OCR output into the current contract

- `decodedNumber`: parsed numeric value when OCR returns digits
- `status`: `decoded` when a number is parsed, otherwise `failed`
- `confidence`: average positive TSV confidence normalized to `0.0..1.0`
- `processing.decodeLatencyMs`: configured synthetic latency plus the measured OCR runtime

Keeping the configured latency in the pipeline was deliberate. It preserves the visible backpressure and recovery dynamics already exposed by the dashboard while still making recognition real.

## Trade-offs and limitations

- Accuracy is tuned for the generated images, not for arbitrary scans.
- Confidence is derived from Tesseract TSV word confidence, so it is a practical proxy rather than a calibrated probability.
- Local host tests do not require Tesseract for the main decoder suite; only the dedicated OCR integration test uses it and skips if the binary is unavailable.
- If Tesseract is missing in production, the decoder now fails fast at startup instead of silently returning fake results.
