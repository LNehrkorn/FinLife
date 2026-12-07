import { api } from '../api/client'
import { Choice } from '../components/Modal'
import { Row } from './PeoplePanel'
import type { PanelProps } from './types'

/** The oldest open question with its answers. */
export const DecisionPanel = ({ game, run }: PanelProps) => {
  const decision = game.decisions[0]
  if (!decision) return <p>Alles geklärt. Weiter geht's mit dem nächsten Jahr.</p>
  return (
    <>
      {decision.person && <Row person={decision.person} />}
      <p>{decision.text}</p>
      {decision.options.map((option) => (
        <Choice
          key={option.id}
          label={option.label}
          onClick={() => run((id) => api.answer(id, decision.id, option.id))}
        />
      ))}
    </>
  )
}
