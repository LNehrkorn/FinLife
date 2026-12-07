# 1. Engine ohne Framework, Server als einzige Wahrheit

**Status:** angenommen (Dezember 2026)

## Kontext
Spielregeln sollen testbar, reproduzierbar (Seed) und vor Manipulation im Browser geschützt sein.

## Entscheidung
- `backend/engine`: reines Kotlin, kein Spring. Zustand ist unveränderlich (`GameState`), jede Regel ist eine Funktion
  „Zustand rein, neuer Zustand raus“. Das Jahr läuft als Kette von `YearStep`s; neue Mechaniken sind neue Steps.
- Inhalte (Aktivitäten, Jobs, Ereignisse, Lebensphasen, Namen) liegen als JSON in `/content`, nicht im Code.
- `backend/app`: Spring Boot liefert nur Laden, Speichern und HTTP. Der Zustand wird als JSONB-Snapshot pro Lebensjahr
  in PostgreSQL gespeichert.
- Das Frontend schickt nur Entscheidungen und zeigt an, was der Server zurückgibt, inklusive der Begründung, warum
  etwas gerade nicht geht.
- Spielstand pro Browser: anonyme Spieler-ID im `localStorage`, gesendet als `X-Player-Id`.

## Folgen
Ein Login kann später die anonyme ID ablösen. Für Cloudflare wird das Frontend getrennt ausgeliefert; die App braucht
dafür keine Änderung.
