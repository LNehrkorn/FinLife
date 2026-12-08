import type { Game } from '../api/client'
import { Choice } from '../components/Modal'
import { STATS, eur } from '../format'

/** What hit you this year. */
export const YearPanel = ({ game }: { game: Game }) => (
  <>
    {game.feed
      .filter((entry) => entry.age === game.age && entry.tone === 'BAD' && !entry.milestone)
      .map((entry, i) => (
        <p key={i} className="res bad">
          {entry.text}
        </p>
      ))}
  </>
)

/** Where a life stands; offers a new one only once it is over and no other way in is shown. */
export const EndPanel = ({ game, onNewLife }: { game: Game; onNewLife?: () => void }) => (
  <>
    <p>
      {game.alive
        ? `${game.name} ist ${game.age} Jahre alt und hat ${eur(game.moneyCents)}.`
        : `${game.name} wurde ${game.age} Jahre alt und hinterlässt ${eur(game.moneyCents)}.`}
    </p>
    <table className="bud">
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
    {onNewLife && <Choice label="Neues Leben starten" main onClick={onNewLife} />}
  </>
)
