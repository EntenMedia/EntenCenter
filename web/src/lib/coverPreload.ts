import { useEffect, useState } from 'react';

// Lädt Cover im Hintergrund in den Browser-Cache, höchstens MAX_PARALLEL gleichzeitig.
const MAX_PARALLEL = 6;
const requested = new Set<string>();
let queue: string[] = [];
let active = 0;

function pump(): void {
  while (active < MAX_PARALLEL && queue.length > 0) {
    const url = queue.shift() as string;
    active++;
    const img = new Image();
    img.referrerPolicy = 'no-referrer';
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

/** Die zuletzt angesteuerte Rubrik kommt an den Anfang der Warteschlange. */
function preloadCovers(urls: string[]): void {
  const fresh = urls.filter((url) => url && !requested.has(url));
  fresh.forEach((url) => requested.add(url));
  queue = [...fresh, ...queue];
  pump();
}

/**
 * Lädt alle Cover einer Rubrik, sobald man beim Scrollen zu ihr kommt oder
 * darin wischt. Vor der ersten Bewegung wird nichts vorab geladen.
 * Gibt den Ref für das Rubrik-Element zurück.
 */
export function useRubricCoverPreload(
  getUrls: () => string[],
  enabled: boolean
): (element: HTMLElement | null) => void {
  const [element, setElement] = useState<HTMLElement | null>(null);

  useEffect(() => {
    if (!enabled || !element || typeof IntersectionObserver === 'undefined') return;
    let visible = false;
    let moved = window.scrollY > 0;
    let finished = false;
    const start = () => {
      if (finished || !visible || !moved) return;
      finished = true;
      preloadCovers(getUrls());
    };
    const onScroll = () => {
      moved = true;
      start();
    };
    const onRowScroll = () => {
      visible = true;
      onScroll();
    };
    const observer = new IntersectionObserver(
      (entries) => {
        visible = entries[entries.length - 1].isIntersecting;
        start();
      },
      { rootMargin: '200px 0px' }
    );
    observer.observe(element);
    // capture: scroll-Ereignisse steigen nicht auf
    document.addEventListener('scroll', onScroll, { capture: true, passive: true });
    element.addEventListener('scroll', onRowScroll, { capture: true, passive: true });
    return () => {
      observer.disconnect();
      document.removeEventListener('scroll', onScroll, { capture: true });
      element.removeEventListener('scroll', onRowScroll, { capture: true });
    };
  }, [element, enabled, getUrls]);

  return setElement;
}
