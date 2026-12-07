import { Art, type ArtName } from '../art/Art'
import { api } from '../api/client'
import { Choice } from '../components/Modal'
import { optionHint } from '../format'
import type { PanelProps } from './types'

const ICONS: Record<string, ArtName> = { walk: 'tree', read: 'book', meditate: 'lotus', sport: 'dumbbell' }

export const ActivitiesPanel = ({ game, run }: PanelProps) => (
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
