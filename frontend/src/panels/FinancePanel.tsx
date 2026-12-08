import { useState } from 'react'
import { api, type Game } from '../api/client'
import { Choice, Menu } from '../components/Modal'
import { eur } from '../format'
import { InsurancePanel } from './DoctorPanel'
import { InvestPanel } from './InvestPanel'
import { PensionPanel, ProvisionPanel } from './PensionPanel'
import type { PanelProps } from './types'

type Line = Game['budget'][number]

const percent = (rate: number) => `${(rate * 100).toFixed(1).replace('.', ',')} %`

const sum = (lines: Line[]) => lines.reduce((total, line) => total + line.monthlyCents, 0)

const Lines = ({ lines, total }: { lines: Line[]; total: string }) => (
  <table className="bud">
    <tbody>
      {lines.map((line) => (
        <tr key={line.label}>
          <td>{line.label}</td>
          <td>{eur(line.monthlyCents)}</td>
        </tr>
      ))}
      <tr>
        <td>{total}</td>
        <td>{eur(sum(lines))}</td>
      </tr>
    </tbody>
  </table>
)

const Overview = ({ game }: { game: Game }) => {
  const monthly = sum(game.budget)
  const debt = game.finance.loans.reduce((total, loan) => total + loan.balanceCents, 0)
  const home = game.finance.homes.find((h) => h.current)
  return (
    <table className="bud plain">
      <tbody>
        <tr>
          <td>Kontostand</td>
          <td>{eur(game.moneyCents)}</td>
        </tr>
        <tr>
          <td>Vermögen abzüglich Schulden</td>
          <td>{eur(game.estate.valueCents)}</td>
        </tr>
        <tr>
          <td>Pro Monat übrig</td>
          <td className={monthly < 0 ? 'neg' : ''}>{eur(monthly)}</td>
        </tr>
        <tr>
          <td>Pro Jahr übrig</td>
          <td>{eur(monthly * 12)}</td>
        </tr>
        <tr>
          <td>Wohnen</td>
          <td>{home?.name ?? 'bei den Eltern'}</td>
        </tr>
        <tr>
          <td>Depot</td>
          <td>{eur(game.finance.depot.valueCents)}</td>
        </tr>
        <tr>
          <td>Schulden</td>
          <td>{eur(debt)}</td>
        </tr>
        <tr>
          <td>Schufa</td>
          <td>
            {game.finance.creditScore} ({game.finance.creditLabel})
          </td>
        </tr>
        <tr>
          <td>Wirtschaft</td>
          <td>
            {game.economy.phase}, Inflation {percent(game.economy.inflation)}
          </td>
        </tr>
        <tr>
          <td>Preise seit deiner Geburt</td>
          <td>+{percent(game.economy.priceLevel - 1)}</td>
        </tr>
      </tbody>
    </table>
  )
}

const after = (cents?: number | null) =>
  cents == null ? null : cents >= 0 ? `danach bleiben ${eur(cents)} im Monat` : `danach fehlen ${eur(-cents)} im Monat`

type Home = Game['finance']['homes'][number]

/** Buy outright or with a mortgage, to live in or to let. */
const Purchase = ({ h, run, letOld }: { h: Home; run: PanelProps['run']; letOld: boolean }) => (
  <>
    <p>
      {h.description} Kaufpreis {eur(h.price * 100)}, dazu {eur(h.monthly * 100)} Hausgeld im Monat. Ziehst du wieder
      aus, wird sie verkauft und eine Restschuld abgelöst.
    </p>
    <Choice
      main
      label="Bar kaufen"
      hint={[`${eur(h.cashUpfront * 100)} mit Nebenkosten · keine Rate`, h.cashBlocker ?? after(h.cashLeftMonthlyCents)]
        .filter(Boolean)
        .join(' · ')}
      disabled={!!h.cashBlocker}
      onClick={() => run((id) => api.moveTo(id, h.id, true, letOld))}
    />
    <Choice
      label="Finanzieren"
      hint={[
        `${eur(h.upfront * 100)} Eigenkapital und Nebenkosten · Rate ${eur(h.mortgageRate ?? 0)} im Monat`,
        h.blocker ?? after(h.leftMonthlyCents),
      ]
        .filter(Boolean)
        .join(' · ')}
      disabled={!!h.blocker}
      onClick={() => run((id) => api.moveTo(id, h.id, false, letOld))}
    />
    <h3>Als Kapitalanlage vermieten</h3>
    <p>
      Du bleibst wohnen, wo du bist. Mieter zahlen {eur(h.rentMonthly * 100)} im Monat, du zahlst das Hausgeld und
      Steuern auf den Überschuss. Manchmal steht sie leer oder muss repariert werden, dafür steigt ihr Wert mit den
      Preisen.
    </p>
    <Choice
      label="Bar kaufen und vermieten"
      hint={h.letCashBlocker ?? `${eur(h.cashUpfront * 100)} mit Nebenkosten · keine Rate`}
      disabled={!!h.letCashBlocker}
      onClick={() => run((id) => api.buyToLet(id, h.id, true))}
    />
    <Choice
      label="Finanzieren und vermieten"
      hint={h.letBlocker ?? `${eur(h.upfront * 100)} Eigenkapital · Rate ${eur(h.mortgageRate ?? 0)} im Monat`}
      disabled={!!h.letBlocker}
      onClick={() => run((id) => api.buyToLet(id, h.id, false))}
    />
  </>
)

const Homes = ({ game, run }: PanelProps) => {
  const [letOld, setLetOld] = useState(false)
  const current = game.finance.homes.find((h) => h.current)
  const rentals = game.finance.homes.filter((h) => h.kind === 'RENT')
  const properties = game.finance.homes.filter((h) => h.kind === 'BUY' && !h.current && !h.let)
  const owned = game.finance.homes.filter((h) => h.let)
  return (
    <Menu
      items={properties.map((h) => ({
        label: h.name,
        hint: `${eur(h.price * 100)} · ${h.cashBlocker && h.blocker && h.letBlocker ? 'noch nicht leistbar' : 'bar oder finanziert'}`,
        content: <Purchase h={h} run={run} letOld={letOld} />,
      }))}
    >
      <p>
        Du wohnst {current?.name ?? 'bei deinen Eltern, mietfrei'}
        {current?.kind === 'BUY' &&
          ` und sie gehört dir${current.debtCents ? `, Restschuld ${eur(current.debtCents)}` : ', schuldenfrei'}`}
        . Eine WG ist am günstigsten. Kaufen kannst du bar oder mit Eigenkapital und einem Einkommen, dem die Bank
        vertraut.
      </p>
      {rentals.map((h) => (
        <Choice
          key={h.id}
          label={`Mieten: ${h.name}`}
          hint={[h.description, `${eur(h.monthly * 100)} warm im Monat`, h.blocker ?? after(h.leftMonthlyCents)]
            .filter(Boolean)
            .join(' · ')}
          disabled={!!h.blocker}
          onClick={() => run((id) => api.moveTo(id, h.id, false, letOld))}
        />
      ))}
      {current?.kind === 'BUY' && (
        <Choice
          label={letOld ? 'Beim Umzug: vermieten' : 'Beim Umzug: verkaufen'}
          hint={
            letOld
              ? `Mieter zahlen ${eur(current.rentMonthly * 100)} im Monat. Tippen, um stattdessen zu verkaufen.`
              : 'Der Erlös löst die Restschuld ab. Tippen, um stattdessen zu vermieten.'
          }
          onClick={() => setLetOld(!letOld)}
        />
      )}
      {current && (
        <Choice
          label={
            current.kind === 'BUY'
              ? `${letOld ? 'Vermieten' : 'Verkaufen'} und zurück zu den Eltern`
              : 'Zurück zu den Eltern'
          }
          hint="Spart Miete und Alltagskosten."
          onClick={() => run((id) => api.moveHome(id, letOld))}
        />
      )}
      {owned.length > 0 && <h3>Vermietet</h3>}
      {owned.map((h) => (
        <Choice
          key={h.id}
          label={`Verkaufen: ${h.name}`}
          hint={[
            h.vacant ? 'steht gerade leer' : `Miete ${eur(h.rentMonthly * 100)} im Monat`,
            `Wert ${eur(h.price * 100)}`,
            h.debtCents ? `Restschuld ${eur(h.debtCents)}` : 'schuldenfrei',
          ].join(' · ')}
          onClick={() => run((id) => api.sellRental(id, h.id))}
        />
      ))}
      <h3>Immobilien kaufen</h3>
    </Menu>
  )
}

const Cars = ({ game, run }: PanelProps) => (
  <>
    {game.finance.cars.map((c) =>
      c.owned ? (
        <Choice
          key={c.id}
          main
          label={`Verkaufen: ${c.name}`}
          hint="Bringt die Hälfte des Neupreises."
          onClick={() => run(api.sellCar)}
        />
      ) : (
        <Choice
          key={c.id}
          label={c.name}
          hint={
            c.blocker ??
            `${c.description} · ${eur(c.price * 100)} · ${eur(c.monthly * 100)} im Monat für Versicherung, Sprit und Werkstatt`
          }
          disabled={!!c.blocker}
          onClick={() => run((id) => api.buyCar(id, c.id))}
        />
      ),
    )}
  </>
)

const Loans = ({ game, run }: PanelProps) => (
  <>
    <p>
      Schufa-Score {game.finance.creditScore} von 100 ({game.finance.creditLabel}). Je besser er ist, desto günstiger
      leihen dir Banken Geld, unter 40 gibt dir keine mehr Kredit. Pünktlich zahlen und nie ins Minus rutschen hebt ihn,
      jeder neue Kredit kostet ein paar Punkte.
    </p>
    {game.finance.loans.map((loan, i) => (
      <Choice
        key={loan.name}
        main
        label={`Ablösen: ${loan.name}`}
        hint={`Restschuld ${eur(loan.balanceCents)} · Rate ${eur(loan.monthlyCents)} · Zins ${percent(loan.rate)}`}
        onClick={() => run((id) => api.repay(id, i))}
      />
    ))}
    <h3>Kredit aufnehmen</h3>
    {game.finance.loanOffers.map((o) => (
      <Choice
        key={o.id}
        label={`${o.name}: ${eur(o.amount * 100)}`}
        hint={
          o.blocker ??
          `${o.description} · ${o.years} Jahre · Zins ${percent(o.rate)} · Rate ${eur(o.monthlyCents)} im Monat · zurück insgesamt ${eur(o.monthlyCents * o.years * 12)}`
        }
        disabled={!!o.blocker}
        onClick={() => run((id) => api.borrow(id, o.id))}
      />
    ))}
  </>
)

/** Who gets what you leave behind. */
const Testament = ({ game, run }: PanelProps) => {
  const { heirs, heir, valueCents } = game.estate
  if (!heirs.length)
    return (
      <p>
        Dein Vermögen nach Abzug aller Schulden: {eur(valueCents)}. Ohne Kinder gibt es niemanden, der dein Erbe antritt
        und als nächste Generation weiterspielt.
      </p>
    )
  return (
    <>
      <p>
        Dein Vermögen nach Abzug aller Schulden: {eur(valueCents)}. Stirbst du, spielst du als eines deiner Kinder
        weiter. Jedes Kind hat einen Freibetrag, darüber fällt Erbschaftsteuer an.
      </p>
      <Choice
        main={heir == null}
        label="Zu gleichen Teilen"
        hint={heir == null ? 'So steht es im Testament.' : 'Alle Kinder erben gleich viel.'}
        onClick={() => run((id) => api.bequeath(id, null))}
      />
      {heirs.map((h) => (
        <Choice
          key={h.id}
          main={heir === h.id}
          label={`Alles an ${h.name}`}
          hint={`${heir === h.id ? 'So steht es im Testament. ' : ''}Bekäme heute ${eur(h.grossCents - h.taxCents)} netto.`}
          onClick={() => run((id) => api.bequeath(id, h.id))}
        />
      ))}
    </>
  )
}

export const FinancePanel = ({ game, run }: PanelProps) => {
  const income = game.budget.filter((l) => l.kind !== 'COST' && l.kind !== 'SAVING')
  const costs = game.budget.filter((l) => l.kind === 'COST' || l.kind === 'SAVING')
  const home = game.finance.homes.find((h) => h.current)
  const car = game.finance.cars.find((c) => c.owned)
  return (
    <Menu
      items={[
        {
          label: 'Budget',
          hint: 'Einkommen und Ausgaben im Monat',
          content: (
            <Menu
              items={[
                {
                  label: 'Einkommen',
                  hint: eur(sum(income)),
                  content: income.length ? <Lines lines={income} total="Netto" /> : <p>Noch kein Einkommen.</p>,
                },
                {
                  label: 'Ausgaben',
                  hint: eur(sum(costs)),
                  content: costs.length ? (
                    <Lines lines={costs} total="Summe" />
                  ) : (
                    <p>Keine festen Ausgaben. Danke, Mama und Papa!</p>
                  ),
                },
              ]}
            />
          ),
        },
        {
          label: 'Wohnen & Auto',
          hint: [home?.name ?? 'bei den Eltern', car?.name].filter(Boolean).join(' · '),
          content: (
            <Menu
              items={[
                { label: 'Wohnen', content: <Homes game={game} run={run} /> },
                { label: 'Auto', content: <Cars game={game} run={run} /> },
              ]}
            />
          ),
        },
        {
          label: 'Kredite',
          hint: game.finance.loans.length ? `${game.finance.loans.length} laufend` : 'Geld leihen',
          content: <Loans game={game} run={run} />,
        },
        { label: 'Versicherung', hint: 'Krankenversicherung', content: <InsurancePanel game={game} run={run} /> },
        {
          label: 'Investieren',
          hint: `Depot ${eur(game.finance.depot.valueCents)}`,
          content: <InvestPanel game={game} run={run} />,
        },
        {
          label: 'Rente & Vorsorge',
          hint: 'Gesetzliche Rente und private Vorsorge',
          content: (
            <Menu
              items={[
                ...(game.age >= 18
                  ? [{ label: 'Gesetzliche Rente', content: <PensionPanel game={game} run={run} /> }]
                  : []),
                { label: 'Private Vorsorge', content: <ProvisionPanel game={game} run={run} /> },
              ]}
            />
          ),
        },
        {
          label: 'Testament',
          hint: game.estate.heirs.length ? `Vermögen ${eur(game.estate.valueCents)}` : 'Noch keine Kinder',
          content: <Testament game={game} run={run} />,
        },
      ]}
    >
      <Overview game={game} />
    </Menu>
  )
}
