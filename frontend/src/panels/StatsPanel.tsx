import type { Game } from '../api/client'
import { eur } from '../format'

/** Net worth by age as a line; below zero the area turns red. */
const WorthChart = ({ worth }: { worth: Game['worth'] }) => {
  const points = Object.entries(worth)
    .map(([age, cents]) => [Number(age), cents] as const)
    .sort((a, b) => a[0] - b[0])
  if (points.length < 2) return <p className="sub">Der Verlauf erscheint nach dem nächsten Jahr.</p>
  const [first, last] = [points[0][0], points[points.length - 1][0]]
  const values = points.map(([, c]) => c)
  const [low, high] = [Math.min(0, ...values), Math.max(1, ...values)]
  const x = (age: number) => ((age - first) / (last - first || 1)) * 300
  const y = (cents: number) => 110 - ((cents - low) / (high - low)) * 100
  const line = points.map(([age, c]) => `${x(age).toFixed(1)},${y(c).toFixed(1)}`).join(' ')
  return (
    <figure className="chart">
      <svg viewBox="0 0 300 120" preserveAspectRatio="none" role="img" aria-label="Vermögen nach Alter">
        <line x1="0" x2="300" y1={y(0)} y2={y(0)} stroke="var(--line)" strokeWidth="2" />
        <polyline points={line} fill="none" stroke="var(--hl)" strokeWidth="2.5" vectorEffect="non-scaling-stroke" />
      </svg>
      <figcaption>
        <span>{first} Jahre</span>
        <span>höchstens {eur(high)}</span>
        <span>{last} Jahre</span>
      </figcaption>
    </figure>
  )
}

/** Net worth over the life and what you have achieved so far. */
export const StatsPanel = ({ game }: { game: Game }) => {
  const reached = game.achievements.filter((a) => a.age != null)
  return (
    <>
      <h3>Vermögen</h3>
      <WorthChart worth={game.worth} />
      <h3>
        Erfolge: {reached.length} von {game.achievements.length}
      </h3>
      <ul className="goals">
        {[...reached, ...game.achievements.filter((a) => a.age == null)].map((a) => (
          <li key={a.id} className={a.age == null ? 'open' : ''}>
            <b>{a.title}</b>
            <small>
              {a.description}
              {a.age != null && ` Mit ${a.age}.`}
            </small>
          </li>
        ))}
      </ul>
    </>
  )
}
