import { Art } from '../art/Art'
import { api, type Game } from '../api/client'
import { Choice } from '../components/Modal'
import { Tabs } from '../components/Tabs'
import { eur, grade, optionHint } from '../format'
import { Row } from './PeoplePanel'
import type { PanelProps } from './types'

const Activities = ({ game, run, kind }: PanelProps & { kind: 'SCHOOL' | 'ODD_JOB' }) =>
  game.activities
    .filter((a) => a.kind === kind)
    .map((a) => (
      <Choice
        key={a.id}
        icon={<Art name={kind === 'SCHOOL' ? 'book' : 'coin'} size={36} />}
        label={a.name}
        hint={optionHint(a)}
        disabled={!!a.blocker}
        onClick={() => run((id) => api.perform(id, a.id))}
      />
    ))

const School = ({ game }: { game: Game }) => {
  const school = game.school!
  const classmates = game.people.filter((p) => p.role === 'CLASSMATE')
  return (
    <>
      <table className="bud">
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
      <h3>Deine Klasse</h3>
      {classmates.map((p) => (
        <Row key={p.id} person={p} />
      ))}
    </>
  )
}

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

const Degrees = ({ game }: { game: Game }) => (
  <table className="bud">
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

export const CareerPanel = ({ game, run }: PanelProps) => (
  <Tabs
    tabs={[
      ...(game.school
        ? [
            { label: 'Schule', content: <School game={game} /> },
            {
              label: 'Lernen',
              content: (
                <>
                  <p>Lernen und Nachhilfe verbessern das nächste Zeugnis, Schwänzen verschlechtert es.</p>
                  <Activities game={game} run={run} kind="SCHOOL" />
                </>
              ),
            },
          ]
        : []),
      { label: 'Nebenjobs', content: <Jobs game={game} run={run} /> },
      ...(game.degrees.length ? [{ label: 'Abschlüsse', content: <Degrees game={game} /> }] : []),
    ]}
  />
)
