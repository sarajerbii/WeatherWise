import { DecimalPipe } from '@angular/common';
import { Component, EventEmitter, Input, Output, computed, signal } from '@angular/core';
import { Compass, Globe2, MapPin, Navigation, Star } from 'lucide-angular';
import { LucideAngularModule } from 'lucide-angular';
import { City } from '../../models/city.model';
import { WeatherObservation } from '../../models/weather.model';
import { UnitTempPipe } from '../pipes/unit-temp.pipe';

export interface WeatherMapMarker {
  id: string | number;
  name: string;
  country?: string;
  latitude: number;
  longitude: number;
  isFavorite?: boolean;
  isActive?: boolean;
  observation?: WeatherObservation;
}

type MapRegion = 'world' | 'euro-med' | 'maghreb';

interface RegionViewport {
  id: MapRegion;
  label: string;
  minLon: number;
  maxLon: number;
  minLat: number;
  maxLat: number;
}

const REGIONS: Record<MapRegion, RegionViewport> = {
  world: { id: 'world', label: 'Monde', minLon: -180, maxLon: 180, minLat: -60, maxLat: 78 },
  'euro-med': { id: 'euro-med', label: 'Europe & Méd.', minLon: -14, maxLon: 34, minLat: 26, maxLat: 62 },
  maghreb: { id: 'maghreb', label: 'Tunisie & Maghreb', minLon: -10, maxLon: 18, minLat: 28, maxLat: 42 },
};

@Component({
  selector: 'ww-weather-map',
  standalone: true,
  imports: [DecimalPipe, LucideAngularModule, UnitTempPipe],
  template: `
    <div class="ww-glass-panel flex flex-col justify-between overflow-hidden rounded-3xl p-5 text-white">
      <div class="flex flex-wrap items-center justify-between gap-3">
        <div>
          <p class="flex items-center gap-1.5 text-[11px] font-semibold uppercase tracking-wider text-sky-300">
            <lucide-icon [img]="GlobeIcon" class="h-3.5 w-3.5"></lucide-icon>
            Carte météorologique interactive
          </p>
          <h2 class="mt-0.5 font-display text-base font-bold text-white">
            Stations & Coordonnées GPS
          </h2>
        </div>

        <div class="flex items-center gap-1 rounded-xl border border-white/15 bg-slate-950/45 p-1">
          @for (reg of regionList; track reg.id) {
            <button
              type="button"
              (click)="activeRegion.set(reg.id)"
              class="rounded-lg px-2.5 py-1 text-[11px] font-semibold transition-colors whitespace-nowrap"
              [class]="activeRegion() === reg.id ? 'bg-sky-500/80 text-white' : 'text-sky-100/75 hover:bg-white/10'"
            >
              {{ reg.label }}
            </button>
          }
        </div>
      </div>

      <!-- Interactive SVG Projection Canvas -->
      <div class="relative mt-4 overflow-hidden rounded-2xl border border-white/15 bg-gradient-to-b from-slate-950/75 via-blue-950/65 to-slate-950/85">
        <svg
          [attr.viewBox]="viewBox()"
          class="h-56 w-full cursor-crosshair select-none sm:h-64"
          preserveAspectRatio="xMidYMid meet"
          (click)="onMapClick($event)"
          role="img"
          aria-label="Carte météorologique interactive permettant de cliquer sur une ville ou des coordonnées"
        >
          <defs>
            <radialGradient id="wwMapGlow" cx="50%" cy="50%" r="60%">
              <stop offset="0%" stop-color="rgba(56, 189, 248, 0.22)" />
              <stop offset="100%" stop-color="rgba(15, 23, 42, 0)" />
            </radialGradient>
          </defs>

          <rect x="0" y="0" width="720" height="360" fill="url(#wwMapGlow)" />

          <!-- Latitude / Longitude Graticule -->
          <g stroke="rgba(148, 163, 184, 0.14)" stroke-width="0.7" stroke-dasharray="3 3">
            @for (lat of gridLatitudes; track lat) {
              <line x1="0" [attr.y1]="latToY(lat)" x2="720" [attr.y2]="latToY(lat)" />
            }
            @for (lon of gridLongitudes; track lon) {
              <line [attr.x1]="lonToX(lon)" y1="0" [attr.x2]="lonToX(lon)" y2="360" />
            }
          </g>

          <!-- Stylized Continental Landmasses (Equirectangular 720x360) -->
          <g fill="rgba(56, 189, 248, 0.16)" stroke="rgba(125, 211, 252, 0.42)" stroke-width="0.9" stroke-linejoin="round">
            <!-- North America -->
            <path d="M90,62 L145,48 L215,52 L245,78 L225,108 L205,126 L185,146 L160,154 L144,138 L120,124 L98,95 Z" />
            <!-- South America -->
            <path d="M198,176 L236,174 L268,202 L262,248 L234,296 L216,306 L208,264 L196,214 Z" />
            <!-- Europe -->
            <path d="M332,68 L368,54 L416,52 L438,68 L428,94 L394,104 L368,108 L346,104 L334,90 Z" />
            <!-- Africa -->
            <path d="M336,118 L382,114 L424,126 L448,158 L434,204 L406,256 L382,258 L366,214 L344,174 L326,152 Z" />
            <!-- Asia -->
            <path d="M432,54 L526,46 L618,62 L648,92 L614,132 L568,154 L522,162 L486,142 L456,148 L434,120 Z" />
            <!-- Australia / Oceania -->
            <path d="M568,214 L626,208 L646,238 L628,266 L584,262 L564,238 Z" />
          </g>

          <!-- Active Coordinate Crosshair -->
          @if (activeCoords()) {
            @let cx = lonToX(activeCoords()!.lon);
            @let cy = latToY(activeCoords()!.lat);
            <g class="pointer-events-none">
              <circle [attr.cx]="cx" [attr.cy]="cy" [attr.r]="pulseRadius()" fill="rgba(56, 189, 248, 0.22)" />
              <circle [attr.cx]="cx" [attr.cy]="cy" [attr.r]="dotRadius() * 1.45" fill="none" stroke="#38bdf8" stroke-width="1.2" />
            </g>
          }

          <!-- City Markers -->
          @for (marker of markers; track marker.id) {
            @let mx = lonToX(marker.longitude);
            @let my = latToY(marker.latitude);
            <g
              class="cursor-pointer transition-transform"
              (click)="onMarkerClick($event, marker)"
            >
              @if (marker.isActive) {
                <circle [attr.cx]="mx" [attr.cy]="my" [attr.r]="pulseRadius() * 0.85" fill="rgba(251, 191, 36, 0.25)" />
              }
              <circle
                [attr.cx]="mx"
                [attr.cy]="my"
                [attr.r]="dotRadius()"
                [attr.fill]="marker.isActive ? '#fbbf24' : marker.isFavorite ? '#38bdf8' : '#e2e8f0'"
                stroke="#0f172a"
                stroke-width="1.2"
              />
              <text
                [attr.x]="mx + labelOffset()"
                [attr.y]="my - labelOffset() * 0.35"
                [attr.font-size]="labelFontSize()"
                font-family="Plus Jakarta Sans, sans-serif"
                font-weight="700"
                fill="#f8fafc"
                stroke="rgba(2, 6, 23, 0.85)"
                stroke-width="2.5"
                paint-order="stroke"
              >
                {{ marker.name }}
                @if (marker.observation) {
                  · {{ marker.observation.temperature | unitTemp }}
                }
              </text>
            </g>
          }
        </svg>

        <!-- Bottom-left Map Legend & Active Coordinates -->
        <div class="flex flex-wrap items-center justify-between gap-2 border-t border-white/10 bg-slate-950/55 px-3.5 py-2 text-[11px] text-sky-100/85">
          <div class="flex flex-wrap items-center gap-3">
            <span class="inline-flex items-center gap-1.5">
              <span class="h-2.5 w-2.5 rounded-full bg-amber-400"></span>
              Active
            </span>
            <span class="inline-flex items-center gap-1.5">
              <span class="h-2.5 w-2.5 rounded-full bg-sky-400"></span>
              Favorites
            </span>
            <span class="hidden sm:inline text-sky-200/70">Cliquer sur la carte pour interroger les coordonnées</span>
          </div>

          @if (activeCoords()) {
            <span class="inline-flex items-center gap-1 font-mono-tabular text-sky-200">
              <lucide-icon [img]="NavigationIcon" class="h-3 w-3 text-amber-300"></lucide-icon>
              {{ activeCoords()!.lat | number: '1.2-2' }}°, {{ activeCoords()!.lon | number: '1.2-2' }}°
            </span>
          }
        </div>
      </div>
    </div>
  `,
})
export class WeatherMapComponent {
  @Input() markers: WeatherMapMarker[] = [];
  @Input() activeLatitude?: number;
  @Input() activeLongitude?: number;

  @Output() citySelected = new EventEmitter<WeatherMapMarker>();
  @Output() coordsSelected = new EventEmitter<{ lat: number; lon: number }>();

  readonly GlobeIcon = Globe2;
  readonly PinIcon = MapPin;
  readonly StarIcon = Star;
  readonly CompassIcon = Compass;
  readonly NavigationIcon = Navigation;

  readonly activeRegion = signal<MapRegion>('euro-med');
  readonly regionList = Object.values(REGIONS);

  readonly gridLatitudes = [-30, 0, 30, 45, 60];
  readonly gridLongitudes = [-120, -60, 0, 15, 60, 120];

  readonly activeCoords = computed(() => {
    if (this.activeLatitude !== undefined && this.activeLongitude !== undefined) {
      return { lat: this.activeLatitude, lon: this.activeLongitude };
    }
    const activeMarker = this.markers.find((m) => m.isActive);
    return activeMarker ? { lat: activeMarker.latitude, lon: activeMarker.longitude } : null;
  });

  readonly viewBox = computed(() => {
    const reg = REGIONS[this.activeRegion()];
    const x1 = this.lonToX(reg.minLon);
    const x2 = this.lonToX(reg.maxLon);
    const y1 = this.latToY(reg.maxLat);
    const y2 = this.latToY(reg.minLat);
    return `${x1.toFixed(1)} ${y1.toFixed(1)} ${(x2 - x1).toFixed(1)} ${(y2 - y1).toFixed(1)}`;
  });

  readonly dotRadius = computed(() => {
    const reg = this.activeRegion();
    return reg === 'world' ? 5.5 : reg === 'euro-med' ? 2.4 : 1.5;
  });

  readonly pulseRadius = computed(() => this.dotRadius() * 2.5);

  readonly labelFontSize = computed(() => {
    const reg = this.activeRegion();
    return reg === 'world' ? 11 : reg === 'euro-med' ? 4.4 : 2.8;
  });

  readonly labelOffset = computed(() => {
    const reg = this.activeRegion();
    return reg === 'world' ? 8 : reg === 'euro-med' ? 3.5 : 2.2;
  });

  lonToX(lon: number): number {
    return ((lon + 180) / 360) * 720;
  }

  latToY(lat: number): number {
    return ((90 - lat) / 180) * 360;
  }

  onMarkerClick(event: MouseEvent, marker: WeatherMapMarker): void {
    event.stopPropagation();
    this.citySelected.emit(marker);
  }

  onMapClick(event: MouseEvent): void {
    const svg = event.currentTarget as SVGSVGElement;
    const rect = svg.getBoundingClientRect();
    if (!rect.width || !rect.height) return;

    const reg = REGIONS[this.activeRegion()];
    const vx = this.lonToX(reg.minLon);
    const vy = this.latToY(reg.maxLat);
    const vw = this.lonToX(reg.maxLon) - vx;
    const vh = this.latToY(reg.minLat) - vy;

    const relX = (event.clientX - rect.left) / rect.width;
    const relY = (event.clientY - rect.top) / rect.height;

    const svgX = vx + relX * vw;
    const svgY = vy + relY * vh;

    const lon = Number((((svgX / 720) * 360) - 180).toFixed(4));
    const lat = Number((90 - ((svgY / 360) * 180)).toFixed(4));

    if (lat >= -85 && lat <= 85 && lon >= -180 && lon <= 180) {
      this.coordsSelected.emit({ lat, lon });
    }
  }
}

export function cityToMapMarker(
  city: City,
  options?: { isFavorite?: boolean; isActive?: boolean; observation?: WeatherObservation }
): WeatherMapMarker {
  return {
    id: city.id,
    name: city.name,
    country: city.country,
    latitude: city.latitude,
    longitude: city.longitude,
    isFavorite: options?.isFavorite,
    isActive: options?.isActive,
    observation: options?.observation,
  };
}
