import { useState } from 'react'
import { api, type Game } from '../api/client'
import { Choice } from '../components/Modal'
import { eur } from '../format'
import type { PanelProps } from './types'

/** Net income today: what you earn minus taxes and contributions, per month in cents. */
const net = (game: Game) =>
  game.budget.filter((l) => l.kind === 'EARNED' || l.kind === 'TAX').reduce((sum, l) => sum + l.monthlyCents, 0)

export const PensionPanel = ({ game, run }: PanelProps) => {
  const { pension } = game
  const privatePayout = pension.products.reduce((sum, p) => sum + p.payout, 0)
  if (pension.retiredAt != null)
    return (
      <p>
        Im Ruhestand seit {pension.retiredAt}. Gesetzliche Rente {eur(pension.now * 100)} brutto
        {privatePayout > 0 && `, dazu ${eur(privatePayout * 100)} aus privater Vorsorge`} im Monat.
      </p>
    )
  const gap = net(game) - pension.expected * 100
  const early = game.age < pension.regularAge
  return (
    <>
      <table className="bud">
        <tbody>
          <tr>
            <td>Rentenpunkte</td>
            <td>{pension.points.toFixed(1).replace('.', ',')}</td>
          </tr>
          <tr>
            <td>Rente, wenn du so weiterarbeitest, mit {pension.regularAge}</td>
            <td>{eur(pension.expected * 100)}</td>
          </tr>
          <tr>
            <td>Dein Netto heute</td>
            <td>{eur(net(game))}</td>
          </tr>
          <tr>
            <td>Rentenlücke</td>
            <td className={gap > 0 ? 'neg' : ''}>{gap > 0 ? eur(gap) : 'keine'}</td>
          </tr>
        </tbody>
      </table>
      <p>
        Jedes Jahr mit Durchschnittsverdienst bringt einen Punkt. Die Lücke schließt du mit Vorsorge in den Finanzen.
      </p>
      {(['PLAN', 'LUMP_SUM'] as const).map((payout) => (
        <Choice
          key={payout}
          main={!early && payout === 'PLAN'}
          label={payout === 'PLAN' ? 'In Rente gehen, Vorsorge als Monatsrente' : 'In Rente gehen, Vorsorge auf einmal'}
          hint={
            pension.retireBlocker ??
            `${eur(pension.now * 100)} gesetzliche Rente brutto${early ? `, mit Abschlag weil vor ${pension.regularAge}` : ''}`
          }
          disabled={!!pension.retireBlocker}
          onClick={() => run((id) => api.retire(id, payout))}
        />
      ))}
    </>
  )
}

/** Private pension contracts: pay in monthly, see what they are worth. */
export const ProvisionPanel = ({ game, run }: PanelProps) => {
  const [euros, setEuros] = useState(100)
  if (game.age < 18) return <p>Vorsorgeverträge gibt es ab 18.</p>
  return (
    <>
      <label className="amount">
        Monatlich
        <input type="number" min={0} value={euros} onChange={(e) => setEuros(Math.max(0, Number(e.target.value)))} />€
      </label>
      {game.pension.products.map((p) => (
        <div className="prod" key={p.id}>
          <div>
            <b>{p.name}</b>
            <small>{p.description}</small>
            {p.valueCents > 0 && <small>Wert: {eur(p.valueCents)}</small>}
            {p.monthly > 0 && <small>Du zahlst {eur(p.monthly * 100)} im Monat.</small>}
            {p.payout > 0 && <small>Zahlt dir {eur(p.payout * 100)} im Monat.</small>}
          </div>
          {game.pension.retiredAt == null && (
            <div className="trade">
              <button onClick={() => run((id) => api.provide(id, p.id, euros))}>{euros} € monatlich</button>
              {p.monthly > 0 && <button onClick={() => run((id) => api.provide(id, p.id, 0))}>Beitragsfrei</button>}
              {p.kind === 'INSURANCE' && p.valueCents > 0 && (
                <button onClick={() => run((id) => api.cancelProvision(id, p.id))}>Kündigen</button>
              )}
            </div>
          )}
        </div>
      ))}
    </>
  )
}
