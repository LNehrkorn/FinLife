import { Art } from '../art/Art'
import type { Game } from '../api/client'
import { STATS } from '../format'

export const StatsBar = ({ stats }: { stats: Game['stats'] }) => (
  <section className="stats card" aria-label="Werte">
    {STATS.map(({ key, label, icon, color }) => (
      <div key={key}>
        <div className="sh">
          <Art name={icon} size={22} />
          {label}
          <b>{stats[key]}</b>
        </div>
        <div className="bar" style={{ '--c': color } as React.CSSProperties}>
          <i style={{ width: `${stats[key]}%` }} />
        </div>
      </div>
    ))}
  </section>
)
