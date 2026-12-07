import type { Game } from '../api/client'
import type { Change } from '../useGame'

export type PanelProps = { game: Game; run: (change: Change) => void }
