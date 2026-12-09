import { api } from '../api/client'
import { Choice } from '../components/Modal'
import { eur } from '../format'
import type { PanelProps } from './types'

/** Your own company: found one, hire and fire, sell it. Profit or loss comes at the end of each year. */
export const BusinessPanel = ({ game, run }: PanelProps) => {
  const { current, types } = game.business
  // Often every type is blocked for the same reason (e.g. still employed): say it once, not on each.
  const common = types.length > 0 && types.every((t) => t.blocker === types[0].blocker) ? types[0].blocker : null
  if (!current)
    return (
      <>
        <p>
          Selbstständig verdienst du kein festes Gehalt: Am Jahresende bleibt Gewinn oder Verlust, je nach Talent,
          Einsatz, Team, Glück und Konjunktur. Rente zahlt dafür niemand ein. Zwei Verlustjahre mit leerem Konto
          bedeuten Insolvenz.
        </p>
        {common && <p className="res bad">{common}</p>}
        {types.map((t) => (
          <Choice
            key={t.id}
            label={`Gründen: ${t.name}`}
            hint={[
              !common && t.blocker,
              t.description,
              `Startkapital ${eur(t.startCost * 100)}`,
              `${t.weeklyHours} Std./Woche`,
              t.requires && `braucht ${t.requires}`,
            ]
              .filter(Boolean)
              .join(' · ')}
            disabled={!!t.blocker}
            onClick={() => run((id) => api.found(id, t.id))}
          />
        ))}
      </>
    )
  return (
    <>
      <table className="bud plain">
        <tbody>
          <tr>
            <td>Firma</td>
            <td>
              {current.name}, seit {game.age - current.since ? `${game.age - current.since} Jahren` : 'diesem Jahr'}
            </td>
          </tr>
          <tr>
            <td>Team</td>
            <td>
              {current.employees} von {current.maxEmployees} Leuten
            </td>
          </tr>
          <tr>
            <td>{current.lastProfit < 0 ? 'Verlust letztes Jahr' : 'Gewinn letztes Jahr'}</td>
            <td className={current.lastProfit < 0 ? 'neg' : ''}>{eur(current.lastProfit * 100)}</td>
          </tr>
          <tr>
            <td>Verkaufswert</td>
            <td>{eur(current.value * 100)}</td>
          </tr>
          <tr>
            <td>Deine Arbeitszeit</td>
            <td>{current.weeklyHours} Std./Woche</td>
          </tr>
        </tbody>
      </table>
      <Choice
        main
        label="Jemanden einstellen"
        hint={`${eur(current.wage * 100)} brutto im Monat plus 20 % Arbeitgeberanteil · bringt Umsatz und nimmt dir 3 Std. pro Woche ab`}
        disabled={current.employees >= current.maxEmployees}
        onClick={() => run((id) => api.staff(id, 1))}
      />
      <Choice
        label="Jemanden entlassen"
        hint="Spart Lohn, kostet Umsatz."
        disabled={current.employees === 0}
        onClick={() => run((id) => api.staff(id, -1))}
      />
      <Choice
        label={current.value > 0 ? 'Firma verkaufen' : 'Firma abmelden'}
        hint={
          current.value > 0
            ? `Ein Käufer zahlt drei Jahresgewinne: ${eur(current.value * 100)}.`
            : 'Ohne Gewinn zahlt niemand etwas für die Firma.'
        }
        onClick={() => run(api.sellBusiness)}
      />
    </>
  )
}
