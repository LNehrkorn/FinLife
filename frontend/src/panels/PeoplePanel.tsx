import { useState } from 'react'
import { api, type Person } from '../api/client'
import { Portrait } from '../art/Portrait'
import { Choice } from '../components/Modal'
import { optionHint } from '../format'
import type { PanelProps } from './types'

const ROLES: Record<Person['role'], string> = {
  MOTHER: 'Mutter',
  FATHER: 'Vater',
  SIBLING: 'Geschwister',
  CLASSMATE: 'Klasse',
  FRIEND: 'Freund:in',
}

const TABS = [
  { label: 'Familie', roles: ['MOTHER', 'FATHER', 'SIBLING'] },
  { label: 'Klasse', roles: ['CLASSMATE'] },
  { label: 'Freunde', roles: ['FRIEND'] },
]

const Row = ({ person, onClick }: { person: Person; onClick?: () => void }) => (
  <button className="person" onClick={onClick} disabled={!onClick}>
    <Portrait person={person} />
    <span>
      <b>{person.name}</b>
      <small>
        {ROLES[person.role]} · {person.age} Jahre
      </small>
      <div className="bond" aria-label={`Beziehung ${person.bond} von 100`}>
        <i style={{ width: `${person.bond}%` }} />
      </div>
    </span>
  </button>
)

export const PeoplePanel = ({ game, run }: PanelProps) => {
  const [tab, setTab] = useState(0)
  const [selected, setSelected] = useState<number | null>(null)
  const person = game.people.find((p) => p.id === selected)

  if (person)
    return (
      <>
        <Row person={person} />
        {game.socialActions.map((action) => (
          <Choice
            key={action.id}
            label={action.name}
            hint={optionHint(action)}
            disabled={!!action.blocker}
            onClick={() => run((id) => api.interact(id, person.id, action.id))}
          />
        ))}
        <Choice label="Zurück" onClick={() => setSelected(null)} />
      </>
    )

  const people = game.people.filter((p) => TABS[tab].roles.includes(p.role))
  return (
    <>
      <p>
        Gemeinsame Zeit stärkt eure Beziehung. Wer sich nicht meldet, entfernt sich langsam. Aus der Klasse bleiben dir
        nach dem Schulwechsel alle mit einer Beziehung ab 50 als Freunde.
      </p>
      <div className="tabs">
        {TABS.map(({ label }, i) => (
          <button key={label} aria-pressed={i === tab} onClick={() => setTab(i)}>
            {label}
          </button>
        ))}
      </div>
      {people.map((p) => (
        <Row key={p.id} person={p} onClick={() => setSelected(p.id)} />
      ))}
      {!people.length && <p className="sub">Hier ist gerade niemand.</p>}
    </>
  )
}
