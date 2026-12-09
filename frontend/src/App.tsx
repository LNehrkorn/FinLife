import { useState, type ReactNode } from 'react'
import { api, type FeedEntry, type Game } from './api/client'
import { Art, type ArtName } from './art/Art'
import { Feed } from './components/Feed'
import { Modal, type Result } from './components/Modal'
import { StatsBar } from './components/StatsBar'
import { TopBar } from './components/TopBar'
import { careerLabel, statChanges } from './format'
import { ActivitiesPanel } from './panels/ActivitiesPanel'
import { CareerPanel } from './panels/CareerPanel'
import { DecisionPanel } from './panels/DecisionPanel'
import { DoctorPanel } from './panels/DoctorPanel'
import { FinancePanel } from './panels/FinancePanel'
import { EndPanel, YearPanel } from './panels/LifePanels'
import { MilestonePanel } from './panels/MilestonePanel'
import { OptionsPanel } from './panels/OptionsPanel'
import { PensionPanel } from './panels/PensionPanel'
import { PeoplePanel } from './panels/PeoplePanel'
import { useGame, type Change } from './useGame'
import { useTheme } from './useTheme'

type PanelName =
  'job' | 'finance' | 'people' | 'activities' | 'decision' | 'doctor' | 'pension' | 'year' | 'end' | 'options'

const PANELS: Record<PanelName, { title: string; color: string; art: ArtName[] }> = {
  job: { title: 'Beruf', color: '#f6e3d3', art: ['case'] },
  finance: { title: 'Finanzen', color: '#dfe4fb', art: ['bank', 'coin'] },
  people: { title: 'Freunde & Familie', color: '#ffdbe9', art: ['people'] },
  activities: { title: 'Aktivitäten', color: '#d6e4ff', art: ['dumbbell'] },
  decision: { title: 'Was machst du?', color: '#fff0c7', art: ['people'] },
  doctor: { title: 'Beim Arzt', color: '#dff3dc', art: ['sick', 'medkit'] },
  pension: { title: 'Zeit für die Rente?', color: '#fff0c7', art: ['sun'] },
  year: { title: 'Ein schweres Jahr', color: '#dff3dc', art: ['sick', 'medkit'] },
  end: { title: 'Lebensbilanz', color: '#e7e2f3', art: ['avatar'] },
  options: { title: 'Optionen', color: '#e7e2f3', art: ['gear'] },
}

type Milestone = NonNullable<FeedEntry['milestone']>

const MILESTONES: Record<Milestone, { title: string; color: string; art: ArtName[] }> = {
  SCHOOL: { title: 'Neue Schule', color: '#d6e4ff', art: ['book'] },
  DEGREE: { title: 'Abschluss', color: '#fff0c7', art: ['book', 'star'] },
  JOB: { title: 'Neuer Job', color: '#f6e3d3', art: ['case'] },
  PROMOTION: { title: 'Beförderung', color: '#f6e3d3', art: ['case', 'star'] },
  JOB_END: { title: 'Job weg', color: '#e7e2f3', art: ['case'] },
  OFFER: { title: 'Profi-Angebot', color: '#d6e4ff', art: ['dumbbell', 'coin'] },
  TITLE: { title: 'Titel gewonnen', color: '#fff0c7', art: ['dumbbell', 'star'] },
  CONTRACT_END: { title: 'Vertrag beendet', color: '#e7e2f3', art: ['dumbbell'] },
  CAREER_END: { title: 'Karriereende', color: '#e7e2f3', art: ['dumbbell', 'sun'] },
  DEBT_FREE: { title: 'Schuldenfrei', color: '#dff3dc', art: ['bank', 'coin'] },
}

const NAV: { panel: PanelName; label: string; icon: ArtName }[] = [
  { panel: 'job', label: 'Beruf', icon: 'case' },
  { panel: 'finance', label: 'Finanzen', icon: 'bank' },
  { panel: 'people', label: 'Freunde & Familie', icon: 'people' },
  { panel: 'activities', label: 'Aktivitäten', icon: 'dumbbell' },
]

/** The pop-up a new year needs, if any. */
const attention = (after: Game): PanelName | null => {
  if (!after.alive) return 'end'
  if (after.decisions.length) return 'decision'
  if (after.health.illnesses.length) return 'doctor'
  if (after.age === after.pension.regularAge && after.pension.retiredAt == null) return 'pension'
  if (after.feed.some((e) => e.age === after.age && e.tone === 'BAD' && !e.milestone)) return 'year'
  return null
}

export const App = () => {
  const { game, loadError, change, busy } = useGame()
  const { dark, toggle } = useTheme()
  /** Pop-ups waiting to be shown, the visible one first: this year's milestones, then what needs attention. */
  const [queue, setQueue] = useState<(PanelName | FeedEntry)[]>([])
  const [result, setResult] = useState<Result | null>(null)

  if (!game)
    return <p className="sub center">{loadError ? `Server nicht erreichbar: ${loadError.message}` : 'lädt …'}</p>

  const panel = queue[0]
  const open = (name: PanelName) => (setResult(null), setQueue((q) => [name, ...q.slice(1)]))
  const close = () => (setResult(null), setQueue((q) => q.slice(1)))

  const run = (action: Change) =>
    change(action)
      .then((after) =>
        setResult({
          text: `${after.feed.at(-1)?.text ?? ''} ${statChanges(game, after)}`,
          bad: after.feed.at(-1)?.tone === 'BAD',
        }),
      )
      .catch((e: Error) => setResult({ text: e.message, bad: true }))

  const advance = () =>
    change(api.advance).then((after) => {
      const milestones = after.feed.slice(game.feed.length).filter((e) => e.milestone)
      const next = attention(after)
      setResult(null)
      setQueue([...milestones, ...(next ? [next] : [])])
    })

  const newLife = () => change(api.start).then(() => (setResult(null), setQueue([])))
  const continueAs = (child: number) =>
    change((id) => api.continueAs(id, child)).then(() => (setResult(null), setQueue([])))

  const content: Record<PanelName, ReactNode> = {
    job: <CareerPanel game={game} run={run} />,
    finance: <FinancePanel game={game} run={run} />,
    people: <PeoplePanel game={game} run={run} />,
    activities: <ActivitiesPanel game={game} run={run} />,
    decision: <DecisionPanel game={game} run={run} />,
    doctor: <DoctorPanel game={game} run={run} />,
    pension: <PensionPanel game={game} run={run} />,
    year: <YearPanel game={game} />,
    end: <EndPanel game={game} onNewLife={newLife} onContinue={continueAs} />,
    options: <OptionsPanel game={game} dark={dark} onToggleTheme={toggle} onNewLife={newLife} />,
  }

  const button = ({ panel, label, icon }: (typeof NAV)[number]) => (
    <button key={panel} className="card" onClick={() => open(panel)}>
      <Art name={icon} size={30} />
      {panel === 'job' ? careerLabel(game) : label}
    </button>
  )

  return (
    <div className="app">
      <TopBar game={game} onOptions={() => open('options')} />
      <Feed feed={game.feed} />
      <nav className="acts">
        {NAV.slice(0, 2).map(button)}
        <button
          className="card year"
          disabled={busy || !game.alive}
          onClick={game.decisions.length ? () => open('decision') : advance}
        >
          +1 Jahr
          <small>
            {!game.alive ? 'Leben beendet' : game.decisions.length ? 'Erst entscheiden' : `${game.timeLeft} Zeit übrig`}
          </small>
        </button>
        {NAV.slice(2).map(button)}
      </nav>
      <StatsBar stats={game.stats} />
      <p className="note">
        SickLIfe 0.1 · Beträge vereinfacht
        {!game.alive && (
          <>
            {' · '}
            <button className="link" onClick={() => open('end')}>
              Lebensbilanz
            </button>
          </>
        )}
      </p>
      {typeof panel === 'string' && (
        <Modal
          key={panel}
          title={panel === 'job' ? careerLabel(game) : PANELS[panel].title}
          scene={PANELS[panel]}
          result={result}
          onContinue={() => setResult(null)}
          onClose={close}
        >
          {content[panel]}
        </Modal>
      )}
      {panel && typeof panel !== 'string' && (
        <Modal
          key={`${queue.length}${panel.text}`}
          title={MILESTONES[panel.milestone!].title}
          scene={MILESTONES[panel.milestone!]}
          result={result}
          onContinue={() => setResult(null)}
          onClose={close}
        >
          <MilestonePanel game={game} run={run} entry={panel} onDone={close} onCareer={() => open('job')} />
        </Modal>
      )}
    </div>
  )
}
