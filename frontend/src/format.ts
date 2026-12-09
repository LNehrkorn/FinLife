import type { ArtName } from './art/Art'
import type { Game, Option, Stat } from './api/client'

const euros = new Intl.NumberFormat('de-DE', { style: 'currency', currency: 'EUR', maximumFractionDigits: 0 })

export const eur = (cents: number) => euros.format(cents / 100)

/** Engine texts write plain numbers ("51492 €"); this adds the German thousands dots. */
export const readable = (text: string) => text.replace(/\d{4,}(?= ?€)/g, (n) => Number(n).toLocaleString('de-DE'))

/** What the bottom bar calls the school and work panel right now. */
export const careerLabel = (game: Game) =>
  game.school
    ? 'Schule'
    : game.career?.track === 'APPRENTICESHIP'
      ? 'Ausbildung'
      : game.career?.track === 'STUDY'
        ? 'Studium'
        : 'Beruf'

/** German school grade: 2,3 */
export const grade = (value: number) => value.toFixed(1).replace('.', ',')

export const STATS: { key: Stat; label: string; icon: ArtName; color: string }[] = [
  { key: 'HAPPINESS', label: 'Glücklichkeit', icon: 'smile', color: '#f5b800' },
  { key: 'HEALTH', label: 'Gesundheit', icon: 'heart', color: '#e8455a' },
  { key: 'INTELLIGENCE', label: 'Intelligenz', icon: 'bulb', color: '#4a7bf0' },
  { key: 'LOOKS', label: 'Aussehen', icon: 'star', color: '#ff6fae' },
  { key: 'STRESS', label: 'Stress', icon: 'bolt', color: '#ff8a3d' },
]

const price = (cost: number) => (cost < 0 ? `+${eur(-cost * 100)}` : cost > 0 ? eur(cost * 100) : 'kostenlos')

const left = (n?: number | null) => (n == null ? null : `noch ${n}× dieses Jahr`)

export const optionHint = (o: Option) =>
  o.blocker ?? [o.description, `${price(o.cost)} · ${o.timeCost} Zeit`, left(o.usesLeft)].filter(Boolean).join(' · ')

/** "Gesundheit +2, Stress −3" between two versions of the game. */
export const statChanges = (before: Game, after: Game) =>
  STATS.map(({ key, label }) => [label, after.stats[key] - before.stats[key]] as const)
    .filter(([, delta]) => delta)
    .map(([label, delta]) => `${label} ${delta > 0 ? '+' : '−'}${Math.abs(delta)}`)
    .join(', ')
