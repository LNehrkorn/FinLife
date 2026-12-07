import { useEffect, type ReactNode } from 'react'
import { Art, type ArtName } from '../art/Art'

export type Result = { text: string; bad: boolean }

type Props = {
  title: string
  scene: { color: string; art: ArtName[] }
  result: Result | null
  onContinue: () => void
  onClose: () => void
  children: ReactNode
}

/** Framed pop-up: picture on top, choices below, and after a choice its outcome. */
export const Modal = ({ title, scene, result, onContinue, onClose, children }: Props) => {
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => e.key === 'Escape' && onClose()
    document.addEventListener('keydown', onKey)
    return () => document.removeEventListener('keydown', onKey)
  }, [onClose])

  return (
    <div className="modal" onClick={(e) => e.target === e.currentTarget && onClose()}>
      <div className="box" role="dialog" aria-modal="true" aria-label={title}>
        <div className="sc" style={{ '--sc': scene.color } as React.CSSProperties}>
          {scene.art.map((name) => (
            <Art key={name} name={name} size={scene.art.length > 1 ? 96 : 116} />
          ))}
        </div>
        <button className="x" onClick={onClose} aria-label="Schließen" autoFocus>
          ×
        </button>
        <div className="mb">
          <h2>{title}</h2>
          {result && (
            <>
              <p className={`res${result.bad ? ' bad' : ''}`}>{result.text}</p>
              <Choice label="Weiter" main onClick={onContinue} />
              <Choice label="Fertig" onClick={onClose} />
            </>
          )}
          <div hidden={!!result}>{children}</div>
        </div>
      </div>
    </div>
  )
}

type ChoiceProps = {
  label: string
  hint?: string
  main?: boolean
  disabled?: boolean
  icon?: ReactNode
  onClick: () => void
}

export const Choice = ({ label, hint, main, disabled, icon, onClick }: ChoiceProps) => (
  <button className={`opt${main ? ' main' : ''}`} disabled={disabled} onClick={onClick}>
    {icon}
    <span>
      <b>{label}</b>
      {hint && <span>{hint}</span>}
    </span>
  </button>
)
