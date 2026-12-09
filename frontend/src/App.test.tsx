import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import type { Game } from './api/client'
import { Modal } from './components/Modal'
import { careerLabel, optionHint, statChanges } from './format'
import { CareerPanel } from './panels/CareerPanel'
import { DecisionPanel } from './panels/DecisionPanel'
import { DoctorPanel } from './panels/DoctorPanel'
import { FinancePanel } from './panels/FinancePanel'
import { MilestonePanel } from './panels/MilestonePanel'
import { OptionsPanel } from './panels/OptionsPanel'
import { SportPanel } from './panels/SportPanel'
import { PensionPanel } from './panels/PensionPanel'
import { PeoplePanel } from './panels/PeoplePanel'

const stats = { HAPPINESS: 70, HEALTH: 80, INTELLIGENCE: 50, LOOKS: 60, STRESS: 20 }
const person = (id: number, name: string, role: Game['people'][number]['role']) => ({
  id,
  name,
  role,
  female: true,
  age: 8,
  bond: 40,
  look: id * 977,
  actions: [{ id: 'time', name: 'Zeit verbringen', timeCost: 1, cost: 0 }],
})
const game = {
  id: 'g',
  stats,
  economy: { phase: 'Normal', inflation: 0.02, priceLevel: 1.1 },
  business: { current: null, types: [] },
  estate: { valueCents: 0, heirs: [], ancestors: [] },
  worth: {},
  achievements: [],
  people: [person(1, 'Mia Berger', 'MOTHER'), person(2, 'Ida Roth', 'CLASSMATE')],
} as unknown as Game

afterEach(cleanup)

/** Panels navigate their sub-screens through the pop-up around them. */
const show = (ui: React.ReactNode) =>
  render(
    <Modal title="Test" scene={{ color: '', art: [] }} result={null} onContinue={vi.fn()} onClose={vi.fn()}>
      {ui}
    </Modal>,
  )
const back = () => fireEvent.click(screen.getByLabelText(/^Zurück/))

describe('statChanges', () => {
  it('lists only what changed', () => {
    expect(statChanges(game, { ...game, stats: { ...stats, HEALTH: 82, STRESS: 17 } })).toBe('Gesundheit +2, Stress −3')
  })
})

describe('optionHint', () => {
  it('shows how often a limited job is still possible', () => {
    const lawn = { id: 'lawn', name: 'Rasen', description: 'Nachbarn', timeCost: 1, cost: -15, usesLeft: 2, flight: 0 }
    expect(optionHint(lawn)).toContain('1 Zeit · noch 2× dieses Jahr')
  })
})

describe('DecisionPanel', () => {
  it('answers the open question', () => {
    const run = vi.fn()
    const decisions = [{ id: 1, text: 'Ida fragt: Freunde?', options: [{ id: 'yes', label: 'Klar!' }] }]
    render(<DecisionPanel game={{ ...game, decisions }} run={run} />)
    fireEvent.click(screen.getByText('Klar!'))
    expect(run).toHaveBeenCalledOnce()
  })
})

describe('MilestonePanel', () => {
  it('lets you answer a pro offer right in the pop-up', () => {
    const run = vi.fn()
    const athlete = {
      sport: 'Fußball',
      offers: [{ team: 'FC Nord', salary: 60000, years: 3, negotiated: false }],
      strengths: {},
    }
    const entry = { age: 17, text: 'Ein Scout hat dich entdeckt!', tone: 'GOOD', milestone: 'OFFER' } as const
    const props = { ...game, sport: { athlete } } as unknown as Game
    render(<MilestonePanel game={props} run={run} entry={entry} onDone={vi.fn()} onCareer={vi.fn()} />)
    fireEvent.click(screen.getByText('Annehmen'))
    expect(run).toHaveBeenCalledOnce()
    expect(screen.getByText('Später entscheiden')).toBeTruthy()
  })

  it('offers the career choice after the last school', () => {
    const onCareer = vi.fn()
    const entry = { age: 17, text: 'Abitur geschafft!', tone: 'GOOD', milestone: 'DEGREE' } as const
    const props = { ...game, sport: {} } as unknown as Game
    render(<MilestonePanel game={props} run={vi.fn()} entry={entry} onDone={vi.fn()} onCareer={onCareer} />)
    fireEvent.click(screen.getByText('Beruf wählen'))
    expect(onCareer).toHaveBeenCalledOnce()
  })
})

describe('CareerPanel', () => {
  it('shows school actions first and grades and classmates one screen deeper', () => {
    const school = { name: 'Gymnasium', grades: [2.3, 1.9], average: 2.1, untilAge: 17, degree: 'Abitur' }
    const props = {
      ...game,
      school,
      activities: [],
      sideJobs: [],
      degrees: [],
      paths: [],
      weeklyHours: 34,
      weeklyCapacity: 40,
    }
    show(<CareerPanel game={props} run={vi.fn()} />)
    expect(screen.queryByText('Ida Roth')).toBeNull()
    fireEvent.click(screen.getByText('Zeugnisse'))
    expect(screen.getByText('2,1')).toBeTruthy()
    back()
    fireEvent.click(screen.getByText('Meine Klasse'))
    expect(screen.getByRole('heading').textContent).toBe('Meine Klasse')
    expect(screen.getByText('Ida Roth')).toBeTruthy()
  })
})

describe('careerLabel', () => {
  it('names the panel after what you do', () => {
    expect(careerLabel({ ...game, school: null, career: { track: 'STUDY' } } as unknown as Game)).toBe('Studium')
  })
})

const depot = {
  regime: 'Normal',
  valueCents: 0,
  investedCents: 0,
  products: [
    {
      id: 'world',
      name: 'Globus Welt',
      description: 'Breit gestreut.',
      kind: 'FUND',
      dividend: 0,
      history: [6000, 6500],
      valueCents: 0,
      investedCents: 0,
      monthlyPlan: 0,
      blocker: null,
    },
  ],
}

describe('FinancePanel', () => {
  it('splits the budget into income and costs', () => {
    const budget = [
      { label: 'Gehalt (brutto)', monthlyCents: 300000, kind: 'EARNED' },
      { label: 'Lohnsteuer', monthlyCents: -30000, kind: 'TAX' },
      { label: 'Miete WG', monthlyCents: -45000, kind: 'COST' },
      { label: 'Sparplan Welt', monthlyCents: -10000, kind: 'SAVING' },
    ]
    const finance = { homes: [], cars: [], loans: [], loanOffers: [], depot }
    show(<FinancePanel game={{ ...game, budget, finance, moneyCents: 0 } as unknown as Game} run={vi.fn()} />)
    fireEvent.click(screen.getByText('Budget'))
    fireEvent.click(screen.getByText('Einkommen'))
    expect(screen.getByText('Netto').nextSibling?.textContent).toMatch(/2.700/)
    back()
    fireEvent.click(screen.getByText('Ausgaben'))
    expect(screen.getByText('Miete WG')).toBeTruthy()
    expect(screen.getByText('Sparplan Welt')).toBeTruthy()
  })

  it('buys the chosen amount of a fund', () => {
    const run = vi.fn()
    const finance = { homes: [], cars: [], loans: [], loanOffers: [], depot }
    show(<FinancePanel game={{ ...game, budget: [], finance, moneyCents: 0 } as unknown as Game} run={run} />)
    fireEvent.click(screen.getByText('Investieren'))
    fireEvent.click(screen.getByText('Fonds'))
    fireEvent.change(screen.getByRole('spinbutton'), { target: { value: '250' } })
    fireEvent.click(screen.getByText('Kaufen'))
    expect(run).toHaveBeenCalledOnce()
  })
})

describe('PeoplePanel', () => {
  it('shows classmates in their own group and lets you spend time with them', () => {
    const run = vi.fn()
    show(<PeoplePanel game={game} run={run} />)
    expect(screen.queryByText('Ida Roth')).toBeNull()

    fireEvent.click(screen.getByText('Klasse'))
    fireEvent.click(screen.getByText('Ida Roth'))
    fireEvent.click(screen.getByText('Zeit verbringen'))

    expect(run).toHaveBeenCalledOnce()
  })
})

describe('SportPanel', () => {
  it('lets a pro negotiate an offer and shows the league table', () => {
    const run = vi.fn()
    const athlete = {
      sport: 'Fußball',
      kind: 'TEAM',
      league: 'Erste Liga',
      stat: 'Tore',
      skill: 82,
      attributes: { Schuss: 85, Tempo: 80, Technik: 81 },
      pro: true,
      retired: false,
      team: 'SC Talheim',
      salary: 400000,
      yearsLeft: 1,
      offers: [{ team: 'FC Sternbach', salary: 900000, years: 3, negotiated: false }],
      seasons: [
        { age: 20, team: 'SC Talheim', rank: 2, rating: 80, stat: 17.6, table: ['FC Sternbach', 'SC Talheim'] },
      ],
      trophies: [],
      strengths: { 'FC Sternbach': 90, 'SC Talheim': 67 },
    }
    const sport = { choices: [], blocker: 'Du bist schon Profi.', athlete }
    const drill = { id: 'sport-drill-1', name: 'Einzeltraining', kind: 'SPORT', timeCost: 1, cost: 0, focus: 1 }
    show(<SportPanel game={{ ...game, activities: [drill], sport } as unknown as Game} run={run} />)
    expect(screen.getByText('Tempo trainieren')).toBeTruthy()
    fireEvent.click(screen.getByText('Mehr Gehalt fordern'))
    expect(run).toHaveBeenCalledOnce()
    fireEvent.click(screen.getByText('Tabelle'))
    expect(screen.getByText('2. SC Talheim')).toBeTruthy()
  })
})

describe('CareerPanel for a pro', () => {
  it('shows the pro career as your job', () => {
    const athlete = {
      sport: 'Tennis',
      league: 'Welttour',
      skill: 80,
      attributes: {},
      pro: true,
      offers: [],
      seasons: [],
      trophies: [],
    }
    const props = { ...game, sport: { athlete }, activities: [], sideJobs: [], degrees: [], paths: [] }
    show(<CareerPanel game={props as unknown as Game} run={vi.fn()} />)
    expect(screen.getByText('Dein Beruf ist Tennis: Profi auf der Welttour.')).toBeTruthy()
    expect(screen.getByText('Karriere beenden')).toBeTruthy()
  })
})

describe('DoctorPanel', () => {
  it('shows your share of a treatment', () => {
    const run = vi.fn()
    const health = {
      insurance: 'basic',
      viaParents: false,
      plans: [{ id: 'basic', name: 'Basis', description: '', monthly: 90, share: 0.3 }],
      illnesses: [{ id: 'flu', name: 'Grippe', fullCost: 150, cost: 45 }],
      checkUpCost: 36,
      checkUpBlocker: null,
    }
    render(<DoctorPanel game={{ ...game, health } as unknown as Game} run={run} />)
    expect(screen.getByText(/45 € Eigenanteil/)).toBeTruthy()
    fireEvent.click(screen.getByText('Behandeln: Grippe'))
    expect(run).toHaveBeenCalledOnce()
  })
})

describe('PensionPanel', () => {
  it('shows the pension gap and retires with deduction before 67', () => {
    const run = vi.fn()
    const pension = {
      points: 30,
      now: 1000,
      expected: 1500,
      regularAge: 67,
      earliestAge: 63,
      retiredAt: null,
      retireBlocker: null,
      products: [],
    }
    const budget = [
      { label: 'Gehalt (brutto)', monthlyCents: 400000, kind: 'EARNED' },
      { label: 'Lohnsteuer', monthlyCents: -150000, kind: 'TAX' },
    ]
    render(<PensionPanel game={{ ...game, age: 64, budget, pension } as unknown as Game} run={run} />)
    expect(screen.getByText('Rentenlücke').nextSibling?.textContent).toMatch(/1.000/)
    fireEvent.click(screen.getByText('In Rente gehen, Vorsorge als Monatsrente'))
    expect(run).toHaveBeenCalledOnce()
  })
})

describe('OptionsPanel', () => {
  it('starts a new life only after asking', () => {
    const onNewLife = vi.fn()
    const alive = { ...game, name: 'Mia', age: 30, alive: true, moneyCents: 0 } as Game
    show(<OptionsPanel game={alive} dark={false} onToggleTheme={vi.fn()} onNewLife={onNewLife} />)
    fireEvent.click(screen.getByText('Neues Leben starten'))
    expect(onNewLife).not.toHaveBeenCalled()
    back()
    fireEvent.click(screen.getByText('Neues Leben starten'))
    fireEvent.click(screen.getByText('Ja, neu anfangen'))
    expect(onNewLife).toHaveBeenCalledOnce()
  })
})
