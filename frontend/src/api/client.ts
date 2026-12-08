import type { components } from './schema'

export type Game = components['schemas']['GameDto']
export type Person = components['schemas']['PersonDto']
export type Option = components['schemas']['OptionDto']
export type FeedEntry = components['schemas']['FeedEntry']
export type Stat = 'HAPPINESS' | 'HEALTH' | 'INTELLIGENCE' | 'LOOKS' | 'STRESS'

export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

const PLAYER_KEY = 'finlife.player'

const request = async <T>(method: string, path: string, player?: string): Promise<T> => {
  const response = await fetch(`/api${path}`, { method, headers: player ? { 'X-Player-Id': player } : {} })
  const body = await response.json()
  if (!response.ok) throw new ApiError(response.status, body.detail ?? 'Etwas ist schiefgelaufen.')
  return body
}

/** One anonymous player per browser, created on first visit. */
const player = async (): Promise<string> =>
  localStorage.getItem(PLAYER_KEY) ??
  (await request<{ id: string }>('POST', '/players').then(({ id }) => (localStorage.setItem(PLAYER_KEY, id), id)))

const call = async (method: string, path: string) => request<Game>(method, path, await player())

const isNotFound = (e: unknown) => e instanceof ApiError && e.status === 404

/** Starts a life; a player unknown to the server (e.g. after a database reset) gets a fresh identity. */
const start = () =>
  call('POST', '/games').catch((e) => {
    if (!isNotFound(e)) throw e
    localStorage.removeItem(PLAYER_KEY)
    return call('POST', '/games')
  })

export const api = {
  current: () =>
    call('GET', '/games/current').catch((e) => {
      if (!isNotFound(e)) throw e
      return start()
    }),
  start,
  continueAs: (game: string, child: number) => call('POST', `/games/${game}/heirs/${child}`),
  bequeath: (game: string, heir: number | null) =>
    call('PUT', `/games/${game}/testament${heir == null ? '' : `?heir=${heir}`}`),
  advance: (game: string) => call('POST', `/games/${game}/advance`),
  perform: (game: string, activity: string, travel = 'ECONOMY') =>
    call('POST', `/games/${game}/activities/${activity}?travel=${travel}`),
  interact: (game: string, person: number, action: string) =>
    call('POST', `/games/${game}/people/${person}/actions/${action}`),
  meet: (game: string, activity: string, female: boolean | null) =>
    call('POST', `/games/${game}/dating/${activity}${female == null ? '' : `?female=${female}`}`),
  answer: (game: string, decision: number, option: string) =>
    call('POST', `/games/${game}/decisions/${decision}/${option}`),
  startCareer: (game: string, track: string, path: string) => call('PUT', `/games/${game}/career/${track}/${path}`),
  switchEmployer: (game: string) => call('PUT', `/games/${game}/career/employer`),
  quitCareer: (game: string) => call('DELETE', `/games/${game}/career`),
  overtime: (game: string, on: boolean) => call('PUT', `/games/${game}/career/overtime/${on}`),
  moveTo: (game: string, home: string, cash = false, letOld = false) =>
    call('PUT', `/games/${game}/home/${home}?cash=${cash}&letOld=${letOld}`),
  moveHome: (game: string, letOld = false) => call('DELETE', `/games/${game}/home?letOld=${letOld}`),
  buyToLet: (game: string, home: string, cash: boolean) => call('POST', `/games/${game}/rentals/${home}?cash=${cash}`),
  sellRental: (game: string, home: string) => call('DELETE', `/games/${game}/rentals/${home}`),
  buyCar: (game: string, car: string) => call('PUT', `/games/${game}/car/${car}`),
  sellCar: (game: string) => call('DELETE', `/games/${game}/car`),
  borrow: (game: string, offer: string) => call('POST', `/games/${game}/loans/${offer}`),
  repay: (game: string, index: number) => call('DELETE', `/games/${game}/loans/${index}`),
  buy: (game: string, product: string, euros: number) => call('POST', `/games/${game}/invest/${product}/buy/${euros}`),
  sell: (game: string, product: string, euros: number) =>
    call('POST', `/games/${game}/invest/${product}/sell/${euros}`),
  plan: (game: string, product: string, monthly: number) =>
    call('PUT', `/games/${game}/invest/${product}/plan/${monthly}`),
  joinSport: (game: string, sport: string) => call('PUT', `/games/${game}/sport/${sport}`),
  quitSport: (game: string) => call('DELETE', `/games/${game}/sport`),
  applyToTeam: (game: string, team: string) => call('POST', `/games/${game}/sport/apply/${encodeURIComponent(team)}`),
  answerOffer: (game: string, index: number, answer: 'ACCEPT' | 'REJECT' | 'NEGOTIATE') =>
    call('POST', `/games/${game}/sport/offers/${index}/${answer}`),
  found: (game: string, type: string) => call('PUT', `/games/${game}/business/${type}`),
  staff: (game: string, delta: number) => call('POST', `/games/${game}/business/staff/${delta}`),
  sellBusiness: (game: string) => call('DELETE', `/games/${game}/business`),
  gamble: (game: string, gamble: string, stake: number) => call('POST', `/games/${game}/gamble/${gamble}/${stake}`),
  checkUp: (game: string) => call('POST', `/games/${game}/doctor/check-up`),
  treat: (game: string, illness: string) => call('POST', `/games/${game}/doctor/treat/${illness}`),
  insure: (game: string, plan: string) => call('PUT', `/games/${game}/insurance/${plan}`),
  retire: (game: string, payout: 'PLAN' | 'LUMP_SUM') => call('POST', `/games/${game}/retire/${payout}`),
  provide: (game: string, product: string, monthly: number) =>
    call('PUT', `/games/${game}/provisions/${product}/${monthly}`),
  cancelProvision: (game: string, product: string) => call('DELETE', `/games/${game}/provisions/${product}`),
  takeSideJob: (game: string, job: string) => call('PUT', `/games/${game}/side-jobs/${job}`),
  quitSideJob: (game: string, job: string) => call('DELETE', `/games/${game}/side-jobs/${job}`),
}
