import { useState } from 'react'
import { api, type Person } from '../api/client'
import { Portrait } from '../art/Portrait'
import { Choice, Menu } from '../components/Modal'
import { eur, optionHint } from '../format'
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
        {['PARTNER', 'SPOUSE'].includes(person.role) && person.income > 0 && ` · verdient ${eur(person.income * 100)}`}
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

const PREFERENCES = [
  { label: 'Frauen', female: true },
  { label: 'Männer', female: false },
  { label: 'Egal', female: null },
] as const

/** Meeting someone new: whoever you meet becomes a friend you can ask out. */
const Dating = ({ game, run }: PanelProps) => {
  const [female, setFemale] = useState<boolean | null>(null)
  return (
    <>
      <p>
        Wer dich kennenlernt, landet bei deinen Freunden. Frag dann nach einem Date. Gutes Aussehen und gute Laune
        helfen. Verheiratet teilt ihr euch Einkommen und Haushalt.
      </p>
      <div className="trade" role="group" aria-label="Wen möchtest du kennenlernen?">
        {PREFERENCES.map((p) => (
          <button key={p.label} aria-pressed={female === p.female} onClick={() => setFemale(p.female)}>
            {p.label}
          </button>
        ))}
      </div>
      {game.activities
        .filter((a) => a.kind === 'DATING')
        .map((a) => (
          <Choice
            key={a.id}
            label={a.name}
            hint={optionHint(a)}
            disabled={!!a.blocker}
            onClick={() => run((id) => api.meet(id, a.id, female))}
          />
        ))}
    </>
  )
}

export const PeoplePanel = ({ game, run }: PanelProps) => (
  <Menu
    items={[
      ...GROUPS.map(({ label, roles }) => ({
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
        })),
      ...(game.age >= 18
        ? [
            {
              label: 'Jemanden kennenlernen',
              hint: game.people.some((p) => ['PARTNER', 'SPOUSE'].includes(p.role))
                ? 'Du bist vergeben'
                : 'Bar oder Dating-App',
              content: <Dating game={game} run={run} />,
            },
          ]
        : []),
    ]}
  >
    <p>
      Gemeinsame Zeit stärkt eure Beziehung. Wer sich nicht meldet, entfernt sich langsam. Aus Klasse und Arbeit kannst
      du Leuten Freundschaft anbieten, je enger ihr seid, desto eher sagen sie ja. Ab 16 kannst du Leute nach einem Date
      fragen. Vernachlässigte Partner gehen eher fremd.
    </p>
  </Menu>
)
