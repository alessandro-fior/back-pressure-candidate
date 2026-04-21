# Spiegazione Feature OCR

## Contesto

Ho confrontato questa repository con la versione originale in:

`/mnt/c/Users/Alessandro Fior/Downloads/back-pressure-candidate/back-pressure-candidate`

Dal confronto reale emerge che la feature implementata e' il passaggio da decoder simulato a OCR reale nel `decoder-worker`.

## Delta reale rispetto alla versione originale

- `DecoderRuntime.scala`: prima il decoder simulava il risultato con `simulateDecode`; ora usa un `NumberOcrEngine` reale.
- `DecoderWorkerMain.scala`: prima il servizio partiva senza OCR engine; ora inizializza Tesseract e lo passa al runtime.
- `services/decoder-worker/Dockerfile`: aggiunta installazione `tesseract-ocr`.
- `reference.conf`: aggiunta configurazione del comando Tesseract.
- `DecoderWorkerServiceTest.scala`: i test sono stati resi deterministici iniettando un OCR finto, invece di accettare il comportamento del decoder simulato.
- aggiunti `NumberOcrEngine.scala`, `TesseractCliNumberOcrEngineTest.scala`, `docs/reverse-engineering-and-ocr.md`.

## Descrizione PR GitHub

Titolo:

`Replace dummy decoder with real Tesseract OCR`

Descrizione:

```md
## What this PR does

This PR replaces the dummy recognition logic in the `decoder-worker` with real OCR using Tesseract.

The original implementation produced realistic-looking results, but it was not actually reading the generated PNG payloads. With this change, the decoder now performs real number recognition while keeping the rest of the system behavior intact.

## Why this approach

I wanted to keep the change as small and local as possible.

Instead of changing the system architecture, I integrated OCR at the same point where decoding was already happening in the worker pipeline. That lets the system keep the same three-service setup, the same APIs, and the same backpressure behavior that the dashboard is meant to show.

## Main changes

- replaced the simulated decode step in `DecoderRuntime` with real OCR-backed decoding
- introduced a `NumberOcrEngine` abstraction to keep OCR-specific logic isolated
- added a Tesseract CLI implementation for production use
- wired the OCR engine into decoder startup
- updated the decoder Docker image to install `tesseract-ocr`
- added OCR command configuration to `reference.conf`
- added documentation describing the reverse engineering work, design choices, and limitations

## Testing

I split testing into two parts:

- service tests use a deterministic fake OCR engine so queueing, metrics, and saturation behavior remain stable and easy to verify
- a dedicated integration test checks the real Tesseract-based OCR path on rendered numeric images

The real OCR test skips automatically if `tesseract` is not available on the host.

## Notes

This change keeps the existing result contract intact, including:
- `decodedNumber`
- `status`
- `confidence`
- processing metadata

It also keeps the current bounded worker pipeline and latency model, so the backpressure demo still behaves as intended.
```

## Messaggio di commit

Versione breve:

`Replace dummy decoder with real Tesseract OCR`

Versione piu' completa:

`Replace simulated decoder logic with Tesseract OCR and add tests/docs`

## Spiegazione orale da 60 secondi

"Ho iniziato confrontando il comportamento del sistema originale con il codice, perche' la richiesta non era solo far funzionare OCR ma integrarlo senza rompere l'applicazione. Ho identificato che il punto corretto era il decoder worker, dove la versione originale simulava il riconoscimento con una funzione interna. Ho sostituito quella parte con un'integrazione OCR reale usando Tesseract, introducendo una piccola astrazione per separare il motore OCR dalla pipeline del worker. Ho mantenuto invariati i contratti HTTP e il formato dei risultati, quindi `decodedNumber`, `status`, `confidence` e processing metadata restano compatibili. Ho anche preservato il comportamento di backpressure, perche' non ho riscritto la pipeline: coda limitata, parallelismo e latenza restano gli stessi. Sul lato operativo ho aggiornato il Dockerfile del decoder per installare Tesseract e ho aggiunto test piu' solidi: test di servizio con OCR deterministico e un test separato per il flusso OCR reale. Infine ho documentato il reverse engineering, le scelte fatte e i limiti residui."

## Verifica eseguita

Oggi ho verificato il repository rispetto ai file guida in root:

- `FEATURE-REQUEST.md`
- `DEVELOPMENT.md`
- `README.md`

Esito:

- la feature OCR risulta implementata nel `decoder-worker`
- la documentazione richiesta e' presente in `docs/reverse-engineering-and-ocr.md`
- la configurazione e il Dockerfile del decoder includono Tesseract
- i test del decoder risultano verdi
- il test OCR reale e' configurato per essere skippato se `tesseract` non e' disponibile sull'host

Verifica pratica:

- `tooling/scripts/doctor` non puo' completare in questa macchina perche' il daemon Docker non e' attivo
- il percorso alternativo Gradle previsto dal repository e' stato avviato con `./gradlew --no-daemon test`
- i report di test generati mostrano:
  - `DecoderWorkerServiceTest`: 3 test, 0 failure, 0 error
  - `TesseractCliNumberOcrEngineTest`: 1 test, skipped
  - `ControlPlaneApplicationTests`: 8 test, 0 failure, 0 error
  - `WorkloadGeneratorServiceTest`: 3 test, 0 failure, 0 error

Conclusione:

Non ho trovato un problema funzionale della feature da correggere oggi. Il limite emerso e' ambientale: il workflow Docker-first non e' stato eseguibile su questa macchina per assenza del daemon Docker, quindi la validazione completa di `infraUp` resta da rifare in un ambiente Docker attivo.
