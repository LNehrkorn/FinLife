import type { Game } from '../api/client'
import { Choice } from '../components/Modal'
import { STATS, eur, readable } from '../format'
import { StatsPanel } from './StatsPanel'

/** What hit you this year. */
export const YearPanel = ({ game }: { game: Game }) => (
  <>
    {game.feed
      .filter((entry) => entry.age === game.age && entry.tone === 'BAD' && !entry.milestone)
      .map((entry, i) => (
        <p key={i} className="res bad">
          {readable(entry.text)}
        </p>
      ))}
  </>
)

type EndProps = { game: Game; onNewLife?: () => void; onContinue?: (child: number) => void }

/** Where a life stands; once it is over, play on as a child or start anew. */
export const EndPanel = ({ game, onNewLife, onContinue }: EndProps) => (
  <>
    <p>
      {game.alive
        ? `${game.name} ist ${game.age} Jahre alt. Vermögen nach Abzug aller Schulden: ${eur(game.estate.valueCents)}.`
        : `${game.name} wurde ${game.age} Jahre alt und hinterlässt ${eur(game.estate.valueCents)}.`}
    </p>
    <table className="bud plain">
      <tbody>
        {STATS.map(({ key, label }) => (
          <tr key={key}>
            <td>{label}</td>
            <td>{game.stats[key]}</td>
          </tr>
        ))}
        <tr>
          <td>Freunde und Familie</td>
          <td>{game.people.length}</td>
        </tr>
      </tbody>
    </table>
    {!game.alive && <StatsPanel game={game} />}
    {game.estate.ancestors.length > 0 && (
      <>
        <h3>Deine Familie</h3>
        <table className="bud plain">
          <tbody>
            {game.estate.ancestors.map((a, i) => (
              <tr key={i}>
                <td>
                  Generation {i + 1}: {a.name}, {a.age} Jahre
                </td>
                <td>{eur(a.estate)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </>
    )}
    {onContinue &&
      game.estate.heirs.map((h) => (
        <Choice
          key={h.id}
          main
          label={`Als ${h.name} weiterspielen`}
          hint={`${h.age} Jahre · erbt ${eur(h.grossCents - h.taxCents)}${h.taxCents ? `, nach ${eur(h.taxCents)} Erbschaftsteuer` : ''}`}
          onClick={() => onContinue(h.id)}
        />
      ))}
    {onNewLife && <Choice label="Neues Leben starten" main={!game.estate.heirs.length} onClick={onNewLife} />}
  </>
)
