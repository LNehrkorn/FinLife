import { Art, type ArtName } from '../art/Art'
import { api } from '../api/client'
import { Choice, Menu } from '../components/Modal'
import { optionHint } from '../format'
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
