import type { Game } from '../api/client'
import { eur } from '../format'

export const BankPanel = ({ game }: { game: Game }) => {
  const monthly = game.budget.reduce((sum, line) => sum + line.monthlyCents, 0)
  return (
    <>
      <p>
        Kontostand: <b>{eur(game.moneyCents)}</b>
      </p>
      <p>Das kommt jeden Monat rein:</p>
      <table className="bud">
        <tbody>
          {game.budget.map((line) => (
            <tr key={line.label}>
              <td>{line.label}</td>
              <td>{eur(line.monthlyCents)}</td>
            </tr>
          ))}
          <tr>
            <td>Pro Monat</td>
            <td>{eur(monthly)}</td>
          </tr>
        </tbody>
      </table>
    </>
  )
}
