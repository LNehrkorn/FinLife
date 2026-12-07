import { Art } from '../art/Art'
import { api } from '../api/client'
import { Choice } from '../components/Modal'
import { eur, optionHint } from '../format'
import type { PanelProps } from './types'

export const JobPanel = ({ game, run }: PanelProps) => (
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
    {game.activities
      .filter((a) => a.kind === 'ODD_JOB')
      .map((a) => (
        <Choice
          key={a.id}
          icon={<Art name="coin" size={36} />}
          label={a.name}
          hint={optionHint(a)}
          disabled={!!a.blocker}
          onClick={() => run((id) => api.perform(id, a.id))}
        />
      ))}
  </>
)
