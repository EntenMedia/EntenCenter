import type { NasMediaItem } from '../types/marcente';

export interface MovieFranchise {
  id: string;
  name: string;
  movies: NasMediaItem[];
  coverUrl: string;
  yearsLabel: string;
  watchedCount: number;
  totalCount: number;
  totalDurationMinutes: number;
  isKnownFranchise: boolean;
}

interface KnownFranchiseRule {
  id: string;
  name: string;
  /** Matches normalized title (lowercase, collapsed spaces). */
  patterns: RegExp[];
  /** Exact normalized titles (for franchises like James Bond where titles don't share a prefix). */
  exactTitles?: string[];
  /** Optional canonical release/part order map (normalized title -> order index) when year is missing. */
  orderMap?: Record<string, number>;
}

function normalizeFranchiseText(raw?: string | null): string {
  if (!raw) return '';
  return raw
    .toLowerCase()
    .replace(/[’'`´]/g, "'")
    .replace(/[–—]/g, '-')
    .replace(/&/g, ' & ')
    .replace(/[^a-z0-9äöüß&:'\-.\s]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
}

function stripLeadingYearAndNoise(title: string): string {
  return title
    .replace(/\(\s*(?:19|20)\d{2}\s*\)\s*$/g, '')
    .replace(/\[\s*[^\]]+\s*\]\s*$/g, '')
    .trim();
}

function normalizeForExactMatch(raw?: string | null): string {
  return normalizeFranchiseText(stripLeadingYearAndNoise(raw ?? ''))
    .replace(/^james bond(?:\s*007)?\s*[:\-]\s*/i, '')
    .replace(/^007\s*[:\-]\s*/i, '')
    .replace(/[,.:;!?()[\]]+/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
}

const KNOWN_FRANCHISES: KnownFranchiseRule[] = [
  {
    id: 'james-bond',
    name: 'James Bond (007)',
    patterns: [
      /\bjames\s+bond\b/,
      /(?:^|\s)007\b/,
    ],
    exactTitles: [
      // Eon-Reihe (Deutsch & Englisch)
      'dr no',
      'james bond jagt dr no',
      'from russia with love',
      'liebesgrüße aus moskau',
      'liebesgruesse aus moskau',
      'goldfinger',
      'thunderball',
      'feuerball',
      'you only live twice',
      'man lebt nur zweimal',
      'on her majestys secret service',
      "on her majesty's secret service",
      'im geheimdienst ihrer majestät',
      'im geheimdienst ihrer majestaet',
      'diamonds are forever',
      'diamantenfieber',
      'live and let die',
      'leben und sterben lassen',
      'the man with the golden gun',
      'der mann mit dem goldenen colt',
      'the spy who loved me',
      'der spion der mich liebte',
      'moonraker',
      'moonraker streng geheim',
      'for your eyes only',
      'in tödlicher mission',
      'in toedlicher mission',
      'octopussy',
      'never say never again',
      'sag niemals nie',
      'a view to a kill',
      'im angesicht des todes',
      'the living daylights',
      'der hauch des todes',
      'licence to kill',
      'license to kill',
      'lizenz zum töten',
      'lizenz zum toeten',
      'goldeneye',
      'tomorrow never dies',
      'der morgen stirbt nie',
      'the world is not enough',
      'die welt ist nicht genug',
      'die another day',
      'stirb an einem anderen tag',
      'casino royale',
      'quantum of solace',
      'ein quantum trost',
      'skyfall',
      'spectre',
      'no time to die',
      'keine zeit zu sterben',
    ],
  },
  {
    id: 'harry-potter',
    name: 'Harry Potter',
    patterns: [/\bharry\s+potter\b/],
  },
  {
    id: 'fantastic-beasts',
    name: 'Phantastische Tierwesen',
    patterns: [/\bphantastische\s+tierwesen\b/, /\bfantastic\s+beasts\b/],
  },
  {
    id: 'lord-of-the-rings',
    name: 'Der Herr der Ringe',
    patterns: [/\bherr\s+der\s+ringe\b/, /\blord\s+of\s+the\s+rings\b/],
  },
  {
    id: 'the-hobbit',
    name: 'Der Hobbit',
    patterns: [/(?:^|\b)(?:der\s+|the\s+)?hobbit\b/],
  },
  {
    id: 'star-wars',
    name: 'Star Wars',
    patterns: [
      /\bstar\s+wars\b/,
      /\bkrieg\s+der\s+sterne\b/,
      /\brogue\s+one\b/,
      /\bsolo\s*:\s*a\s+star\s+wars\b/,
    ],
  },
  {
    id: 'fast-and-furious',
    name: 'Fast & Furious',
    patterns: [
      /\bfast\s*(?:&|and|und)\s*furious\b/,
      /\bthe\s+fast\s+and\s+the\s+furious\b/,
      /\b2\s+fast\s+2\s+furious\b/,
      /\bhobbs\s*(?:&|and)\s*shaw\b/,
      /\bfast\s+x\b/,
      /\bf9\b/,
    ],
  },
  {
    id: 'mission-impossible',
    name: 'Mission: Impossible',
    patterns: [/\bmission\s*[:\-]?\s*impossible\b/],
  },
  {
    id: 'john-wick',
    name: 'John Wick',
    patterns: [/\bjohn\s+wick\b/],
  },
  {
    id: 'die-hard',
    name: 'Stirb langsam',
    patterns: [/\bstirb\s+langsam\b/, /\bdie\s+hard\b/],
  },
  {
    id: 'matrix',
    name: 'Matrix',
    patterns: [/(?:^|\b)(?:the\s+|die\s+)?matrix(?:\s|$|:|-)/],
  },
  {
    id: 'jurassic',
    name: 'Jurassic Park / World',
    patterns: [/\bjurassic\s+(?:park|world)\b/, /\bverlorene\s+welt\s*:\s*jurassic\b/],
  },
  {
    id: 'back-to-the-future',
    name: 'Zurück in die Zukunft',
    patterns: [/\bzur(?:ü|ue)ck\s+in\s+die\s+zukunft\b/, /\bback\s+to\s+the\s+future\b/],
  },
  {
    id: 'pirates-of-the-caribbean',
    name: 'Fluch der Karibik',
    patterns: [/\bfluch\s+der\s+karibik\b/, /\bpirates\s+of\s+the\s+caribbean\b/],
  },
  {
    id: 'batman',
    name: 'Batman / The Dark Knight',
    patterns: [
      /\bbatman\b/,
      /\bthe\s+dark\s+knight\b/,
      /\bdark\s+knight\s+rises\b/,
    ],
  },
  {
    id: 'spider-man',
    name: 'Spider-Man',
    patterns: [/\bspider[\s\-]?man\b/],
  },
  {
    id: 'avengers',
    name: 'Avengers',
    patterns: [/\bavengers\b/],
  },
  {
    id: 'iron-man',
    name: 'Iron Man',
    patterns: [/\biron\s+man\b/],
  },
  {
    id: 'captain-america',
    name: 'Captain America',
    patterns: [/\bcaptain\s+america\b/],
  },
  {
    id: 'thor',
    name: 'Thor',
    patterns: [/^thor(?:\s|$|:|-)/],
  },
  {
    id: 'guardians-of-the-galaxy',
    name: 'Guardians of the Galaxy',
    patterns: [/\bguardians\s+of\s+the\s+galaxy\b/],
  },
  {
    id: 'indiana-jones',
    name: 'Indiana Jones',
    patterns: [/\bindiana\s+jones\b/, /\bj(?:ä|ae)ger\s+des\s+verlorenen\s+schatzes\b/],
  },
  {
    id: 'shrek',
    name: 'Shrek',
    patterns: [/\bshrek\b/],
  },
  {
    id: 'ice-age',
    name: 'Ice Age',
    patterns: [/\bice\s+age\b/],
  },
  {
    id: 'toy-story',
    name: 'Toy Story',
    patterns: [/\btoy\s+story\b/],
  },
  {
    id: 'mad-max',
    name: 'Mad Max',
    patterns: [/\bmad\s+max\b/, /\bfuriosa\b/],
  },
  {
    id: 'rocky-creed',
    name: 'Rocky / Creed',
    patterns: [/\brocky(?:\s+(?:ii|iii|iv|v|2|3|4|5|balboa)|$)/, /\bcreed(?:\s+(?:ii|iii|2|3)|$|\s*[:\-])/],
  },
  {
    id: 'alien',
    name: 'Alien',
    patterns: [/^alien(?:s|\s|$|:|-)/, /\bprometheus\b/],
  },
  {
    id: 'terminator',
    name: 'Terminator',
    patterns: [/\bterminator\b/],
  },
  {
    id: 'godfather',
    name: 'Der Pate',
    patterns: [/\bder\s+pate\b/, /\bthe\s+godfather\b/],
  },
  {
    id: 'bourne',
    name: 'Jason Bourne',
    patterns: [
      /\bbourne\b/,
    ],
  },
  {
    id: 'hangover',
    name: 'Hangover',
    patterns: [/\bhangover\b/],
  },
  {
    id: 'scary-movie',
    name: 'Scary Movie',
    patterns: [/\bscary\s+movie\b/],
  },
  {
    id: 'american-pie',
    name: 'American Pie',
    patterns: [/\bamerican\s+pie\b/],
  },
  {
    id: 'fack-ju-goehte',
    name: 'Fack ju Göhte',
    patterns: [/\bfack\s+ju\s+g(?:ö|oe)hte\b/],
  },
  {
    id: 'maennerherzen',
    name: 'Männerherzen',
    patterns: [/\bm(?:ä|ae)nnerherzen\b/],
  },
  {
    id: 'hunger-games',
    name: 'Die Tribute von Panem',
    patterns: [/\btribute\s+von\s+panem\b/, /\bhunger\s+games\b/],
  },
  {
    id: 'twilight',
    name: 'Twilight',
    patterns: [/\btwilight\b/],
  },
  {
    id: 'dune',
    name: 'Dune',
    patterns: [/^dune(?:\s|$|:|-)/],
  },
  {
    id: 'avatar',
    name: 'Avatar',
    patterns: [/^avatar(?:\s|$|:|-)/],
  },
  {
    id: 'top-gun',
    name: 'Top Gun',
    patterns: [/\btop\s+gun\b/],
  },
  {
    id: 'kill-bill',
    name: 'Kill Bill',
    patterns: [/\bkill\s+bill\b/],
  },
  {
    id: 'oceans',
    name: "Ocean's",
    patterns: [/\bocean'?s\s+(?:eleven|twelve|thirteen|8|eight|11|12|13)\b/],
  },
  {
    id: 'despicable-me',
    name: 'Ich – Einfach unverbesserlich',
    patterns: [/\beinfach\s+unverbesserlich\b/, /\bdespicable\s+me\b/, /\bminions\b/],
  },
  {
    id: 'rambo',
    name: 'Rambo',
    patterns: [/\brambo\b/, /\bfirst\s+blood\b/],
  },
  {
    id: 'men-in-black',
    name: 'Men in Black',
    patterns: [/\bmen\s+in\s+black\b/],
  },
  {
    id: 'transformers',
    name: 'Transformers',
    patterns: [/\btransformers\b/],
  },
  {
    id: 'x-men',
    name: 'X-Men',
    patterns: [/\bx[\s\-]?men\b/],
  },
  {
    id: 'deadpool',
    name: 'Deadpool',
    patterns: [/\bdeadpool\b/],
  },
  {
    id: 'planet-of-the-apes',
    name: 'Planet der Affen',
    patterns: [/\bplanet\s+der\s+affen\b/, /\bplanet\s+of\s+the\s+apes\b/],
  },
  {
    id: 'scream',
    name: 'Scream',
    patterns: [/^scream(?:\s|$|:|-)/],
  },
  {
    id: 'saw',
    name: 'Saw',
    patterns: [/^saw(?:\s+(?:ii|iii|iv|v|vi|vii|x|[2-9]|10|3d)|$|\s*[:\-])/],
  },
  {
    id: 'conjuring',
    name: 'Conjuring',
    patterns: [/\bconjuring\b/],
  },
  {
    id: 'kingsman',
    name: 'Kingsman',
    patterns: [/\bkingsman\b/, /\bthe\s+king'?s\s+man\b/],
  },
  {
    id: 'sherlock-holmes',
    name: 'Sherlock Holmes',
    patterns: [/\bsherlock\s+holmes\b/],
  },
  {
    id: 'knives-out',
    name: 'Knives Out',
    patterns: [/\bknives\s+out\b/, /\bglass\s+onion\b/],
  },
  {
    id: 'kung-fu-panda',
    name: 'Kung Fu Panda',
    patterns: [/\bkung\s+fu\s+panda\b/],
  },
  {
    id: 'how-to-train-your-dragon',
    name: 'Drachenzähmen leicht gemacht',
    patterns: [/\bdrachenz(?:ä|ae)hmen\s+leicht\s+gemacht\b/, /\bhow\s+to\s+train\s+your\s+dragon\b/],
  },
  {
    id: 'finding-nemo',
    name: 'Findet Nemo / Dorie',
    patterns: [/\bfindet\s+(?:nemo|dorie)\b/, /\bfinding\s+(?:nemo|dory)\b/],
  },
  {
    id: 'cars',
    name: 'Cars',
    patterns: [/^cars(?:\s+[2-9]|\s|$|:|-)/],
  },
  {
    id: 'incredibles',
    name: 'Die Unglaublichen',
    patterns: [/\bdie\s+unglaublichen\b/, /\bthe\s+incredibles\b/],
  },
  {
    id: 'monsters-inc',
    name: 'Die Monster AG',
    patterns: [/\bmonster\s+(?:ag|uni|inc|university)\b/],
  },
  {
    id: 'madagascar',
    name: 'Madagascar',
    patterns: [/\bmadagascar\b/],
  },
  {
    id: 'bad-boys',
    name: 'Bad Boys',
    patterns: [/\bbad\s+boys\b/],
  },
  {
    id: 'rush-hour',
    name: 'Rush Hour',
    patterns: [/\brush\s+hour\b/],
  },
  {
    id: 'lethal-weapon',
    name: 'Lethal Weapon',
    patterns: [/\blethal\s+weapon\b/],
  },
  {
    id: 'karate-kid',
    name: 'Karate Kid',
    patterns: [/\bkarate\s+kid\b/],
  },
  {
    id: 'ghostbusters',
    name: 'Ghostbusters',
    patterns: [/\bghostbusters\b/],
  },
  {
    id: 'jumanji',
    name: 'Jumanji',
    patterns: [/\bjumanji\b/],
  },
  {
    id: 'paddington',
    name: 'Paddington',
    patterns: [/\bpaddington\b/],
  },
  {
    id: 'equalizer',
    name: 'The Equalizer',
    patterns: [/\b(?:the\s+)?equalizer\b/],
  },
  {
    id: 'taken',
    name: '96 Hours / Taken',
    patterns: [/\b96\s+hours\b/, /^taken(?:\s+[2-9]|\s|$|:|-)/],
  },
  {
    id: 'eberhofer',
    name: 'Eberhofer-Krimis',
    patterns: [/\b(?:dampfnudelblues|winterkartoffelkn(?:ö|oe)del|schweinskopf|grießnockerlaff(?:ä|ae)re|griessnockerlaff(?:ä|ae)re|sauerkrautkoma|leberk(?:ä|ae)sjunkie|kaiserschmarrndrama|guglhupfgeschwader|rehragout[\s\-]?rendezvous)\b/],
  },
  {
    id: 'sonic',
    name: 'Sonic the Hedgehog',
    patterns: [/\bsonic\s+the\s+hedgehog\b/],
  },
  {
    id: 'bibi-blocksberg',
    name: 'Bibi Blocksberg',
    patterns: [/\bbibi\s+blocksberg\b/, /\bbibi\s*(?:&|und)\s*tina\b/],
  },
  {
    id: 'die-drei-fragezeichen',
    name: 'Die drei ???',
    patterns: [/\bdie\s+drei\s+\?\?\?\b/],
  },
];

const GENERIC_PREFIX_STOPWORDS = new Set([
  'der',
  'die',
  'das',
  'the',
  'ein',
  'eine',
  'und',
  'and',
  'mein',
  'meine',
  'unsere',
  'film',
  'movie',
  'im',
  'in',
  'am',
  'an',
  'auf',
  'aus',
  'von',
  'für',
  'zu',
]);

const ROMAN_NUMERALS: Record<string, number> = {
  i: 1,
  ii: 2,
  iii: 3,
  iv: 4,
  v: 5,
  vi: 6,
  vii: 7,
  viii: 8,
  ix: 9,
  x: 10,
  xi: 11,
  xii: 12,
};

export function extractFranchisePartNumber(title: string): number | null {
  const cleaned = stripLeadingYearAndNoise(title).trim();
  const explicitMatch = cleaned.match(
    /(?:^|[\s:\-–])(?:teil|part|vol\.?|volume|chapter|kapitel|episode|ep\.?)\s*(\d{1,2}|xii|xi|ix|x|viii|vii|vi|iv|v|iii|ii|i)\b/i
  );
  if (explicitMatch) {
    const raw = explicitMatch[1].toLowerCase();
    if (/^\d+$/.test(raw)) return Number(raw);
    if (raw in ROMAN_NUMERALS) return ROMAN_NUMERALS[raw];
  }
  const trailingMatch = cleaned.match(
    /[\s:\-–]+(\d{1,2}|xii|xi|ix|x|viii|vii|vi|iv|v|iii|ii)(?:\s*[:\-–].*)?$/i
  );
  if (trailingMatch) {
    const raw = trailingMatch[1].toLowerCase();
    if (/^\d+$/.test(raw)) {
      const n = Number(raw);
      if (n >= 1 && n <= 25) return n;
    }
    if (raw in ROMAN_NUMERALS) return ROMAN_NUMERALS[raw];
  }
  return null;
}

function matchKnownFranchise(item: NasMediaItem): KnownFranchiseRule | null {
  const candidates = [item.title, item.originalTitle].filter(
    (v): v is string => typeof v === 'string' && v.trim().length > 0
  );
  for (const rawTitle of candidates) {
    const norm = normalizeFranchiseText(stripLeadingYearAndNoise(rawTitle));
    const exact = normalizeForExactMatch(rawTitle);
    if (!norm) continue;
    for (const rule of KNOWN_FRANCHISES) {
      if (rule.exactTitles && rule.exactTitles.includes(exact)) {
        return rule;
      }
      if (rule.patterns.some((re) => re.test(norm))) {
        return rule;
      }
    }
  }
  return null;
}

function extractDynamicPrefixKey(rawTitle: string): { key: string; displayName: string } | null {
  const cleaned = stripLeadingYearAndNoise(rawTitle).trim();
  if (!cleaned) return null;

  // 1) Prefix before ":", " - ", " – "
  const colonOrDash = cleaned.match(/^(.{4,48}?)(?:\s*[:–]\s+|\s+-\s+).+$/);
  if (colonOrDash) {
    const candidate = colonOrDash[1].trim();
    const norm = normalizeFranchiseText(candidate)
      .replace(/^(?:der|die|das|the)\s+/i, '')
      .trim();
    if (norm.length >= 4 && !GENERIC_PREFIX_STOPWORDS.has(norm)) {
      return { key: norm, displayName: candidate };
    }
  }

  // 2) Prefix before trailing sequel number / "Teil N" / "Part N" / Roman numeral
  const sequelMatch = cleaned.match(
    /^(.{4,48}?)\s+(?:(?:teil|part|vol\.?|volume|chapter|kapitel)\s*)?(\d{1,2}|ii|iii|iv|v|vi|vii|viii|ix|x)$/i
  );
  if (sequelMatch) {
    const candidate = sequelMatch[1].replace(/[:\-–\s]+$/, '').trim();
    const norm = normalizeFranchiseText(candidate)
      .replace(/^(?:der|die|das|the)\s+/i, '')
      .trim();
    if (norm.length >= 4 && !GENERIC_PREFIX_STOPWORDS.has(norm)) {
      return { key: norm, displayName: candidate };
    }
  }

  return null;
}

export function isMovieItemWatched(item: NasMediaItem): boolean {
  if (item.kind !== 'movie') return false;
  if (item.watchedWithoutDate) return true;
  const dur = Math.max(1, item.totalDurationMinutes || 90);
  return (item.watchedMinutes ?? 0) >= dur * 0.95;
}

function slugifyId(raw: string): string {
  return raw
    .toLowerCase()
    .replace(/ä/g, 'ae')
    .replace(/ö/g, 'oe')
    .replace(/ü/g, 'ue')
    .replace(/ß/g, 'ss')
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+|-+$/g, '')
    .slice(0, 64);
}

function compareFranchiseMovies(a: NasMediaItem, b: NasMediaItem): number {
  const yearA = a.year && a.year >= 1888 ? a.year : Number.MAX_SAFE_INTEGER;
  const yearB = b.year && b.year >= 1888 ? b.year : Number.MAX_SAFE_INTEGER;
  if (yearA !== yearB) return yearA - yearB;

  const partA = extractFranchisePartNumber(a.title) ?? 1;
  const partB = extractFranchisePartNumber(b.title) ?? 1;
  if (partA !== partB) return partA - partB;

  return a.title.localeCompare(b.title, 'de', { numeric: true, sensitivity: 'base' });
}

function buildYearsLabel(sortedMovies: NasMediaItem[]): string {
  const validYears = sortedMovies
    .map((m) => m.year)
    .filter((y): y is number => typeof y === 'number' && y >= 1888 && y <= 2100);
  if (validYears.length === 0) return '';
  const min = Math.min(...validYears);
  const max = Math.max(...validYears);
  return min === max ? String(min) : `${min}–${max}`;
}

export function buildMovieFranchises(items: NasMediaItem[]): MovieFranchise[] {
  const movies = items.filter((it) => it.kind === 'movie');
  if (movies.length < 2) return [];

  const buckets = new Map<
    string,
    { id: string; name: string; movies: NasMediaItem[]; isKnownFranchise: boolean }
  >();
  const unmatched: NasMediaItem[] = [];

  for (const movie of movies) {
    const known = matchKnownFranchise(movie);
    if (known) {
      const existing = buckets.get(known.id);
      if (existing) {
        existing.movies.push(movie);
      } else {
        buckets.set(known.id, {
          id: `franchise-${known.id}`,
          name: known.name,
          movies: [movie],
          isKnownFranchise: true,
        });
      }
    } else {
      unmatched.push(movie);
    }
  }

  // Dynamic fallback: group unmatched movies that share a sequel prefix
  // (also allow matching a base movie title like "Knives Out" against "Knives Out 2")
  const prefixCandidates = new Map<string, { displayName: string; movies: NasMediaItem[] }>();
  for (const movie of unmatched) {
    const dyn = extractDynamicPrefixKey(movie.title);
    if (dyn) {
      const entry = prefixCandidates.get(dyn.key);
      if (entry) {
        entry.movies.push(movie);
      } else {
        prefixCandidates.set(dyn.key, { displayName: dyn.displayName, movies: [movie] });
      }
    }
  }

  // Include base film with exact normalized title (e.g. "Dead Silence" + "Dead Silence 2")
  const usedDynamicIds = new Set<string>();
  for (const [key, entry] of prefixCandidates.entries()) {
    const exactBaseMatches = unmatched.filter((m) => {
      if (entry.movies.some((em) => em.id === m.id)) return false;
      const norm = normalizeFranchiseText(stripLeadingYearAndNoise(m.title))
        .replace(/^(?:der|die|das|the)\s+/i, '')
        .trim();
      return norm === key;
    });
    const combined = [...entry.movies, ...exactBaseMatches].filter((m) => !usedDynamicIds.has(m.id));
    if (combined.length >= 2) {
      combined.forEach((m) => usedDynamicIds.add(m.id));
      const id = `franchise-dyn-${slugifyId(key) || 'reihe'}`;
      buckets.set(id, {
        id,
        name: entry.displayName,
        movies: combined,
        isKnownFranchise: false,
      });
    }
  }

  const franchises: MovieFranchise[] = [];
  for (const bucket of buckets.values()) {
    if (bucket.movies.length < 2) continue;
    const sorted = [...bucket.movies].sort(compareFranchiseMovies);
    const coverCandidate =
      sorted.find((m) => Boolean(m.customCoverUrl || m.coverUrl)) ?? sorted[0];
    const watchedCount = sorted.filter(isMovieItemWatched).length;
    const totalDurationMinutes = sorted.reduce(
      (sum, m) => sum + Math.max(0, m.totalDurationMinutes || 0),
      0
    );
    franchises.push({
      id: bucket.id,
      name: bucket.name,
      movies: sorted,
      coverUrl: coverCandidate.customCoverUrl || coverCandidate.coverUrl || '',
      yearsLabel: buildYearsLabel(sorted),
      watchedCount,
      totalCount: sorted.length,
      totalDurationMinutes,
      isKnownFranchise: bucket.isKnownFranchise,
    });
  }

  return franchises.sort((a, b) => {
    if (b.totalCount !== a.totalCount) return b.totalCount - a.totalCount;
    return a.name.localeCompare(b.name, 'de', { sensitivity: 'base' });
  });
}
