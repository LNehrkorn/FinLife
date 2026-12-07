import { useState } from 'react'
import { api, type Person } from '../api/client'
import { Portrait } from '../art/Portrait'
import { Choice } from '../components/Modal'
import { Tabs } from '../components/Tabs'
import { optionHint } from '../format'
import type { PanelProps } from './types'

const ROLES: Record<Person['role'], string> = {
  MOTHER: 'Mutter',
  FATHER: 'Vater',
  SIBLING: 'Geschwister',
  CLASSMATE: 'Klasse',
  COLLEAGUE: 'Arbeit',
  FRIEND: 'Freund:in',
}

const TABS: { label: string; roles: Person['role'][] }[] = [
  { label: 'Familie', roles: ['MOTHER', 'FATHER', 'SIBLING'] },
  { label: 'Klasse', roles: ['CLASSMATE'] },
  { label: 'Arbeit', roles: ['COLLEAGUE'] },
  { label: 'Freunde', roles: ['FRIEND'] },
]

export const Row = ({ person, onClick }: { person: Person; onClick?: () => void }) => (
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
  const [selected, setSelected] = useState<number | null>(null)
  const person = game.people.find((p) => p.id === selected)

  if (person)
    return (
      <>
        <Row person={person} />
        {person.actions.map((action) => (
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

  const list = (roles: Person['role'][]) => {
    const people = game.people.filter((p) => roles.includes(p.role))
    return people.length ? (
      people.map((p) => <Row key={p.id} person={p} onClick={() => setSelected(p.id)} />)
    ) : (
      <p className="sub">Hier ist gerade niemand.</p>
    )
  }
  return (
    <>
      <p>
        Gemeinsame Zeit stärkt eure Beziehung. Wer sich nicht meldet, entfernt sich langsam. Aus Klasse und Arbeit
        kannst du Leuten Freundschaft anbieten, je enger ihr seid, desto eher sagen sie ja.
      </p>
      <Tabs tabs={TABS.map(({ label, roles }) => ({ label, content: list(roles) }))} />
    </>
  )
}
