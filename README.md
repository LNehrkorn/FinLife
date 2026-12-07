# SickLIfe

Eine Lebenssimulation im Browser mit Fokus auf Geld: Du lebst Jahr für Jahr ab der Geburt, triffst Entscheidungen und
siehst, was sie mit Glücklichkeit, Gesundheit, Intelligenz, Aussehen und Stress machen.

## Spielen (Windows)

`start-finlife.bat` auf den Desktop kopieren und doppelklicken. Das Skript holt beim ersten Start das Repo nach
`%USERPROFILE%\FinLife`, danach bei jedem Start den neuesten Stand von `main`, baut das Spiel und öffnet
<http://localhost:8765>. Voraussetzung: Git und Java ab 17 (Java 21 und Node lädt der Build selbst). Die Datenbank läuft
eingebettet mit, Spielstände liegen in `%USERPROFILE%\.finlife\db`.

Auf anderen Systemen: `cd backend && ./gradlew desktop`.

## Entwickeln

```sh
docker compose up -d                      # PostgreSQL auf Port 5432
cd backend && ./gradlew :app:bootRun      # API auf http://localhost:8080
cd frontend && npm install && npm run dev # Spiel auf http://localhost:5173
```

| Ordner | Inhalt |
| --- | --- |
| `backend/engine` | Spielregeln in reinem Kotlin, ohne Framework |
| `backend/app` | Spring Boot: REST-API, Speichern in PostgreSQL (Flyway) |
| `content` | Spielinhalte als JSON: Lebensphasen, Aktivitäten, Nebenjobs, Ereignisse, Namen |
| `frontend` | React + TypeScript + Vite |
| `docs/adr` | Architekturentscheidungen |

Prüfen: `./gradlew build` (Tests, ktlint, Warnungen sind Fehler) und `npm run lint && npm test` im Frontend.
Nach API-Änderungen bei laufendem Backend `npm run gen:api`, das erzeugt `frontend/src/api/schema.d.ts`.
