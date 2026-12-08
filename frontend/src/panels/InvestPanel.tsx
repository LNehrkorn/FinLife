import { useState } from 'react'
import { api, type Game } from '../api/client'
import { Menu } from '../components/Modal'
import { eur } from '../format'
import type { PanelProps } from './types'

type Product = Game['finance']['depot']['products'][number]
type Kind = Product['kind']

/** Price history as a tiny line, green when it ends above where it started. */
export const Sparkline = ({ history }: { history: number[] }) => {
  const max = Math.max(...history, 1)
  const step = 100 / Math.max(history.length - 1, 1)
  const points = history.map((p, i) => `${(i * step).toFixed(1)},${(30 - (p / max) * 28).toFixed(1)}`).join(' ')
  const up = history[history.length - 1] >= history[0]
  return (
    <svg className="spark" viewBox="0 0 100 32" preserveAspectRatio="none" aria-hidden="true">
      <polyline points={points} fill="none" stroke={up ? 'var(--mint)' : 'var(--coral)'} strokeWidth="2" />
    </svg>
  )
}

const change = (from: number, to: number) =>
  from ? `${to >= from ? '+' : ''}${(((to - from) / from) * 100).toFixed(1).replace('.', ',')} %` : ''

const Row = ({ p, euros, run }: { p: Product; euros: number; run: PanelProps['run'] }) => {
  const price = p.history[p.history.length - 1]
  return (
    <div className="prod">
      <div>
        <b>{p.name}</b>
        <small>
          {p.blocker ?? p.description}
          {p.dividend > 0 && ` · ${(p.dividend * 100).toFixed(1).replace('.', ',')} % Ausschüttung`}
          {p.history.length > 1 && ` · seit Start ${change(p.history[0], price)}`}
        </small>
        {p.valueCents > 0 && (
          <small>
            Im Depot: {eur(p.valueCents)} ({change(p.investedCents, p.valueCents)})
          </small>
        )}
        {p.monthlyPlan > 0 && <small>Sparplan: {eur(p.monthlyPlan * 100)} im Monat</small>}
      </div>
      {p.kind !== 'CASH' && <Sparkline history={p.history} />}
      <div className="trade">
        <button disabled={!!p.blocker} onClick={() => run((id) => api.buy(id, p.id, euros))}>
          Kaufen
        </button>
        {p.valueCents > 0 && <button onClick={() => run((id) => api.sell(id, p.id, euros))}>Verkaufen</button>}
        <button disabled={!!p.blocker} onClick={() => run((id) => api.plan(id, p.id, p.monthlyPlan ? 0 : euros))}>
          {p.monthlyPlan ? 'Sparplan stoppen' : 'Als Sparplan'}
        </button>
      </div>
    </div>
  )
}

export const InvestPanel = ({ game, run }: PanelProps) => {
  const [euros, setEuros] = useState(100)
  const { depot } = game.finance
  const list = (...kinds: Kind[]) =>
    depot.products.filter((p) => kinds.includes(p.kind)).map((p) => <Row key={p.id} p={p} euros={euros} run={run} />)
  const held = depot.products.filter((p) => p.valueCents > 0 || p.monthlyPlan > 0)
  return (
    <>
      <p>
        Marktlage: <b>{depot.regime}</b> · Depot {eur(depot.valueCents)}, eingezahlt {eur(depot.investedCents)}
      </p>
      <label className="amount">
        Betrag (Kauf, Verkauf oder Sparplan pro Monat)
        <input type="number" min={1} value={euros} onChange={(e) => setEuros(Math.max(1, Number(e.target.value)))} />€
      </label>
      <Menu
        items={[
          { label: 'Fonds', hint: 'Breit gestreut, ruhiger', content: list('FUND') },
          { label: 'Aktien', hint: 'Einzelne Firmen, schwankt stärker', content: list('STOCK') },
          { label: 'Anleihen & Tagesgeld', hint: 'Sicher, wenig Rendite', content: list('CASH', 'BOND') },
        ]}
      >
        {held.length ? (
          held.map((p) => <Row key={p.id} p={p} euros={euros} run={run} />)
        ) : (
          <p>
            Dein Depot ist noch leer. Breite Indexfonds sind ein guter Anfang, Gewinne über 1.000 € im Jahr kosten
            Abgeltungsteuer.
          </p>
        )}
      </Menu>
    </>
  )
}
