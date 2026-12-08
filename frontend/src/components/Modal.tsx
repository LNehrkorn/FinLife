import { createContext, Fragment, useContext, useEffect, useRef, useState, type ReactNode } from 'react'
import { Art, type ArtName } from '../art/Art'
import { readable } from '../format'

export type Result = { text: string; bad: boolean }

type Screen = { id: string; title: string }
type Nav = { path: Screen[]; depth: number; go: (path: Screen[]) => void }

const NavContext = createContext<Nav>({ path: [], depth: 0, go: () => {} })

type Props = {
  title: string
  scene: { color: string; art: ArtName[] }
  result: Result | null
  onContinue: () => void
  onClose: () => void
  children: ReactNode
}

/** Framed pop-up: picture on top, choices below, and after a choice its outcome. Sub-screens stack inside it. */
export const Modal = ({ title, scene, result, onContinue, onClose, children }: Props) => {
  const [path, go] = useState<Screen[]>([])
  const box = useRef<HTMLDivElement>(null)

  // A new screen or an outcome starts at the top, not where the last one was scrolled to.
  useEffect(() => {
    if (box.current) box.current.scrollTop = 0
  }, [path, result])

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => e.key === 'Escape' && onClose()
    document.addEventListener('keydown', onKey)
    return () => document.removeEventListener('keydown', onKey)
  }, [onClose])

  const back = () => (onContinue(), go(path.slice(0, -1)))
  const heading = path.at(-1)?.title ?? title

  return (
    <div className="modal" onClick={(e) => e.target === e.currentTarget && onClose()}>
      <div className="box" ref={box} role="dialog" aria-modal="true" aria-label={heading}>
        <div className="sc" style={{ '--sc': scene.color } as React.CSSProperties}>
          {scene.art.map((name) => (
            <Art key={name} name={name} size={scene.art.length > 1 ? 96 : 116} />
          ))}
        </div>
        {path.length > 0 && (
          <button className="x back" onClick={back} aria-label={`Zurück zu ${path.at(-2)?.title ?? title}`}>
            ←
          </button>
        )}
        <button className="x" onClick={onClose} aria-label="Schließen" autoFocus>
          ×
        </button>
        <div className="mb">
          <h2>{heading}</h2>
          {result && (
            <>
              <p className={`res${result.bad ? ' bad' : ''}`}>{readable(result.text)}</p>
              <Choice label="Weiter" main onClick={onContinue} />
              <Choice label="Fertig" onClick={onClose} />
            </>
          )}
          <div hidden={!!result}>
            <NavContext.Provider value={{ path, depth: 0, go }}>{children}</NavContext.Provider>
          </div>
        </div>
      </div>
    </div>
  )
}

export type Item = {
  label: string
  /** Defaults to the label; set it when labels can repeat, e.g. two people with the same name. */
  id?: string
  hint?: string
  icon?: ReactNode
  /** Custom entry instead of the default button; call open to show the sub-screen. */
  row?: (open: () => void) => ReactNode
  content: ReactNode
}

/** One screen of a stacked menu: its own content first, then entries that each open a sub-screen. */
export const Menu = ({ items, children }: { items: Item[]; children?: ReactNode }) => {
  const nav = useContext(NavContext)
  const id = (item: Item) => item.id ?? item.label
  const open = items.find((item) => id(item) === nav.path[nav.depth]?.id)
  if (open) return <NavContext.Provider value={{ ...nav, depth: nav.depth + 1 }}>{open.content}</NavContext.Provider>
  return (
    <>
      {children}
      {items.map((item) => {
        const show = () => nav.go([...nav.path.slice(0, nav.depth), { id: id(item), title: item.label }])
        return (
          <Fragment key={id(item)}>
            {item.row ? (
              item.row(show)
            ) : (
              <Choice more label={item.label} hint={item.hint} icon={item.icon} onClick={show} />
            )}
          </Fragment>
        )
      })}
    </>
  )
}

type ChoiceProps = {
  label: string
  hint?: string
  main?: boolean
  /** Opens a sub-screen instead of acting. */
  more?: boolean
  disabled?: boolean
  icon?: ReactNode
  onClick: () => void
}

export const Choice = ({ label, hint, main, more, disabled, icon, onClick }: ChoiceProps) => (
  <button className={`opt${main ? ' main' : ''}${more ? ' more' : ''}`} disabled={disabled} onClick={onClick}>
    {icon}
    <span>
      <b>{label}</b>
      {hint && <span>{hint}</span>}
    </span>
  </button>
)
