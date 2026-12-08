import { api, type Person } from '../api/client'
import { Portrait } from '../art/Portrait'
import { Choice, Menu } from '../components/Modal'
import { optionHint } from '../format'
import type { PanelProps } from './types'

const ROLES: Record<Person['role'], string> = {
  MOTHER: 'Mutter',
  FATHER: 'Vater',
  SIBLING: 'Geschwister',
  CLASSMATE: 'Klasse',
  COLLEAGUE: 'Arbeit',
  FRIEND: 'Freund:in',
  PARTNER: 'Partner:in',
  SPOUSE: 'Ehepartner:in',
  CHILD: 'Kind',
}

const GROUPS: { label: string; roles: Person['role'][] }[] = [
  { label: 'Beziehung', roles: ['PARTNER', 'SPOUSE'] },
  { label: 'Familie', roles: ['CHILD', 'MOTHER', 'FATHER', 'SIBLING'] },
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

/** A list of people; each opens a screen with what you can do together. */
export const People = ({ people, run }: { people: Person[]; run: PanelProps['run'] }) => (
  <Menu
    items={people.map((person) => ({
      id: `person-${person.id}`,
      label: person.name,
      row: (open) => <Row person={person} onClick={open} />,
      content: (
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
        </>
      ),
    }))}
  >
    {!people.length && <p className="sub">Hier ist gerade niemand.</p>}
  </Menu>
)

export const PeoplePanel = ({ game, run }: PanelProps) => (
  <Menu
    items={GROUPS.map(({ label, roles }) => ({
      label,
      people: game.people
        .filter((p) => roles.includes(p.role))
        .sort((a, b) => roles.indexOf(a.role) - roles.indexOf(b.role)),
    }))
      .filter(({ people }) => people.length)
      .map(({ label, people }) => ({
        label,
        hint: `${people.length} ${people.length === 1 ? 'Person' : 'Personen'}`,
        content: <People people={people} run={run} />,
      }))}
  >
    <p>
      Gemeinsame Zeit stärkt eure Beziehung. Wer sich nicht meldet, entfernt sich langsam. Aus Klasse und Arbeit kannst
      du Leuten Freundschaft anbieten, je enger ihr seid, desto eher sagen sie ja. Ab 16 kannst du Leute nach einem Date
      fragen. Vernachlässigte Partner gehen eher fremd.
    </p>
  </Menu>
)
