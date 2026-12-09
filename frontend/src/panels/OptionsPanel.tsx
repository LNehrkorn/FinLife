import type { Game } from '../api/client'
import { Art } from '../art/Art'
import { Choice, Menu } from '../components/Modal'
import { EndPanel } from './LifePanels'
import { StatsPanel } from './StatsPanel'

type Props = { game: Game; dark: boolean; onToggleTheme: () => void; onNewLife: () => void }

/** Settings and the way out of the current life, reachable at any time. */
export const OptionsPanel = ({ game, dark, onToggleTheme, onNewLife }: Props) => (
  <Menu
    items={[
      { label: 'Lebensbilanz', icon: <Art name="avatar" size={30} />, content: <EndPanel game={game} /> },
      {
        label: 'Erfolge & Statistik',
        hint: `${game.achievements.filter((a) => a.age != null).length} von ${game.achievements.length} Erfolgen`,
        icon: <Art name="star" size={30} />,
        content: <StatsPanel game={game} />,
      },
      {
        label: 'Neues Leben starten',
        hint: game.alive ? 'Das aktuelle Leben endet' : undefined,
        icon: <Art name="baby" size={30} />,
        content: (
          <>
            <p>
              {game.alive
                ? `${game.name} ist ${game.age} Jahre alt. Dieses Leben geht verloren und lässt sich nicht zurückholen.`
                : 'Ein neues Leben beginnt.'}
            </p>
            <Choice label="Ja, neu anfangen" main onClick={onNewLife} />
          </>
        ),
      },
    ]}
  >
    <Choice
      label={dark ? 'Heller Modus' : 'Dunkler Modus'}
      icon={<Art name={dark ? 'sun' : 'moon'} size={30} />}
      onClick={onToggleTheme}
    />
  </Menu>
)
