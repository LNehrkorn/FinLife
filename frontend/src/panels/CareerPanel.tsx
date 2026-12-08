import { Art } from '../art/Art'
import { api, type Game } from '../api/client'
import { Choice, Menu, type Item } from '../components/Modal'
import { eur, grade, optionHint } from '../format'
import { BusinessPanel } from './BusinessPanel'
import { People } from './PeoplePanel'
import { SportPanel } from './SportPanel'
import type { PanelProps } from './types'

type Track = Game['paths'][number]['track']

const Activities = ({ game, run, kind }: PanelProps & { kind: 'SCHOOL' | 'ODD_JOB' | 'WORK' }) =>
  game.activities
    .filter((a) => a.kind === kind)
    .map((a) => (
      <Choice
        key={a.id}
        icon={<Art name={kind === 'SCHOOL' ? 'book' : kind === 'WORK' ? 'case' : 'coin'} size={36} />}
        label={a.name}
        hint={optionHint(a)}
        disabled={!!a.blocker}
        onClick={() => run((id) => api.perform(id, a.id))}
      />
    ))

const Report = ({ school }: { school: NonNullable<Game['school']> }) => (
  <table className="bud plain">
    <tbody>
      <tr>
        <td>Schule</td>
        <td>{school.name}</td>
      </tr>
      <tr>
        <td>Notenschnitt</td>
        <td>{school.average == null ? 'noch kein Zeugnis' : grade(school.average)}</td>
      </tr>
      <tr>
        <td>Zeugnisse</td>
        <td>{school.grades.map(grade).join(' · ') || '–'}</td>
      </tr>
      <tr>
        <td>Abschluss</td>
        <td>{school.degree ? `${school.degree} mit ${school.untilAge + 1}` : 'Wechsel mit 10 je nach Noten'}</td>
      </tr>
    </tbody>
  </table>
)

const Jobs = ({ game, run }: PanelProps) => (
  <>
    <p>
      <b>
        {game.weeklyHours} von {game.weeklyCapacity} Std. pro Woche
      </b>{' '}
      sind mit Schule und Jobs belegt. Wer gestresst ist, schafft weniger.
    </p>
    <div className="meter">
      <i style={{ width: `${Math.min(100, (game.weeklyHours / game.weeklyCapacity) * 100)}%` }} />
    </div>
    <h3>Nebenjobs mit festem Lohn</h3>
    {game.sideJobs.map((job) =>
      job.active ? (
        <Choice
          key={job.id}
          main
          label={`Aufhören: ${job.name}`}
          hint={`gibt ${job.weeklyHours} Std. pro Woche frei`}
          onClick={() => run((id) => api.quitSideJob(id, job.id))}
        />
      ) : (
        <Choice
          key={job.id}
          label={job.name}
          hint={
            job.blocker ?? `${job.description} · ${job.weeklyHours} Std./Woche · ${eur(job.monthlyPay * 100)} im Monat`
          }
          disabled={!!job.blocker}
          onClick={() => run((id) => api.takeSideJob(id, job.id))}
        />
      ),
    )}
    <h3>Einmalige Jobs</h3>
    <Activities game={game} run={run} kind="ODD_JOB" />
  </>
)

const TRACKS: Record<Track, string> = { APPRENTICESHIP: 'Ausbildung', STUDY: 'Studium', JOB: 'Job' }

const pathHint = (p: Game['paths'][number]) =>
  [
    p.description,
    p.years && `${p.years} Jahre`,
    `${eur(p.monthlyGross * 100)} ${p.track === 'STUDY' ? 'BAföG' : 'brutto'} im Monat`,
    `${p.weeklyHours} Std./Woche`,
    p.requires && `braucht ${p.requires}`,
    p.hireChance != null && `Zusage-Chance ${p.hireChance} %`,
  ]
    .filter(Boolean)
    .join(' · ')

const Paths = ({ game, run, track }: PanelProps & { track?: Track }) =>
  game.paths
    .filter((p) => !track || p.track === track)
    .map((p) => (
      <Choice
        key={`${p.track}-${p.id}`}
        label={track ? p.name : `${TRACKS[p.track]}: ${p.name}`}
        hint={p.blocker && !game.school ? `${p.blocker} ${pathHint(p)}` : pathHint(p)}
        disabled={!!p.blocker}
        onClick={() => run((id) => api.startCareer(id, p.track, p.id))}
      />
    ))

const Current = ({ game, run }: PanelProps) => {
  const career = game.career
  const athlete = game.sport.athlete
  if (!career && athlete?.pro)
    return (
      <>
        <p>
          Dein Beruf ist {athlete.sport}: Profi {athlete.team ? `bei ${athlete.team}` : `auf der ${athlete.league}`}.
        </p>
        <SportPanel game={game} run={run} />
      </>
    )
  if (!career && game.business.current)
    return (
      <>
        <p>
          Du führst deine eigene Firma: {game.business.current.name}. Härter arbeiten steigert den Gewinn am Jahresende.
        </p>
        <Activities game={game} run={run} kind="WORK" />
      </>
    )
  if (!career)
    return (
      <p>
        Gerade hast du weder Job noch Ausbildung oder Studium. Unten findest du Ausbildungen, Studiengänge und Jobs.
      </p>
    )
  const done = game.age - career.since
  return (
    <>
      <table className="bud plain">
        <tbody>
          <tr>
            <td>{TRACKS[career.track]}</td>
            <td>{career.title}</td>
          </tr>
          <tr>
            <td>Dabei seit</td>
            <td>{done ? `${done} Jahren` : 'diesem Jahr'}</td>
          </tr>
          {career.years && (
            <tr>
              <td>Abschluss in</td>
              <td>{career.years - done} Jahren</td>
            </tr>
          )}
          {career.monthlyGross > 0 && (
            <tr>
              <td>Brutto im Monat</td>
              <td>{eur(career.monthlyGross * 100)}</td>
            </tr>
          )}
          {career.grades.length > 0 && (
            <tr>
              <td>Noten</td>
              <td>{career.grades.map(grade).join(' · ')}</td>
            </tr>
          )}
        </tbody>
      </table>
      {career.track === 'STUDY' ? (
        <Activities game={game} run={run} kind="SCHOOL" />
      ) : (
        <Activities game={game} run={run} kind="WORK" />
      )}
      {career.track === 'JOB' && (
        <Choice
          label={career.overtime ? 'Keine Überstunden mehr' : 'Überstunden machen'}
          hint={
            career.overtime ? 'Weniger Stress, weniger Geld.' : '6 Std. mehr pro Woche, 15 % mehr Gehalt, mehr Stress.'
          }
          onClick={() => run((id) => api.overtime(id, !career.overtime))}
        />
      )}
      {career.track === 'JOB' && (
        <Choice
          label="Arbeitgeber wechseln"
          hint={career.switchBlocker ?? 'Gleicher Job bei einer anderen Firma: 12 % mehr Gehalt, wenn sie dich nehmen.'}
          disabled={!!career.switchBlocker}
          onClick={() => run((id) => api.switchEmployer(id))}
        />
      )}
      <Choice
        label={career.track === 'JOB' ? 'Kündigen' : 'Abbrechen'}
        hint="Danach bist du erst mal ohne Einkommen."
        onClick={() => run((id) => api.quitCareer(id))}
      />
    </>
  )
}

const Degrees = ({ game }: { game: Game }) => (
  <table className="bud plain">
    <tbody>
      {game.degrees.map((d) => (
        <tr key={d.name}>
          <td>{d.name}</td>
          <td>
            Note {grade(d.grade)} · mit {d.age}
          </td>
        </tr>
      ))}
    </tbody>
  </table>
)

const SCHOOL_HINT = 'Lernen und Nachhilfe verbessern das nächste Zeugnis, Schwänzen verschlechtert es.'

const School = ({ game, run, school, more }: PanelProps & { school: NonNullable<Game['school']>; more: Item[] }) => {
  const classmates = game.people.filter((p) => p.role === 'CLASSMATE')
  return (
    <Menu
      items={[
        {
          label: 'Meine Klasse',
          hint: `${classmates.length} Mitschüler:innen`,
          content: <People people={classmates} run={run} />,
        },
        {
          label: 'Zeugnisse',
          hint: school.average == null ? 'noch kein Zeugnis' : `Schnitt ${grade(school.average)}`,
          content: <Report school={school} />,
        },
        {
          label: 'Nach der Schule',
          hint: 'Ausbildung, Studium oder Job',
          content: (
            <>
              <p>Was dir nach der Schule offensteht und welche Abschlüsse und Noten du dafür brauchst.</p>
              <Paths game={game} run={run} />
            </>
          ),
        },
        ...more,
      ]}
    >
      <p>
        {school.name}. {SCHOOL_HINT}
      </p>
      <Activities game={game} run={run} kind="SCHOOL" />
    </Menu>
  )
}

export const CareerPanel = ({ game, run }: PanelProps) => {
  const more: Item[] = [
    { label: 'Nebenjobs', hint: 'Fester Lohn oder einmal Geld verdienen', content: <Jobs game={game} run={run} /> },
    ...(game.degrees.length
      ? [{ label: 'Abschlüsse', hint: `${game.degrees.length} geschafft`, content: <Degrees game={game} /> }]
      : []),
  ]
  if (game.school) return <School game={game} run={run} school={game.school} more={more} />
  return (
    <Menu
      items={[
        {
          label: game.career ? 'Etwas Neues suchen' : 'Stelle suchen',
          hint: 'Ausbildung, Studium oder Job',
          content: (
            <Menu
              items={(Object.keys(TRACKS) as Track[]).map((track) => ({
                label: TRACKS[track],
                content: <Paths game={game} run={run} track={track} />,
              }))}
            />
          ),
        },
        {
          label: 'Selbstständig',
          hint: game.business.current ? game.business.current.name : 'Eine eigene Firma gründen',
          content: <BusinessPanel game={game} run={run} />,
        },
        ...more,
      ]}
    >
      <Current game={game} run={run} />
    </Menu>
  )
}
