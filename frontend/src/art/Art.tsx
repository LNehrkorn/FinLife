/** Soft, rounded vector illustrations (64×64 viewBox), drawn for SickLIfe. */
const INK = '#3b3355'

type Look = { hair?: string; shirt?: string; c?: string }

const ART = {
  avatar: (o) =>
    `<path d="M8 64C8 48 19 41 32 41S56 48 56 64Z" fill="${o.shirt}"/><path d="M20 50q12 6 24 0" stroke="#fff" stroke-opacity=".35" stroke-width="3" fill="none" stroke-linecap="round"/><rect x="27" y="34" width="10" height="10" rx="4" fill="#f3b994"/><circle cx="32" cy="25" r="15" fill="#ffd3b0"/><path d="M16 26C15 12 25 8 33 8c10 0 16 7 15 18-4-7-11-9-19-8-6 1-10 4-13 8z" fill="${o.hair}"/><circle cx="26" cy="27" r="2.2" fill="${INK}"/><circle cx="38" cy="27" r="2.2" fill="${INK}"/><path d="M27 33q5 4 10 0" stroke="${INK}" stroke-width="2.4" fill="none" stroke-linecap="round"/><circle cx="22" cy="32" r="3" fill="#ff8fa3" opacity=".5"/><circle cx="42" cy="32" r="3" fill="#ff8fa3" opacity=".5"/>`,
  baby: (o) =>
    `<path d="M12 64c0-14 9-20 20-20s20 6 20 20z" fill="#ffb8d0"/><circle cx="32" cy="30" r="18" fill="#ffd3b0"/><path d="M31 12q6 0 4 6" stroke="${o.hair || '#a0704c'}" stroke-width="3" fill="none" stroke-linecap="round"/><circle cx="25" cy="31" r="2.2" fill="${INK}"/><circle cx="39" cy="31" r="2.2" fill="${INK}"/><path d="M28 38q4 3 8 0" stroke="${INK}" stroke-width="2.4" fill="none" stroke-linecap="round"/><circle cx="20" cy="36" r="3.5" fill="#ff8fa3" opacity=".5"/><circle cx="44" cy="36" r="3.5" fill="#ff8fa3" opacity=".5"/>`,
  smile: (o) =>
    `<circle cx="32" cy="32" r="26" fill="${o.c || '#ffc845'}"/><circle cx="23" cy="21" r="7" fill="#fff" opacity=".35"/><circle cx="24" cy="29" r="3.4" fill="${INK}"/><circle cx="40" cy="29" r="3.4" fill="${INK}"/><path d="M22 38q10 10 20 0" stroke="${INK}" stroke-width="4" fill="none" stroke-linecap="round"/><circle cx="17" cy="38" r="4" fill="#ff8fa3" opacity=".6"/><circle cx="47" cy="38" r="4" fill="#ff8fa3" opacity=".6"/>`,
  heart: () =>
    `<path d="M32 55C10 41 5 27 13 17c7-8 16-6 19 2 3-8 12-10 19-2 8 10 3 24-19 38z" fill="#ff5d73"/><ellipse cx="21" cy="23" rx="5" ry="4" fill="#fff" opacity=".5"/>`,
  bulb: () =>
    `<circle cx="32" cy="26" r="18" fill="#ffd65a"/><circle cx="25" cy="19" r="5" fill="#fff" opacity=".5"/><rect x="24" y="41" width="16" height="9" rx="3" fill="#cfc9df"/><rect x="26" y="50" width="12" height="6" rx="3" fill="#a59dbd"/>`,
  star: () =>
    `<path d="M30 6c3 17 8 22 24 26-16 3-21 8-24 26-3-18-8-23-24-26 16-4 21-9 24-26z" fill="#ff7eb6"/><path d="M50 6c1 5 2 7 7 8-5 1-6 3-7 8-1-5-2-7-7-8 5-1 6-3 7-8z" fill="#ffb3d4"/>`,
  bolt: () =>
    `<path d="M37 4 13 36h16l-4 24 26-36H35z" fill="#ff9a3d" stroke="#ff9a3d" stroke-width="3" stroke-linejoin="round"/>`,
  dumbbell: () =>
    `<rect x="12" y="29" width="40" height="6" rx="3" fill="#bdb6cf"/><rect x="4" y="16" width="11" height="32" rx="5" fill="#5b8def"/><rect x="49" y="16" width="11" height="32" rx="5" fill="#5b8def"/><rect x="14" y="21" width="6" height="22" rx="3" fill="#3f6fd1"/><rect x="44" y="21" width="6" height="22" rx="3" fill="#3f6fd1"/><rect x="6" y="19" width="3" height="12" rx="1.5" fill="#fff" opacity=".5"/>`,
  tree: (o) =>
    `<rect x="28" y="36" width="8" height="24" rx="4" fill="#a0704c"/><circle cx="20" cy="32" r="13" fill="${o.c || '#57c27a'}"/><circle cx="44" cy="32" r="13" fill="${o.c || '#57c27a'}"/><circle cx="32" cy="22" r="17" fill="${o.c || '#57c27a'}"/><circle cx="26" cy="16" r="5" fill="#fff" opacity=".3"/>`,
  book: () =>
    `<path d="M6 18q13-6 26 2v36q-13-7-26-2z" fill="#fff" stroke="#e2dcef" stroke-width="2"/><path d="M58 18q-13-6-26 2v36q13-7 26-2z" fill="#fff" stroke="#e2dcef" stroke-width="2"/><path d="M12 28q8-3 15 1M12 36q8-3 15 1M37 29q7-4 15-1M37 37q7-4 15-1" stroke="#c9c2dc" stroke-width="2.4" fill="none" stroke-linecap="round"/><path d="M4 54q14-6 28 4 14-10 28-4v4q-14-5-28 4-14-9-28-4z" fill="#ff9a3d"/>`,
  lotus: () =>
    `<ellipse cx="32" cy="30" rx="9" ry="20" fill="#c69cff"/><ellipse cx="32" cy="34" rx="9" ry="18" fill="#b183ff" transform="rotate(-40 32 46)"/><ellipse cx="32" cy="34" rx="9" ry="18" fill="#b183ff" transform="rotate(40 32 46)"/><ellipse cx="32" cy="54" rx="22" ry="5" fill="#8fd6c2"/>`,
  medkit: () =>
    `<path d="M24 18v-5a4 4 0 0 1 4-4h8a4 4 0 0 1 4 4v5" stroke="#d6d0e4" stroke-width="4" fill="none"/><rect x="6" y="18" width="52" height="38" rx="10" fill="#fff" stroke="#efe9f5" stroke-width="2"/><rect x="27" y="25" width="10" height="24" rx="3" fill="#ff5d73"/><rect x="20" y="32" width="24" height="10" rx="3" fill="#ff5d73"/>`,
  bank: () =>
    `<path d="M6 24 32 8l26 16z" fill="#8f9bd6" stroke="#8f9bd6" stroke-width="3" stroke-linejoin="round"/><rect x="8" y="24" width="48" height="5" rx="2" fill="#b9c1ea"/>${[12, 22, 32, 42].map((x) => `<rect x="${x + 1}" y="31" width="8" height="18" rx="3" fill="#e3e7fa"/>`).join('')}<rect x="6" y="50" width="52" height="8" rx="3" fill="#8f9bd6"/><circle cx="32" cy="18" r="3" fill="#ffc845"/>`,
  case: () =>
    `<path d="M24 20v-5a4 4 0 0 1 4-4h8a4 4 0 0 1 4 4v5" stroke="#8a5a3a" stroke-width="4" fill="none"/><rect x="6" y="20" width="52" height="36" rx="9" fill="#d39563"/><rect x="6" y="32" width="52" height="5" fill="#b97a4b"/><rect x="28" y="30" width="8" height="10" rx="2" fill="#ffc845"/>`,
  coin: () =>
    `<circle cx="32" cy="32" r="24" fill="#ffc845"/><circle cx="32" cy="32" r="17" fill="none" stroke="#f0a92a" stroke-width="3"/><text x="32" y="41" text-anchor="middle" font-family="Fredoka,Nunito,sans-serif" font-weight="600" font-size="24" fill="#e0962a">€</text>`,
  sick: () =>
    `<circle cx="30" cy="34" r="24" fill="#a8e0a0"/><circle cx="22" cy="24" r="6" fill="#fff" opacity=".35"/><path d="M19 31q4-3 8 0M33 31q4-3 8 0" stroke="${INK}" stroke-width="3" fill="none" stroke-linecap="round"/><path d="M22 44q8-5 16 0" stroke="${INK}" stroke-width="3.4" fill="none" stroke-linecap="round"/><rect x="44" y="4" width="8" height="34" rx="4" fill="#fff" stroke="#d6d0e4" stroke-width="2" transform="rotate(25 48 21)"/><circle cx="41" cy="37" r="6" fill="#ff5d73"/>`,
  people: () =>
    `<circle cx="42" cy="24" r="11" fill="#ffd3b0"/><path d="M31 22c0-9 6-12 11-12s11 3 11 12c-3-4-7-5-11-5s-8 1-11 5z" fill="#c2603e"/><path d="M26 60c0-13 7-19 16-19s16 6 16 19z" fill="#ff9ec4"/><circle cx="22" cy="28" r="12" fill="#ffd3b0"/><path d="M10 27c0-10 6-13 12-13s12 3 12 13c-3-5-8-6-12-6s-9 1-12 6z" fill="#6b3e26"/><path d="M4 62c0-14 8-20 18-20s18 6 18 20z" fill="#5b8def"/><circle cx="18" cy="29" r="1.8" fill="#3b3355"/><circle cx="26" cy="29" r="1.8" fill="#3b3355"/><circle cx="38" cy="25" r="1.6" fill="#3b3355"/><circle cx="46" cy="25" r="1.6" fill="#3b3355"/>`,
  sun: () =>
    `<circle cx="32" cy="32" r="12" fill="#ffc845"/>${[0, 45, 90, 135, 180, 225, 270, 315].map((a) => `<rect x="30" y="6" width="4" height="9" rx="2" fill="#ffc845" transform="rotate(${a} 32 32)"/>`).join('')}`,
  moon: () => `<path d="M40 8a24 24 0 1 0 16 38A20 20 0 0 1 40 8z" fill="#a99dff"/>`,
  gear: () =>
    `${[0, 45, 90, 135, 180, 225, 270, 315].map((a) => `<rect x="27" y="6" width="10" height="14" rx="3" fill="#9a90b8" transform="rotate(${a} 32 32)"/>`).join('')}<circle cx="32" cy="32" r="18" fill="#9a90b8"/><circle cx="32" cy="32" r="7" fill="#fff"/>`,
} satisfies Record<string, (o: Look) => string>

export type ArtName = keyof typeof ART

export const Art = ({ name, size, look = {} }: { name: ArtName; size: number; look?: Look }) => (
  <svg
    viewBox="0 0 64 64"
    width={size}
    height={size}
    aria-hidden="true"
    dangerouslySetInnerHTML={{ __html: ART[name](look) }}
  />
)
