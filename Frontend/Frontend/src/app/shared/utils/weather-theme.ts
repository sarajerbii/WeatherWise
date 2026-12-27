export type WeatherConditionKind =
  | 'sun'
  | 'heat'
  | 'partly-cloudy'
  | 'clouds'
  | 'rain'
  | 'storm'
  | 'snow'
  | 'fog'
  | 'night';

export type WeatherThemeId =
  | 'clear-day'
  | 'partly-cloudy'
  | 'cloudy'
  | 'rain'
  | 'thunderstorm'
  | 'snow'
  | 'fog'
  | 'night';

export interface WeatherThemeCssVars {
  skyTop: string;
  skyMid: string;
  skyBottom: string;
  glowA: string;
  glowB: string;
  accent: string;
  glassBg: string;
  glassBorder: string;
}

export interface WeatherVisualTheme {
  id: WeatherThemeId;
  kind: WeatherConditionKind;
  label: string;
  isNight: boolean;
  heroGradient: string;
  accentText: string;
  subtleBg: string;
  cssVars: WeatherThemeCssVars;
}

/**
 * Détermine l'heure locale réelle d'une ville à partir de son fuseau horaire IANA
 * (sans aucune donnée aléatoire ou fictive).
 */
export function resolveCityLocalHour(timezone?: string, referenceIso?: string): number | null {
  try {
    const date = referenceIso ? new Date(referenceIso) : new Date();
    if (Number.isNaN(date.getTime())) return null;
    if (timezone) {
      const formatted = new Intl.DateTimeFormat('en-US', {
        timeZone: timezone,
        hour: 'numeric',
        hour12: false,
      }).format(date);
      const parsed = Number.parseInt(formatted, 10);
      if (!Number.isNaN(parsed)) {
        return parsed % 24;
      }
    }
    return date.getHours();
  } catch {
    return null;
  }
}

export function formatCityLocalTime(timezone?: string, referenceIso?: string, locale = 'fr-FR'): string {
  try {
    const date = referenceIso ? new Date(referenceIso) : new Date();
    if (Number.isNaN(date.getTime())) return '—';
    return new Intl.DateTimeFormat(locale, {
      timeZone: timezone || undefined,
      weekday: 'long',
      day: '2-digit',
      month: 'long',
      hour: '2-digit',
      minute: '2-digit',
    }).format(date);
  } catch {
    return new Date().toLocaleString(locale, {
      weekday: 'long',
      day: '2-digit',
      month: 'long',
      hour: '2-digit',
      minute: '2-digit',
    });
  }
}

export function resolveWeatherTheme(
  description?: string,
  temperatureCelsius?: number,
  options?: { timezone?: string; observedAt?: string; forceDayOnly?: boolean }
): WeatherVisualTheme {
  const desc = (description ?? '').toLowerCase();
  const localHour = options?.forceDayOnly
    ? 12
    : resolveCityLocalHour(options?.timezone, options?.observedAt);
  const isNight = localHour !== null && (localHour < 6 || localHour >= 20);

  if (desc.includes('orage') || desc.includes('thunder') || desc.includes('éclair') || desc.includes('storm')) {
    return {
      id: 'thunderstorm',
      kind: 'storm',
      label: 'Orageux',
      isNight,
      heroGradient: 'from-slate-900/90 via-indigo-950/85 to-violet-950/90',
      accentText: 'text-amber-300',
      subtleBg: 'from-indigo-950/60 via-slate-900/60 to-violet-950/60',
      cssVars: {
        skyTop: '#0b1026',
        skyMid: '#1e1b4b',
        skyBottom: '#070b18',
        glowA: 'rgba(139, 92, 246, 0.28)',
        glowB: 'rgba(251, 191, 36, 0.20)',
        accent: '#fbbf24',
        glassBg: 'rgba(9, 13, 30, 0.56)',
        glassBorder: 'rgba(196, 181, 253, 0.20)',
      },
    };
  }

  if (
    desc.includes('neige') ||
    desc.includes('snow') ||
    desc.includes('grêle') ||
    desc.includes('givre') ||
    (temperatureCelsius !== undefined && temperatureCelsius <= 1)
  ) {
    return {
      id: 'snow',
      kind: 'snow',
      label: 'Neige & Froid',
      isNight,
      heroGradient: 'from-sky-700/80 via-cyan-800/75 to-indigo-950/85',
      accentText: 'text-cyan-200',
      subtleBg: 'from-sky-900/50 via-cyan-950/50 to-slate-900/60',
      cssVars: {
        skyTop: '#0c4a6e',
        skyMid: '#0369a1',
        skyBottom: '#0f172a',
        glowA: 'rgba(186, 230, 253, 0.34)',
        glowB: 'rgba(103, 232, 249, 0.22)',
        accent: '#bae6fd',
        glassBg: 'rgba(12, 34, 58, 0.44)',
        glassBorder: 'rgba(186, 230, 253, 0.26)',
      },
    };
  }

  if (
    desc.includes('pluie') ||
    desc.includes('averse') ||
    desc.includes('rain') ||
    desc.includes('bruine') ||
    desc.includes('drizzle')
  ) {
    return {
      id: 'rain',
      kind: 'rain',
      label: 'Pluvieux',
      isNight,
      heroGradient: 'from-cyan-800/85 via-blue-900/80 to-slate-950/90',
      accentText: 'text-cyan-200',
      subtleBg: 'from-cyan-950/55 via-blue-950/55 to-slate-900/60',
      cssVars: {
        skyTop: '#083344',
        skyMid: '#0e4c73',
        skyBottom: '#071529',
        glowA: 'rgba(34, 211, 238, 0.28)',
        glowB: 'rgba(59, 130, 246, 0.25)',
        accent: '#22d3ee',
        glassBg: 'rgba(8, 28, 48, 0.50)',
        glassBorder: 'rgba(103, 232, 249, 0.22)',
      },
    };
  }

  if (desc.includes('brouillard') || desc.includes('brume') || desc.includes('fog') || desc.includes('mist')) {
    return {
      id: 'fog',
      kind: 'fog',
      label: 'Brumeux',
      isNight,
      heroGradient: 'from-slate-600/85 via-slate-700/80 to-slate-900/90',
      accentText: 'text-sky-200',
      subtleBg: 'from-slate-800/55 via-slate-700/45 to-slate-900/60',
      cssVars: {
        skyTop: '#334155',
        skyMid: '#475569',
        skyBottom: '#0f172a',
        glowA: 'rgba(203, 213, 225, 0.28)',
        glowB: 'rgba(125, 211, 252, 0.20)',
        accent: '#cbd5e1',
        glassBg: 'rgba(24, 34, 52, 0.48)',
        glassBorder: 'rgba(226, 232, 240, 0.22)',
      },
    };
  }

  if (isNight || desc.includes('nuit') || desc.includes('night')) {
    return {
      id: 'night',
      kind: 'night',
      label: 'Nuit étoilée',
      isNight: true,
      heroGradient: 'from-slate-950/90 via-indigo-950/85 to-blue-950/90',
      accentText: 'text-amber-200',
      subtleBg: 'from-slate-950/60 via-indigo-950/55 to-blue-950/60',
      cssVars: {
        skyTop: '#020617',
        skyMid: '#0f172a',
        skyBottom: '#1e1b4b',
        glowA: 'rgba(99, 102, 241, 0.26)',
        glowB: 'rgba(253, 230, 138, 0.16)',
        accent: '#93c5fd',
        glassBg: 'rgba(7, 12, 28, 0.56)',
        glassBorder: 'rgba(148, 163, 184, 0.20)',
      },
    };
  }

  if (desc.includes('partiellement') || desc.includes('éclaircie') || desc.includes('variable') || desc.includes('partly')) {
    return {
      id: 'partly-cloudy',
      kind: 'partly-cloudy',
      label: 'Partiellement nuageux',
      isNight: false,
      heroGradient: 'from-sky-600/80 via-blue-700/80 to-indigo-900/85',
      accentText: 'text-amber-200',
      subtleBg: 'from-sky-900/45 via-blue-900/45 to-indigo-950/55',
      cssVars: {
        skyTop: '#0369a1',
        skyMid: '#1d4ed8',
        skyBottom: '#0f172a',
        glowA: 'rgba(56, 189, 248, 0.34)',
        glowB: 'rgba(251, 191, 36, 0.24)',
        accent: '#38bdf8',
        glassBg: 'rgba(12, 25, 56, 0.42)',
        glassBorder: 'rgba(186, 230, 253, 0.22)',
      },
    };
  }

  if (desc.includes('nuag') || desc.includes('couvert') || desc.includes('cloud') || desc.includes('overcast')) {
    return {
      id: 'cloudy',
      kind: 'clouds',
      label: 'Nuageux',
      isNight: false,
      heroGradient: 'from-blue-700/85 via-indigo-800/80 to-slate-900/90',
      accentText: 'text-sky-200',
      subtleBg: 'from-slate-800/50 via-indigo-950/50 to-slate-900/60',
      cssVars: {
        skyTop: '#1e3a8a',
        skyMid: '#334155',
        skyBottom: '#0f172a',
        glowA: 'rgba(148, 163, 184, 0.26)',
        glowB: 'rgba(56, 189, 248, 0.22)',
        accent: '#7dd3fc',
        glassBg: 'rgba(15, 23, 46, 0.48)',
        glassBorder: 'rgba(186, 230, 253, 0.18)',
      },
    };
  }

  if (temperatureCelsius !== undefined && temperatureCelsius >= 30) {
    return {
      id: 'clear-day',
      kind: 'heat',
      label: 'Ensoleillé & Chaud',
      isNight: false,
      heroGradient: 'from-amber-600/80 via-orange-600/75 to-blue-900/85',
      accentText: 'text-yellow-200',
      subtleBg: 'from-amber-900/40 via-orange-950/40 to-blue-950/55',
      cssVars: {
        skyTop: '#0369a1',
        skyMid: '#2563eb',
        skyBottom: '#172554',
        glowA: 'rgba(251, 146, 60, 0.36)',
        glowB: 'rgba(250, 204, 21, 0.26)',
        accent: '#fbbf24',
        glassBg: 'rgba(15, 23, 52, 0.42)',
        glassBorder: 'rgba(253, 224, 71, 0.22)',
      },
    };
  }

  return {
    id: 'clear-day',
    kind: 'sun',
    label: 'Ensoleillé',
    isNight: false,
    heroGradient: 'from-sky-500/80 via-blue-700/80 to-indigo-900/85',
    accentText: 'text-amber-300',
    subtleBg: 'from-sky-900/45 via-blue-900/45 to-indigo-950/55',
    cssVars: {
      skyTop: '#0284c7',
      skyMid: '#1d4ed8',
      skyBottom: '#0f172a',
      glowA: 'rgba(56, 189, 248, 0.38)',
      glowB: 'rgba(251, 191, 36, 0.26)',
      accent: '#38bdf8',
      glassBg: 'rgba(10, 24, 54, 0.40)',
      glassBorder: 'rgba(186, 230, 253, 0.22)',
    },
  };
}
