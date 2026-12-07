import { Art } from '../art/Art'
import { api } from '../api/client'
import { Choice } from '../components/Modal'
import { eur } from '../format'
import type { PanelProps } from './types'

const price = (cents: number) => (cents ? `${eur(cents)} Eigenanteil` : 'zahlt die Versicherung')

/** Check-up and treatments, with what they cost you under your insurance. */
export const DoctorPanel = ({ game, run }: PanelProps) => {
  const { health } = game
  return (
    <>
      <p>
        {health.viaParents
          ? 'Du bist über deine Eltern versichert.'
          : `Versichert: ${health.plans.find((p) => p.id === health.insurance)?.name}.`}{' '}
        Unbehandelt wird es bis zum Jahresende schlimmer.
      </p>
      {health.illnesses.map((i) => (
        <Choice
          key={i.id}
          main
          icon={<Art name="medkit" size={36} />}
          label={`Behandeln: ${i.name}`}
          hint={`Kostet ${eur(i.fullCost * 100)}, für dich ${price(i.cost * 100)}`}
          onClick={() => run((id) => api.treat(id, i.id))}
        />
      ))}
      <Choice
        icon={<Art name="heart" size={36} />}
        label="Vorsorgeuntersuchung"
        hint={health.checkUpBlocker ?? `Gut für Gesundheit und Nerven · ${price(health.checkUpCost * 100)}`}
        disabled={!!health.checkUpBlocker}
        onClick={() => run(api.checkUp)}
      />
    </>
  )
}

export const InsurancePanel = ({ game, run }: PanelProps) => {
  const { health } = game
  if (health.viaParents)
    return (
      <p>Als Kind und im Studium bis 25 bist du kostenlos über deine Eltern versichert. Danach wählst du selbst.</p>
    )
  return (
    <>
      <p>Je teurer der Tarif, desto weniger zahlst du beim Arzt selbst.</p>
      {health.plans.map((p) => (
        <Choice
          key={p.id}
          main={p.id === health.insurance}
          label={`${p.name}: ${eur(p.monthly * 100)} im Monat`}
          hint={`${p.description} · Eigenanteil ${Math.round(p.share * 100)} %`}
          disabled={p.id === health.insurance}
          onClick={() => run((id) => api.insure(id, p.id))}
        />
      ))}
    </>
  )
}
