import type { Person } from '../api/client'
import { HAIR, SHIRT, SKIN } from './palette'

const FACE = [
  '...hhhhhh...',
  '..hhhhhhhh..',
  '..hssssssh..',
  '..ssssssss..',
  '..sesssses..',
  '..ssssssss..',
  '..scsmmscs..',
  '...ssssss...',
  '....ssss....',
  '..tttttttt..',
  '.tttttttttt.',
  '.tttttttttt.',
].map((row) => row.split(''))

/** Little pixel portrait, derived from the person's random look number. */
export const Portrait = ({ person, size = 48 }: { person: Person; size?: number }) => {
  const pick = <T,>(items: T[], shift: number) => items[(person.look >>> shift) % items.length]
  const colors: Record<string, string> = {
    h: person.age >= 65 ? '#c9c4d6' : pick(HAIR, 3),
    s: pick(SKIN, 0),
    e: '#3b3355',
    m: '#c2475a',
    c: '#ff9fb0',
    t: pick(SHIRT, 6),
  }
  const grid = FACE.map((row, y) =>
    row.map((cell, x) => (person.female && y >= 2 && y <= 8 && (x === 1 || x === 10) ? 'h' : cell)),
  )
  return (
    <svg
      className="portrait"
      viewBox="0 0 12 12"
      width={size}
      height={size}
      shapeRendering="crispEdges"
      aria-hidden="true"
    >
      {grid.flatMap((row, y) =>
        row.map(
          (cell, x) => colors[cell] && <rect key={`${x}-${y}`} x={x} y={y} width={1} height={1} fill={colors[cell]} />,
        ),
      )}
    </svg>
  )
}
