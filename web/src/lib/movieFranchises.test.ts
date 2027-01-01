import test from 'node:test';
import assert from 'node:assert/strict';
import type { NasMediaItem } from '../types/marcente';
import {
  buildMovieFranchises,
  extractFranchisePartNumber,
  isMovieItemWatched,
} from './movieFranchises';

function makeMovie(
  id: string,
  title: string,
  year: number,
  extra: Partial<NasMediaItem> = {}
): NasMediaItem {
  return {
    id,
    tmdbId: 0,
    title,
    kind: 'movie',
    genre: 'Action',
    year,
    coverUrl: `https://example.com/${id}.jpg`,
    synopsis: '',
    codec: 'H.264',
    audioTracks: ['Deutsch'],
    subtitles: [],
    totalDurationMinutes: 120,
    watchedMinutes: 0,
    episodesWatchedCount: 0,
    lastWatchedAt: null,
    nasPath: `/movies/${id}.mkv`,
    ...extra,
  };
}

test('groups 4 standalone James Bond titles into one James Bond franchise sorted chronologically', () => {
  const items: NasMediaItem[] = [
    makeMovie('jb4', 'Keine Zeit zu sterben', 2021),
    makeMovie('jb2', 'Skyfall', 2012, { watchedMinutes: 120 }),
    makeMovie('jb1', 'Casino Royale', 2006, { watchedWithoutDate: true }),
    makeMovie('jb3', 'Spectre', 2015),
    makeMovie('solo', 'Inception', 2010),
  ];

  const franchises = buildMovieFranchises(items);
  assert.equal(franchises.length, 1);
  assert.equal(franchises[0].name, 'James Bond (007)');
  assert.equal(franchises[0].totalCount, 4);
  assert.equal(franchises[0].watchedCount, 2);
  assert.equal(franchises[0].yearsLabel, '2006–2021');
  assert.equal(franchises[0].totalDurationMinutes, 480);
  assert.deepEqual(
    franchises[0].movies.map((m) => m.title),
    ['Casino Royale', 'Skyfall', 'Spectre', 'Keine Zeit zu sterben']
  );
});

test('groups known franchises with German/English aliases and ignores singletons', () => {
  const items: NasMediaItem[] = [
    makeMovie('hp2', 'Harry Potter und die Kammer des Schreckens', 2002),
    makeMovie('hp1', 'Harry Potter und der Stein der Weisen', 2001),
    makeMovie('sw1', 'Star Wars: Eine neue Hoffnung', 1977),
    makeMovie('series1', 'Breaking Bad', 2008, { kind: 'series' }),
    makeMovie('series2', 'Breaking Bad 2', 2010, { kind: 'series' }),
  ];

  const franchises = buildMovieFranchises(items);
  assert.equal(franchises.length, 1);
  assert.equal(franchises[0].name, 'Harry Potter');
  assert.deepEqual(
    franchises[0].movies.map((m) => m.id),
    ['hp1', 'hp2']
  );
});

test('dynamically groups unknown movie sequels by prefix and base title', () => {
  const items: NasMediaItem[] = [
    makeMovie('s2', 'Musterheld 2', 2023),
    makeMovie('s1', 'Musterheld', 2020),
    makeMovie('d2', 'Klangwelt: Rückkehr', 2024),
    makeMovie('d1', 'Klangwelt: Aufbruch', 2021),
    makeMovie('single', 'Der letzte Test', 2022),
  ];

  const franchises = buildMovieFranchises(items);
  assert.equal(franchises.length, 2);
  const byName = new Map(franchises.map((f) => [f.name, f]));
  assert.deepEqual(
    byName.get('Musterheld')?.movies.map((m) => m.id),
    ['s1', 's2']
  );
  assert.deepEqual(
    byName.get('Klangwelt')?.movies.map((m) => m.id),
    ['d1', 'd2']
  );
});

test('extractFranchisePartNumber parses numeric, Roman, and Teil/Part markers', () => {
  assert.equal(extractFranchisePartNumber('Rocky IV'), 4);
  assert.equal(extractFranchisePartNumber('Shrek 2'), 2);
  assert.equal(extractFranchisePartNumber('Dune: Teil 2'), 2);
  assert.equal(extractFranchisePartNumber('Kill Bill Vol. 1'), 1);
  assert.equal(extractFranchisePartNumber('Inception'), null);
});

test('isMovieItemWatched respects watchedWithoutDate and 95% threshold', () => {
  assert.equal(isMovieItemWatched(makeMovie('a', 'Film A', 2020, { watchedWithoutDate: true })), true);
  assert.equal(isMovieItemWatched(makeMovie('b', 'Film B', 2020, { totalDurationMinutes: 100, watchedMinutes: 95 })), true);
  assert.equal(isMovieItemWatched(makeMovie('c', 'Film C', 2020, { totalDurationMinutes: 100, watchedMinutes: 50 })), false);
  assert.equal(isMovieItemWatched(makeMovie('d', 'Serie D', 2020, { kind: 'series', watchedWithoutDate: true })), false);
});
