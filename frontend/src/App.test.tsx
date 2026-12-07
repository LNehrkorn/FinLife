import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import type { Game } from './api/client'
import { optionHint, statChanges } from './format'
import { DecisionPanel } from './panels/DecisionPanel'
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
  people: [person(1, 'Mia Berger', 'MOTHER'), person(2, 'Ida Roth', 'CLASSMATE')],
} as unknown as Game

describe('statChanges', () => {
  it('lists only what changed', () => {
    expect(statChanges(game, { ...game, stats: { ...stats, HEALTH: 82, STRESS: 17 } })).toBe('Gesundheit +2, Stress −3')
  })
})

describe('optionHint', () => {
  it('shows how often a limited job is still possible', () => {
    const lawn = { id: 'lawn', name: 'Rasen', description: 'Nachbarn', timeCost: 1, cost: -15, usesLeft: 2 }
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

describe('PeoplePanel', () => {
  it('shows classmates in their own tab and lets you spend time with them', () => {
    const run = vi.fn()
    render(<PeoplePanel game={game} run={run} />)
    expect(screen.queryByText('Ida Roth')).toBeNull()

    fireEvent.click(screen.getByText('Klasse'))
    fireEvent.click(screen.getByText('Ida Roth'))
    fireEvent.click(screen.getByText('Zeit verbringen'))

    expect(run).toHaveBeenCalledOnce()
  })
})
