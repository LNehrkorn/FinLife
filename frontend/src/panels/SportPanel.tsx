import { Art } from '../art/Art'
import { api, type Game } from '../api/client'
import { Choice, Menu } from '../components/Modal'
import { eur, optionHint } from '../format'
import type { PanelProps } from './types'

type Athlete = NonNullable<Game['sport']['athlete']>

const Training = ({ game, run, athlete }: PanelProps & { athlete: Athlete }) =>
  game.activities
    .filter((a) => a.kind === 'SPORT')
    .map((a) => (
      <Choice
        key={a.id}
        icon={<Art name="dumbbell" size={36} />}
        label={a.focus == null ? a.name : `${Object.keys(athlete.attributes)[a.focus]} trainieren`}
        hint={optionHint(a)}
        disabled={!!a.blocker}
        onClick={() => run((id) => api.perform(id, a.id))}
      />
    ))

export const Offers = ({ game, athlete, run }: PanelProps & { athlete: Athlete }) => (
  <>
    {game.school && athlete.offers.length > 0 && (
      <p>Wer annimmt, bricht die Schule ab. Klappt die Karriere nicht, stehst du ohne Abschluss da.</p>
    )}
    {athlete.offers.map((o, i) => (
      <div className="prod" key={o.team}>
        <div>
          <b>{o.years ? `Angebot: ${o.team}` : `Einladung zur ${o.team}`}</b>
          <small>
            {o.years
              ? `${eur(o.salary * 100)} im Jahr · ${o.years} Jahre`
              : 'Preisgeld statt Gehalt, je nach Ergebnis.'}
            {athlete.strengths[o.team] && ` · Teamstärke ${athlete.strengths[o.team]}`}
          </small>
        </div>
        <div className="trade">
          <button onClick={() => run((id) => api.answerOffer(id, i, 'ACCEPT'))}>Annehmen</button>
          {o.years > 0 && !o.negotiated && (
            <button onClick={() => run((id) => api.answerOffer(id, i, 'NEGOTIATE'))}>Mehr Gehalt fordern</button>
          )}
          <button onClick={() => run((id) => api.answerOffer(id, i, 'REJECT'))}>Ablehnen</button>
        </div>
      </div>
    ))}
  </>
)

/** Without a contract: try out at any team, once a year each. */
const Apply = ({ game, athlete, run }: PanelProps & { athlete: Athlete }) =>
  athlete.kind === 'TEAM' && athlete.salary == null && game.age >= 16 ? (
    <>
      <p className="sub">
        Ohne Vertrag kannst du dich bei jedem Team einmal im Jahr bewerben, ab 60 Können. Ein Team nimmt dich nur, wenn
        du klar besser bist als seine Stärke.
      </p>
      {Object.entries(athlete.strengths).map(([team, strength]) => {
        const done = athlete.applied.includes(team) || athlete.offers.some((o) => o.team === team)
        return (
          <Choice
            key={team}
            icon={<Art name="dumbbell" size={36} />}
            label={`Bei ${team} bewerben`}
            hint={done ? 'Dieses Jahr schon beworben.' : `Teamstärke ${strength} · dein Können ${athlete.skill}`}
            disabled={done}
            onClick={() => run((id) => api.applyToTeam(id, team))}
          />
        )
      })}
    </>
  ) : null

const Overview = ({ game, run, athlete }: PanelProps & { athlete: Athlete }) => (
  <>
    <table className="bud plain">
      <tbody>
        <tr>
          <td>Sportart</td>
          <td>{athlete.sport}</td>
        </tr>
        <tr>
          <td>Können</td>
          <td>{athlete.skill} / 100</td>
        </tr>
        {Object.entries(athlete.attributes).map(([name, value]) => (
          <tr key={name}>
            <td>· {name}</td>
            <td>{value} / 100</td>
          </tr>
        ))}
        <tr>
          <td>Status</td>
          <td>{athlete.pro ? (athlete.team ?? athlete.league) : 'Vereinsspieler'}</td>
        </tr>
        {athlete.salary != null && (
          <tr>
            <td>Vertrag</td>
            <td>
              {eur(athlete.salary * 100)} im Jahr · noch {athlete.yearsLeft} J.
            </td>
          </tr>
        )}
      </tbody>
    </table>
    <div className="meter">
      <i style={{ width: `${athlete.skill}%` }} />
    </div>
    {!athlete.pro && !athlete.seasons.length && (
      <p>Ab 16 schauen Scouts zu. Wer richtig gut ist, bekommt ein Profi-Angebot.</p>
    )}
    <Offers game={game} athlete={athlete} run={run} />
    <Apply game={game} athlete={athlete} run={run} />
    <Training game={game} run={run} athlete={athlete} />
    <Choice
      label={athlete.pro ? 'Karriere beenden' : 'Aus dem Verein austreten'}
      hint={athlete.pro ? 'Danach steht dir ein normaler Beruf offen.' : 'Gibt 4 Std. pro Woche frei.'}
      onClick={() => run(api.quitSport)}
    />
  </>
)

const Table = ({ athlete }: { athlete: Athlete }) => {
  const last = athlete.seasons.at(-1)
  if (!last?.table.length) return <p>Noch keine Saison gespielt.</p>
  return (
    <table className="bud plain">
      <tbody>
        {last.table.map((team, i) => (
          <tr key={team} className={team === last.team ? 'me' : ''}>
            <td>
              {i + 1}. {team}
            </td>
            <td>Stärke {athlete.strengths[team]}</td>
          </tr>
        ))}
      </tbody>
    </table>
  )
}

const Stats = ({ athlete }: { athlete: Athlete }) => (
  <table className="bud plain">
    <tbody>
      {athlete.seasons.map((s) => (
        <tr key={s.age}>
          <td>
            mit {s.age} · {s.team}
            {s.injured && ' · verletzt'}
          </td>
          <td>
            {athlete.kind === 'SOLO' ? `Rang ${s.rank} · ${eur(s.prize * 100)}` : `Platz ${s.rank}`} · {s.stat}{' '}
            {athlete.stat}
          </td>
        </tr>
      ))}
    </tbody>
  </table>
)

export const SportPanel = ({ game, run }: PanelProps) => {
  const { choices, blocker, athlete } = game.sport
  if (!athlete || athlete.retired)
    return (
      <>
        {athlete?.retired && <p>Deine Profikarriere ist vorbei: {athlete.trophies.length} Titel.</p>}
        {choices.map((s) => (
          <Choice
            key={s.id}
            icon={<Art name="dumbbell" size={36} />}
            label={`${s.name} im Verein`}
            hint={blocker ?? `4 Std. pro Woche. Die Besten schaffen es in die ${s.league}.`}
            disabled={!!blocker}
            onClick={() => run((id) => api.joinSport(id, s.id))}
          />
        ))}
      </>
    )
  if (!athlete.pro && !athlete.seasons.length) return <Overview game={game} run={run} athlete={athlete} />
  return (
    <Menu
      items={[
        ...(athlete.kind === 'TEAM' ? [{ label: 'Tabelle', content: <Table athlete={athlete} /> }] : []),
        { label: 'Statistik', hint: `${athlete.seasons.length} Saisons`, content: <Stats athlete={athlete} /> },
        {
          label: 'Trophäen',
          hint: `${athlete.trophies.length} Titel`,
          content: athlete.trophies.length ? (
            <table className="bud plain">
              <tbody>
                {athlete.trophies.map((t, i) => (
                  <tr key={i}>
                    <td>🏆 {t}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          ) : (
            <p>Noch kein Titel. Das kommt noch!</p>
          ),
        },
      ]}
    >
      <Overview game={game} run={run} athlete={athlete} />
    </Menu>
  )
}
