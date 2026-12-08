import type { FeedEntry } from '../api/client'
import { Choice } from '../components/Modal'
import { readable } from '../format'
import { Offers } from './SportPanel'
import type { PanelProps } from './types'

type Props = PanelProps & { entry: FeedEntry; onDone: () => void; onCareer: () => void }

/** One turning point of the year; offers are answered right here. */
export const MilestonePanel = ({ game, run, entry, onDone, onCareer }: Props) => {
  const athlete =
    (entry.milestone === 'OFFER' || entry.milestone === 'CONTRACT_END') && game.sport.athlete?.offers.length
      ? game.sport.athlete
      : null
  const chooseCareer = (entry.milestone === 'DEGREE' || entry.milestone === 'JOB_END') && !game.school && !game.career
  return (
    <>
      <p className={entry.tone === 'BAD' ? 'res bad' : ''}>{readable(entry.text)}</p>
      {athlete && (
        <>
          <Offers game={game} athlete={athlete} run={run} />
          <p className="sub">Die Angebote gelten bis zum nächsten Jahr.</p>
        </>
      )}
      {chooseCareer && <Choice main label="Beruf wählen" hint="Ausbildung, Studium oder Job" onClick={onCareer} />}
      <Choice main={!chooseCareer} label={athlete ? 'Später entscheiden' : 'Weiter'} onClick={onDone} />
    </>
  )
}
