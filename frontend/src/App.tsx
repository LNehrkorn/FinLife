import { useState, type ReactNode } from 'react'
import { api } from './api/client'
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
import { PensionPanel } from './panels/PensionPanel'
import { PeoplePanel } from './panels/PeoplePanel'
import { useGame, type Change } from './useGame'
import { useTheme } from './useTheme'

type PanelName = 'job' | 'finance' | 'people' | 'activities' | 'decision' | 'doctor' | 'pension' | 'year' | 'end'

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
}

const NAV: { panel: PanelName; label: string; icon: ArtName }[] = [
  { panel: 'job', label: 'Beruf', icon: 'case' },
  { panel: 'finance', label: 'Finanzen', icon: 'bank' },
  { panel: 'people', label: 'Freunde & Familie', icon: 'people' },
  { panel: 'activities', label: 'Aktivitäten', icon: 'dumbbell' },
]

export const App = () => {
  const { game, loadError, change, busy } = useGame()
  const { dark, toggle } = useTheme()
  const [panel, setPanel] = useState<PanelName | null>(null)
  const [result, setResult] = useState<Result | null>(null)

  if (!game)
    return <p className="sub center">{loadError ? `Server nicht erreichbar: ${loadError.message}` : 'lädt …'}</p>

  const open = (name: PanelName | null) => (setResult(null), setPanel(name))

  const run = (action: Change) =>
    change(action)
      .then((after) => setResult({ text: `${after.feed.at(-1)?.text ?? ''} ${statChanges(game, after)}`, bad: false }))
      .catch((e: Error) => setResult({ text: e.message, bad: true }))

  const advance = () =>
    change(api.advance).then((after) => {
      if (!after.alive) open('end')
      else if (after.decisions.length) open('decision')
      else if (after.health.illnesses.length) open('doctor')
      else if (after.age === after.pension.regularAge && after.pension.retiredAt == null) open('pension')
      else if (after.feed.some((e) => e.age === after.age && e.tone === 'BAD')) open('year')
    })

  const newLife = () => change(api.start).then(() => open(null))

  const content: Record<PanelName, ReactNode> = {
    job: <CareerPanel game={game} run={run} />,
    finance: <FinancePanel game={game} run={run} />,
    people: <PeoplePanel game={game} run={run} />,
    activities: <ActivitiesPanel game={game} run={run} />,
    decision: <DecisionPanel game={game} run={run} />,
    doctor: <DoctorPanel game={game} run={run} />,
    pension: <PensionPanel game={game} run={run} />,
    year: <YearPanel game={game} />,
    end: <EndPanel game={game} onNewLife={newLife} />,
  }

  const button = ({ panel, label, icon }: (typeof NAV)[number]) => (
    <button key={panel} className="card" onClick={() => open(panel)}>
      <Art name={icon} size={30} />
      {panel === 'job' ? careerLabel(game) : label}
    </button>
  )

  return (
    <div className="app">
      <TopBar game={game} dark={dark} onToggleTheme={toggle} />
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
      {panel && (
        <Modal
          key={panel}
          title={panel === 'job' ? careerLabel(game) : PANELS[panel].title}
          scene={PANELS[panel]}
          result={result}
          onContinue={() => setResult(null)}
          onClose={() => open(null)}
        >
          {content[panel]}
        </Modal>
      )}
    </div>
  )
}
