import React, { useEffect, useState } from 'react';
import {
  Check,
  CheckCircle2,
  Eye,
  EyeOff,
  Film,
  Info,
  Layers,
  ListPlus,
  Play,
  X,
} from 'lucide-react';
import type { NasMediaItem } from '../types/marcente';
import { MISSING_MEDIA_COVER_URL, resolveEffectiveMediaCoverUrl } from '../data/coverAssets';
import { handleRetainedCoverLoad } from '../lib/coverImageCache';
import { type MovieFranchise, isMovieItemWatched } from '../lib/movieFranchises';

function formatTotalRuntime(totalMinutes: number): string {
  const safe = Math.max(0, Math.round(totalMinutes));
  if (safe === 0) return '';
  const hours = Math.floor(safe / 60);
  const mins = safe % 60;
  if (hours === 0) return `${mins} Min.`;
  if (mins === 0) return `${hours} Std.`;
  return `${hours} Std. ${mins} Min.`;
}

interface MovieFranchiseStripProps {
  franchises: MovieFranchise[];
  isTv?: boolean;
  isCompactTv?: boolean;
  isDesign4?: boolean;
  isDesign5?: boolean;
  onSelectFranchise: (franchiseId: string) => void;
  title?: string;
  compact?: boolean;
}

export const MovieFranchiseStrip: React.FC<MovieFranchiseStripProps> = ({
  franchises,
  isTv = false,
  isCompactTv = false,
  isDesign4 = false,
  isDesign5 = false,
  onSelectFranchise,
  title = 'Filmreihen',
  compact = false,
}) => {
  if (franchises.length === 0) return null;

  return (
    <div
      className={compact ? 'space-y-2' : 'space-y-3'}
      data-testid="movie-franchises-strip"
    >
      <div className="flex items-center justify-between gap-2">
        <div className="flex items-center gap-2 min-w-0">
          <span
            className={`inline-flex items-center justify-center rounded-lg shrink-0 ${
              compact ? 'w-6 h-6' : 'w-7 h-7'
            } ${
              isDesign5 || isDesign4
                ? 'bg-[var(--mc-d4-accent,#A855F7)]/15 text-[var(--mc-d4-accent,#C084FC)] border border-[var(--mc-d4-accent,#A855F7)]/40'
                : 'bg-amber-400/15 text-amber-300 border border-amber-400/35'
            }`}
          >
            <Layers className={compact ? 'w-3.5 h-3.5' : 'w-4 h-4'} />
          </span>
          <h4
            className={`font-semibold text-white truncate ${
              compact
                ? 'text-xs sm:text-sm text-slate-200'
                : isTv
                  ? 'text-base sm:text-lg'
                  : 'text-sm sm:text-base'
            }`}
          >
            {title}
          </h4>
          <span className="text-xs font-mono text-slate-400 tabular-nums shrink-0">
            ({franchises.length})
          </span>
        </div>
        {!compact && (
          <span className="text-[11px] text-slate-400 hidden sm:inline">
            Alle Einzelfilme bleiben zusätzlich separat sichtbar
          </span>
        )}
      </div>

      <div
        className={`flex gap-3 overflow-x-auto pb-2 snap-x snap-mandatory ${
          compact ? 'pt-0.5' : 'pt-1'
        }`}
      >
        {franchises.map((franchise) => {
          const progressPct =
            franchise.totalCount > 0
              ? Math.round((franchise.watchedCount / franchise.totalCount) * 100)
              : 0;
          const previewCovers = franchise.movies
            .slice(0, 3)
            .map((m) => resolveEffectiveMediaCoverUrl(m))
            .filter((u) => Boolean(u) && u !== MISSING_MEDIA_COVER_URL);
          const leadCover = previewCovers[0] ?? '';

          return (
            <button
              key={franchise.id}
              type="button"
              data-dp-card-primary="true"
              onClick={() => onSelectFranchise(franchise.id)}
              className={`group relative snap-start shrink-0 text-left overflow-hidden rounded-xl border transition-all focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-amber-400 ${
                compact
                  ? isTv
                    ? 'w-[240px] sm:w-[270px]'
                    : 'w-[210px] sm:w-[240px]'
                  : isCompactTv
                    ? 'w-[230px]'
                    : isTv
                      ? 'w-[280px]'
                      : 'w-[230px] sm:w-[260px]'
              } ${
                isDesign5
                  ? 'bg-[var(--mc-d5-surface,#1A1630)] border-[var(--mc-d5-border,#322B56)] hover:border-[var(--mc-d5-accent,#A855F7)] rounded-[18px]'
                  : isDesign4
                    ? 'bg-[#1A1630] border-[#322B56] hover:border-[var(--mc-d4-accent,#A855F7)] rounded-2xl'
                    : 'bg-[#121722] border-slate-800/90 hover:border-amber-400/65 hover:bg-[#171E2E]'
              }`}
            >
              <div className={`relative w-full ${compact ? 'h-24' : 'h-28 sm:h-32'} overflow-hidden bg-slate-900`}>
                {previewCovers.length >= 2 ? (
                  <div className="grid grid-cols-3 w-full h-full gap-px bg-slate-950/60">
                    {[0, 1, 2].map((slotIdx) => {
                      const src = previewCovers[slotIdx] ?? leadCover;
                      return (
                        <div key={`${franchise.id}-cov-${slotIdx}`} className="relative h-full w-full overflow-hidden bg-slate-800">
                          {src ? (
                            <img
                              src={src}
                              alt=""
                              aria-hidden="true"
                              loading="lazy"
                              decoding="async"
                              referrerPolicy="no-referrer"
                              onLoad={handleRetainedCoverLoad}
                              onError={(e) => {
                                e.currentTarget.style.display = 'none';
                              }}
                              className="w-full h-full object-cover transition-transform duration-300 group-hover:scale-105"
                            />
                          ) : null}
                        </div>
                      );
                    })}
                  </div>
                ) : leadCover ? (
                  <img
                    src={leadCover}
                    alt={franchise.name}
                    loading="lazy"
                    decoding="async"
                    referrerPolicy="no-referrer"
                    onLoad={handleRetainedCoverLoad}
                    onError={(e) => {
                      e.currentTarget.style.display = 'none';
                    }}
                    className="w-full h-full object-cover transition-transform duration-300 group-hover:scale-105"
                  />
                ) : (
                  <div className="w-full h-full flex items-center justify-center text-slate-600">
                    <Film className="w-8 h-8" />
                  </div>
                )}

                <div className="absolute inset-0 bg-gradient-to-t from-black/90 via-black/35 to-black/15" />

                <span
                  className={`absolute top-2 left-2 inline-flex items-center gap-1 px-2 py-0.5 rounded-md text-[10px] font-bold uppercase tracking-wide shadow ${
                    isDesign5 || isDesign4
                      ? 'bg-purple-500/90 text-white'
                      : 'bg-amber-400 text-slate-950'
                  }`}
                >
                  <Layers className="w-3 h-3" />
                  <span>Reihe</span>
                </span>

                <span className="absolute top-2 right-2 px-2 py-0.5 rounded-md bg-black/75 border border-white/15 text-[11px] font-semibold text-white tabular-nums">
                  {franchise.totalCount} Filme
                </span>

                <div className="absolute inset-x-0 bottom-0 p-2.5 space-y-1">
                  <p className="text-xs sm:text-sm font-bold text-white leading-tight truncate">
                    {franchise.name}
                  </p>
                  <div className="flex items-center justify-between gap-2 text-[11px] text-slate-300 tabular-nums">
                    <span>{franchise.yearsLabel || 'Filmreihe'}</span>
                    <span>
                      {franchise.watchedCount}/{franchise.totalCount} gesehen
                    </span>
                  </div>
                </div>
              </div>

              <div className="h-1 w-full bg-slate-800/90 overflow-hidden">
                <div
                  className={`h-full transition-all ${
                    isDesign5 || isDesign4 ? 'bg-purple-400' : 'bg-amber-400'
                  }`}
                  style={{ width: `${progressPct}%` }}
                />
              </div>
            </button>
          );
        })}
      </div>
    </div>
  );
};

interface MovieFranchiseDetailModalProps {
  franchise: MovieFranchise;
  isTv?: boolean;
  onClose: () => void;
  onPlayMovie: (movie: NasMediaItem) => void;
  onAddToQueue: (movie: NasMediaItem) => void;
  onOpenMovieDetail: (mediaId: string) => void;
  onMarkMoviesWatched: (movies: NasMediaItem[], watched: boolean) => Promise<void> | void;
}

export const MovieFranchiseDetailModal: React.FC<MovieFranchiseDetailModalProps> = ({
  franchise,
  isTv = false,
  onClose,
  onPlayMovie,
  onAddToQueue,
  onOpenMovieDetail,
  onMarkMoviesWatched,
}) => {
  const [feedback, setFeedback] = useState<string | null>(null);
  const [busyAction, setBusyAction] = useState<'watched' | 'unwatched' | null>(null);

  useEffect(() => {
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        const win = window as Window & {
          __entencenterUnifiedBackCaptureActive?: boolean;
        };
        if (win.__entencenterUnifiedBackCaptureActive) return;
        event.preventDefault();
        onClose();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => {
      document.body.style.overflow = previousOverflow;
      window.removeEventListener('keydown', onKeyDown);
    };
  }, [onClose]);

  const nextUnwatchedMovie =
    franchise.movies.find((m) => !isMovieItemWatched(m)) ?? franchise.movies[0];
  const allWatched = franchise.watchedCount === franchise.totalCount && franchise.totalCount > 0;
  const runtimeLabel = formatTotalRuntime(franchise.totalDurationMinutes);
  const progressPct =
    franchise.totalCount > 0
      ? Math.round((franchise.watchedCount / franchise.totalCount) * 100)
      : 0;

  const handleQueueAll = () => {
    franchise.movies.forEach((movie) => onAddToQueue(movie));
    setFeedback(`${franchise.movies.length} Filme wurden in die Warteschlange eingereiht.`);
  };

  const handleBatchWatched = async (watched: boolean) => {
    if (busyAction) return;
    setBusyAction(watched ? 'watched' : 'unwatched');
    setFeedback(null);
    try {
      await onMarkMoviesWatched(franchise.movies, watched);
      setFeedback(
        watched
          ? `Alle ${franchise.movies.length} Filme der Reihe als gesehen markiert.`
          : `Alle ${franchise.movies.length} Filme der Reihe als ungesehen markiert.`
      );
    } finally {
      setBusyAction(null);
    }
  };

  return (
    <div
      className="fixed inset-0 z-[120] bg-black/80 backdrop-blur-sm flex items-center justify-center p-3 sm:p-6"
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-labelledby="franchise-modal-title"
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-3xl max-h-[88dvh] rounded-2xl bg-[#0F141E] border border-slate-700/80 shadow-2xl overflow-hidden flex flex-col"
      >
        {/* Header */}
        <div className="shrink-0 px-4 sm:px-6 py-4 border-b border-slate-800/90 bg-[#121722] flex items-start justify-between gap-3">
          <div className="min-w-0 space-y-1">
            <div className="flex flex-wrap items-center gap-2">
              <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-md bg-amber-400 text-slate-950 text-[10px] font-bold uppercase tracking-wide">
                <Layers className="w-3 h-3" />
                Filmreihe
              </span>
              <span className="text-xs font-mono text-slate-400 tabular-nums">
                {franchise.totalCount} Filme
                {franchise.yearsLabel ? ` · ${franchise.yearsLabel}` : ''}
                {runtimeLabel ? ` · ${runtimeLabel}` : ''}
              </span>
            </div>
            <h2
              id="franchise-modal-title"
              className="font-display text-lg sm:text-2xl font-bold text-white truncate"
            >
              {franchise.name}
            </h2>
            <div className="flex items-center gap-3 pt-0.5">
              <div className="flex-1 max-w-[200px] h-1.5 rounded-full bg-slate-800 overflow-hidden">
                <div
                  className="h-full bg-amber-400 transition-all"
                  style={{ width: `${progressPct}%` }}
                />
              </div>
              <span className="text-xs text-slate-300 tabular-nums">
                {franchise.watchedCount} / {franchise.totalCount} gesehen
              </span>
            </div>
          </div>

          <button
            type="button"
            onClick={onClose}
            aria-label="Filmreihe schließen"
            className="min-w-[44px] min-h-[44px] rounded-xl bg-[#0B0E14] hover:bg-slate-800 border border-slate-700 text-slate-300 hover:text-white flex items-center justify-center shrink-0 transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Actions */}
        <div className="shrink-0 px-4 sm:px-6 py-3 border-b border-slate-800/70 bg-[#0D121B] flex flex-wrap items-center gap-2">
          {nextUnwatchedMovie && (
            <button
              type="button"
              onClick={() => {
                onClose();
                onPlayMovie(nextUnwatchedMovie);
              }}
              className="min-h-[44px] px-4 py-2 rounded-xl bg-amber-400 hover:bg-amber-300 text-slate-950 text-xs sm:text-sm font-semibold flex items-center gap-1.5 transition-colors whitespace-nowrap"
            >
              <Play className="w-4 h-4 fill-current shrink-0" />
              <span>
                {allWatched
                  ? 'Ersten Teil starten'
                  : `Weiter: ${nextUnwatchedMovie.title}`}
              </span>
            </button>
          )}

          <button
            type="button"
            onClick={handleQueueAll}
            className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[#161C2B] hover:bg-slate-800 border border-slate-700 text-slate-100 text-xs sm:text-sm font-medium flex items-center gap-1.5 transition-colors whitespace-nowrap"
          >
            <ListPlus className="w-4 h-4 text-amber-400 shrink-0" />
            <span>Alle in Warteschlange</span>
          </button>

          {!allWatched ? (
            <button
              type="button"
              onClick={() => void handleBatchWatched(true)}
              disabled={busyAction !== null}
              className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[#161C2B] hover:bg-emerald-950/50 border border-slate-700 hover:border-emerald-500/50 text-slate-200 hover:text-emerald-200 text-xs font-medium flex items-center gap-1.5 transition-colors whitespace-nowrap disabled:opacity-60"
            >
              <Eye className="w-4 h-4 shrink-0" />
              <span>Alle gesehen</span>
            </button>
          ) : (
            <button
              type="button"
              onClick={() => void handleBatchWatched(false)}
              disabled={busyAction !== null}
              className="min-h-[44px] px-3.5 py-2 rounded-xl bg-[#161C2B] hover:bg-slate-800 border border-slate-700 text-slate-300 text-xs font-medium flex items-center gap-1.5 transition-colors whitespace-nowrap disabled:opacity-60"
            >
              <EyeOff className="w-4 h-4 shrink-0" />
              <span>Alle ungesehen</span>
            </button>
          )}
        </div>

        {feedback && (
          <div
            role="status"
            className="shrink-0 mx-4 sm:mx-6 mt-3 px-3.5 py-2 rounded-xl bg-emerald-950/40 border border-emerald-500/40 text-xs text-emerald-100 flex items-center justify-between gap-2"
          >
            <span className="flex items-center gap-1.5">
              <Check className="w-3.5 h-3.5 text-emerald-400 shrink-0" />
              {feedback}
            </span>
            <button
              type="button"
              onClick={() => setFeedback(null)}
              aria-label="Meldung schließen"
              className="p-1 text-emerald-200/80 hover:text-white"
            >
              <X className="w-3.5 h-3.5" />
            </button>
          </div>
        )}

        {/* Chronologische Filmliste */}
        <div className="flex-1 overflow-y-auto p-4 sm:px-6 space-y-2.5">
          {franchise.movies.map((movie, idx) => {
            const watched = isMovieItemWatched(movie);
            const cover = resolveEffectiveMediaCoverUrl(movie);
            const hasCover = Boolean(cover) && cover !== MISSING_MEDIA_COVER_URL;

            return (
              <div
                key={movie.id}
                className={`p-2.5 sm:p-3 rounded-xl border flex items-center gap-3 transition-colors ${
                  watched
                    ? 'bg-[#11191D] border-emerald-500/30'
                    : 'bg-[#121722] border-slate-800/90 hover:border-slate-700'
                }`}
              >
                <span className="w-6 text-center text-xs font-mono font-bold text-slate-400 tabular-nums shrink-0">
                  {idx + 1}
                </span>

                <div className="w-12 h-18 sm:w-14 sm:h-20 rounded-lg overflow-hidden bg-slate-900 border border-slate-800 shrink-0">
                  {hasCover ? (
                    <img
                      src={cover}
                      alt={movie.title}
                      loading="lazy"
                      decoding="async"
                      referrerPolicy="no-referrer"
                      onLoad={handleRetainedCoverLoad}
                      className="w-full h-full object-cover"
                    />
                  ) : (
                    <div className="w-full h-full flex items-center justify-center text-slate-600">
                      <Film className="w-5 h-5" />
                    </div>
                  )}
                </div>

                <div className="min-w-0 flex-1 space-y-1">
                  <div className="flex items-center gap-2 min-w-0">
                    <p className={`${isTv ? 'text-base' : 'text-sm'} font-semibold text-white truncate`}>
                      {movie.title}
                    </p>
                    {watched && (
                      <span className="inline-flex items-center gap-1 px-1.5 py-0.5 rounded bg-emerald-500/15 border border-emerald-500/40 text-[10px] font-semibold text-emerald-300 shrink-0">
                        <CheckCircle2 className="w-3 h-3" />
                        Gesehen
                      </span>
                    )}
                  </div>
                  <p className="text-xs text-slate-400 tabular-nums truncate">
                    {[
                      movie.year > 0 ? String(movie.year) : '',
                      movie.totalDurationMinutes > 0 ? `${movie.totalDurationMinutes} Min.` : '',
                      movie.genre || '',
                    ]
                      .filter(Boolean)
                      .join(' · ')}
                  </p>
                </div>

                <div className="flex items-center gap-1.5 shrink-0">
                  <button
                    type="button"
                    onClick={() => {
                      onClose();
                      onPlayMovie(movie);
                    }}
                    aria-label={`${movie.title} abspielen`}
                    className="min-w-[44px] min-h-[44px] px-2.5 sm:px-3 rounded-xl bg-amber-400 hover:bg-amber-300 text-slate-950 text-xs font-semibold flex items-center justify-center gap-1.5 transition-colors"
                  >
                    <Play className="w-4 h-4 fill-current shrink-0" />
                    <span className="hidden sm:inline">Play</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      onAddToQueue(movie);
                      setFeedback(`„${movie.title}“ zur Warteschlange hinzugefügt.`);
                    }}
                    aria-label={`${movie.title} in Warteschlange`}
                    title="In Warteschlange"
                    className="min-w-[44px] min-h-[44px] rounded-xl bg-[#0B0E14] hover:bg-slate-800 border border-slate-700 text-slate-200 flex items-center justify-center transition-colors"
                  >
                    <ListPlus className="w-4 h-4" />
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      onClose();
                      onOpenMovieDetail(movie.id);
                    }}
                    aria-label={`Details zu ${movie.title}`}
                    title="Details öffnen"
                    className="min-w-[44px] min-h-[44px] rounded-xl bg-[#0B0E14] hover:bg-slate-800 border border-slate-700 text-slate-200 flex items-center justify-center transition-colors"
                  >
                    <Info className="w-4 h-4" />
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
};
