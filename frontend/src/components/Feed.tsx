import { useEffect, useRef } from 'react'
import type { Game } from '../api/client'
import { readable } from '../format'

const TONE = { GOOD: 'good', BAD: 'bad', NEUTRAL: '' }

/** The life story, grouped by age, newest at the bottom. */
export const Feed = ({ feed }: { feed: Game['feed'] }) => {
  const ref = useRef<HTMLElement>(null)
  useEffect(() => {
    ref.current?.scrollTo({ top: ref.current.scrollHeight })
  }, [feed.length])
  const years = Map.groupBy(feed, (entry) => entry.age)
  return (
    <main className="feed card" ref={ref} aria-live="polite">
      {[...years].map(([age, entries]) => (
        <section key={age}>
          <h3>{age ? `Mit ${age}` : 'Geburt'}</h3>
          {entries.map((entry, i) => (
            <p key={i} className={TONE[entry.tone]}>
              {readable(entry.text)}
            </p>
          ))}
        </section>
      ))}
    </main>
  )
}
