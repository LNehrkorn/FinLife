import { Art, type ArtName } from '../art/Art'
import { api } from '../api/client'
import { Choice, Menu } from '../components/Modal'
import { eur, optionHint } from '../format'
import { DoctorPanel } from './DoctorPanel'
import { SportPanel } from './SportPanel'
import type { PanelProps } from './types'

const ICONS: Record<string, ArtName> = { walk: 'tree', read: 'book', meditate: 'lotus', sport: 'dumbbell' }

const Leisure = ({ game, run }: PanelProps) => (
  <>
    <p>Was möchtest du dieses Jahr unternehmen? Wiederholungen im selben Jahr wirken schwächer.</p>
    {game.activities
      .filter((a) => a.kind === 'LEISURE')
      .map((a) => (
        <Choice
          key={a.id}
          icon={<Art name={ICONS[a.id] ?? 'smile'} size={36} />}
          label={a.name}
          hint={optionHint(a)}
          disabled={!!a.blocker}
          onClick={() => run((id) => api.perform(id, a.id))}
        />
      ))}
  </>
)

const TRAVEL = [
  { id: 'ECONOMY', label: 'Economy', price: 1 },
  { id: 'BUSINESS', label: 'Business', price: 4 },
  { id: 'FIRST', label: 'First Class', price: 9 },
] as const

/** Destinations near to far; flights come in three classes, the better ones cost more and relax more. */
const Vacation = ({ game, run }: PanelProps) => (
  <>
    <p>
      Wohin soll es gehen? Business und First Class kosten deutlich mehr, erholen aber auch mehr. Ein Urlaub pro Ziel
      und Jahr.
    </p>
    {game.activities
      .filter((a) => a.kind === 'VACATION')
      .map((a) => (
        <div className="prod" key={a.id}>
          <div>
            <b>{a.name}</b>
            <small>{a.blocker ?? `${a.description} · ${a.timeCost} Zeit`}</small>
          </div>
          <div className="trade">
            {(a.flight ? TRAVEL : TRAVEL.slice(0, 1)).map((t) => (
              <button key={t.id} disabled={!!a.blocker} onClick={() => run((id) => api.perform(id, a.id, t.id))}>
                {a.flight ? `${t.label} ` : ''}
                {eur((a.cost + a.flight * (t.price - 1)) * 100)}
              </button>
            ))}
          </div>
        </div>
      ))}
  </>
)

/** Lotto and casino: one button per stake; the payout rate shows the house edge. */
const Gambling = ({ game, run }: PanelProps) => (
  <>
    <p>
      Glücksspiel ab 18. Auf Dauer gewinnt immer die Bank: Die Quote sagt, wie viel aller Einsätze im Schnitt
      zurückkommt. Deine Bilanz bisher: {game.gamblingCents > 0 ? '+' : ''}
      {eur(game.gamblingCents)}.
    </p>
    {game.gambles.map((g) => (
      <div className="prod" key={g.id}>
        <div>
          <b>{g.name}</b>
          <small>
            {g.blocker ??
              [
                g.description,
                `Quote ${Math.round(g.payout * 100)} %`,
                g.timeCost ? `${g.timeCost} Zeit` : null,
                g.usesLeft == null ? null : `noch ${g.usesLeft}× dieses Jahr`,
              ]
                .filter(Boolean)
                .join(' · ')}
          </small>
        </div>
        <div className="trade">
          {g.stakes.map((stake) => (
            <button
              key={stake}
              disabled={!!g.blocker || stake * 100 > game.moneyCents}
              onClick={() => run((id) => api.gamble(id, g.id, stake))}
            >
              {eur(stake * 100)}
            </button>
          ))}
        </div>
      </div>
    ))}
  </>
)

export const ActivitiesPanel = ({ game, run }: PanelProps) => {
  const { athlete } = game.sport
  return (
    <Menu
      items={[
        // A pro career lives in the Beruf tab, training included.
        ...(athlete?.pro
          ? []
          : [
              {
                label: 'Sport',
                hint: athlete && !athlete.retired ? athlete.sport : 'Im Verein anfangen',
                icon: <Art name="dumbbell" size={36} />,
                content: <SportPanel game={game} run={run} />,
              },
            ]),
        {
          label: 'Urlaub',
          hint: 'Von der Ostsee bis zu den Malediven',
          icon: <Art name="sun" size={36} />,
          content: <Vacation game={game} run={run} />,
        },
        {
          label: 'Glücksspiel',
          hint: 'Lotto, Rubbellos und Spielbank',
          icon: <Art name="coin" size={36} />,
          content: <Gambling game={game} run={run} />,
        },
        {
          label: 'Arzt',
          hint: game.health.illnesses.length ? 'Du bist krank' : 'Vorsorge und Behandlung',
          icon: <Art name="medkit" size={36} />,
          content: <DoctorPanel game={game} run={run} />,
        },
      ]}
    >
      <Leisure game={game} run={run} />
    </Menu>
  )
}
