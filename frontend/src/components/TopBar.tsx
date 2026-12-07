import { Art } from '../art/Art'
import { HAIR, SHIRT } from '../art/palette'
import type { Game } from '../api/client'
import { eur } from '../format'

type Props = { game: Game; dark: boolean; onToggleTheme: () => void }

export const TopBar = ({ game, dark, onToggleTheme }: Props) => (
  <header className="top card">
    <div className="ava">
      <Art
        name={game.age < 3 ? 'baby' : 'avatar'}
        size={game.age < 3 ? 56 : 64}
        look={{ hair: HAIR[game.look % HAIR.length], shirt: SHIRT[(game.look >>> 3) % SHIRT.length] }}
      />
    </div>
    <div>
      <div className="nm">{game.name}</div>
      <div className="sub">
        {game.age} Jahre · {game.alive ? game.stage : 'verstorben'}
      </div>
    </div>
    <button className="mode" onClick={onToggleTheme} aria-label="Hell oder dunkel">
      <Art name={dark ? 'sun' : 'moon'} size={26} />
    </button>
    <div className="cash">
      <div className="sub">Konto</div>
      <div className={`amt${game.moneyCents < 0 ? ' neg' : ''}`}>{eur(game.moneyCents)}</div>
    </div>
  </header>
)
