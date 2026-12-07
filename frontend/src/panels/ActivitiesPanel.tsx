import { Art, type ArtName } from '../art/Art'
import { api } from '../api/client'
import { Choice } from '../components/Modal'
import { Tabs } from '../components/Tabs'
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

export const ActivitiesPanel = ({ game, run }: PanelProps) => (
  <Tabs
    tabs={[
      { label: 'Freizeit', content: <Leisure game={game} run={run} /> },
      { label: 'Sport', content: <SportPanel game={game} run={run} /> },
      { label: 'Arzt', content: <DoctorPanel game={game} run={run} /> },
    ]}
  />
)
