# SickLIfe

Eine Lebenssimulation im Browser mit Fokus auf Geld: Du lebst Jahr für Jahr ab der Geburt, triffst Entscheidungen und
siehst, was sie mit Glücklichkeit, Gesundheit, Intelligenz, Aussehen und Stress machen.

Drin sind: Schule mit Zeugnissen und Abschlüssen, Ausbildung, Studium und 25 Berufe mit Bewerbungen, Übernahme,
Gehaltsrunden, Beförderungen und Arbeitgeberwechsel, Freundschaften und
Entscheidungs-Pop-ups, Sportkarrieren in erfundenen Ligen (Basketball, Fußball, Tennis-Tour) mit Verträgen und Titeln,
ein Finanzteil mit Budget, Steuern, Wohnen, Auto, Krediten, einem simulierten Kapitalmarkt (Fonds, Aktien, Anleihen,
Tagesgeld, Sparpläne), Arzt und Krankenversicherung sowie gesetzliche Rente und private Vorsorge. Alle Firmen, Fonds,
Vereine und Ligen sind erfunden; Beträge und Steuern sind bewusst vereinfacht.

## Spielen (Windows)

Doppelklick auf `start-finlife.bat` im Repo-Ordner. Das Skript baut das Spiel aus diesem Ordner, startet es und öffnet
<http://localhost:8765>. Für den Desktop eine Verknüpfung zur Datei anlegen. Voraussetzung: Java ab 17 (Java 21 und Node
lädt der Build selbst). Die Datenbank läuft eingebettet mit, Spielstände liegen in `%USERPROFILE%\.finlife\db`.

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
| `content` | Spielinhalte und Regeln als JSON: Aktivitäten, Ereignisse, Schulen, Berufe, Wohnungen, Steuern (`taxes.json`), Markt (`markets.json`), Sport, Krankheiten, Versicherungen, Rente (`pension.json`) |
| `frontend` | React + TypeScript + Vite |
| `docs/adr` | Architekturentscheidungen |

Prüfen: `./gradlew build` (Tests, ktlint, Warnungen sind Fehler) und `npm run lint && npm test` im Frontend.
Nach API-Änderungen bei laufendem Backend `npm run gen:api`, das erzeugt `frontend/src/api/schema.d.ts`.
