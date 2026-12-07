import { useState, type ReactNode } from 'react'

/** Sub-menu inside a pop-up, so no panel turns into one long list. */
export const Tabs = ({ tabs }: { tabs: { label: string; content: ReactNode }[] }) => {
  const [active, setActive] = useState(0)
  return (
    <>
      <div className="tabs">
        {tabs.map(({ label }, i) => (
          <button key={label} aria-pressed={i === active} onClick={() => setActive(i)}>
            {label}
          </button>
        ))}
      </div>
      {tabs[Math.min(active, tabs.length - 1)].content}
    </>
  )
}
