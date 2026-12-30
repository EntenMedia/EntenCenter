import { useEffect, useState } from 'react';

// Lädt Cover im Hintergrund mit niedriger Priorität in den Browser-Cache.
// MAX_PARALLEL = 4 lässt auf HTTP/1.1-Hosts Kapazität für direkt sichtbare <img>-Elemente frei.
const MAX_PARALLEL = 4;
const MAX_REQUESTED_CACHE = 400;
const MAX_QUEUE_LENGTH = 160;

const requested = new Set<string>();
const queued = new Set<string>();
const queue: string[] = [];
let active = 0;

function markRequested(url: string): void {
  if (requested.has(url)) {
    requested.delete(url);
  }
  requested.add(url);
  if (requested.size > MAX_REQUESTED_CACHE) {
    const oldest = requested.values().next().value;
    if (oldest !== undefined) requested.delete(oldest);
  }
}

function pump(): void {
  while (active < MAX_PARALLEL && queue.length > 0) {
    const url = queue.shift() as string;
    queued.delete(url);
    active++;
    const img = new Image();
    img.referrerPolicy = 'no-referrer';
    img.decoding = 'async';
    try {
      (img as HTMLImageElement & { fetchPriority?: 'high' | 'low' | 'auto' }).fetchPriority = 'low';
    } catch {
      // ältere WebViews ignorieren fetchPriority
    }
    const done = (ok: boolean) => {
      active--;
      if (!ok) requested.delete(url);
      pump();
    };
    img.onload = () => done(true);
    img.onerror = () => done(false);
    img.src = url;
  }
}

/** Die zuletzt angesteuerte Rubrik kommt an den Anfang der Warteschlange (dedupliziert & begrenzt). */
function preloadCovers(urls: string[]): void {
  for (let i = urls.length - 1; i >= 0; i--) {
    const url = urls[i];
    if (!url || requested.has(url) || queued.has(url)) continue;
    markRequested(url);
    queued.add(url);
    queue.unshift(url);
  }
  if (queue.length > MAX_QUEUE_LENGTH) {
    const dropped = queue.splice(MAX_QUEUE_LENGTH);
    for (let i = 0; i < dropped.length; i++) {
      queued.delete(dropped[i]);
    }
  }
  pump();
}

/**
 * Lädt Cover einer Rubrik im Hintergrund, sobald sie im oder nahe am Viewport liegt
 * oder horizontal darin gewischt wird.
 */
export function useRubricCoverPreload(
  getUrls: () => string[],
  enabled: boolean
): (element: HTMLElement | null) => void {
  const [element, setElement] = useState<HTMLElement | null>(null);

  useEffect(() => {
    if (!enabled || !element || typeof IntersectionObserver === 'undefined') return;
    let finished = false;
    const start = () => {
      if (finished) return;
      finished = true;
      preloadCovers(getUrls());
    };
    const observer = new IntersectionObserver(
      (entries) => {
        if (entries.some((entry) => entry.isIntersecting)) {
          start();
          observer.disconnect();
        }
      },
      { rootMargin: '320px 0px' }
    );
    observer.observe(element);
    element.addEventListener('scroll', start, { capture: true, passive: true, once: true });
    return () => {
      observer.disconnect();
      element.removeEventListener('scroll', start, { capture: true });
    };
  }, [element, enabled, getUrls]);

  return setElement;
}
