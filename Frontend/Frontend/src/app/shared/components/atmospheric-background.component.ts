import { Component, computed, inject } from '@angular/core';
import { WeatherThemeService } from '../../core/services/weather-theme.service';

interface ParticleSpec {
  left: string;
  delay: string;
  duration: string;
  size: number;
}

@Component({
  selector: 'ww-atmospheric-background',
  standalone: true,
  template: `
    <div
      class="pointer-events-none fixed inset-0 -z-10 overflow-hidden select-none transition-colors duration-700"
      [style.background]="'linear-gradient(155deg, var(--ww-sky-top) 0%, var(--ww-sky-mid) 48%, var(--ww-sky-bottom) 100%)'"
      aria-hidden="true"
    >
      <!-- Ambient Sky Glow Orbs -->
      <div
        class="absolute -right-24 -top-24 h-[34rem] w-[34rem] rounded-full blur-3xl transition-all duration-1000"
        [style.background]="'radial-gradient(circle, var(--ww-glow-b) 0%, transparent 70%)'"
      ></div>
      <div
        class="absolute -bottom-32 -left-24 h-[36rem] w-[36rem] rounded-full blur-3xl transition-all duration-1000"
        [style.background]="'radial-gradient(circle, var(--ww-glow-a) 0%, transparent 72%)'"
      ></div>

      <!-- Sun Glow Halo (Sunny / Clear Day / Partly Cloudy) -->
      @if (kind() === 'sun' || kind() === 'heat' || kind() === 'partly-cloudy') {
        <div
          class="absolute right-[8%] top-[7%] h-52 w-52 rounded-full blur-2xl ww-anim-sun-pulse"
          style="background: radial-gradient(circle, rgba(253, 224, 71, 0.42) 0%, rgba(251, 146, 60, 0.14) 55%, transparent 75%);"
        ></div>
      }

      <!-- Night Sky Stars & Glowing Crescent Moon -->
      @if (kind() === 'night' || theme().isNight) {
        <div class="absolute inset-0">
          @for (star of stars; track $index) {
            <span
              class="absolute rounded-full bg-white ww-anim-star"
              [style.left]="star.left"
              [style.top]="star.top"
              [style.width.px]="star.size"
              [style.height.px]="star.size"
              [style.animation-delay]="star.delay"
            ></span>
          }
          @if (kind() === 'night') {
            <div class="absolute right-[10%] top-[8%] h-24 w-24 rounded-full bg-amber-100/15 blur-xl"></div>
            <svg viewBox="0 0 80 80" class="absolute right-[11%] top-[9%] h-16 w-16 opacity-80">
              <path
                d="M48 12A26 26 0 1 0 68 54 21 21 0 1 1 48 12Z"
                fill="rgba(254, 243, 199, 0.88)"
              />
            </svg>
          }
        </div>
      }

      <!-- Drifting Atmospheric Cloud Silhouettes -->
      @if (kind() === 'partly-cloudy' || kind() === 'clouds' || kind() === 'rain' || kind() === 'storm' || kind() === 'snow') {
        <svg
          viewBox="0 0 1200 320"
          class="absolute -top-6 left-0 w-[115%] opacity-25 ww-anim-cloud-drift"
          preserveAspectRatio="none"
        >
          <path
            d="M0,180 C120,120 220,120 320,165 C420,90 580,95 690,155 C810,80 980,95 1100,150 C1150,130 1185,145 1200,160 L1200,0 L0,0 Z"
            fill="rgba(226, 232, 240, 0.35)"
          />
        </svg>
        <svg
          viewBox="0 0 1200 280"
          class="absolute top-16 -left-10 w-[120%] opacity-20 ww-anim-cloud-drift-slow"
          preserveAspectRatio="none"
        >
          <path
            d="M0,140 C160,70 300,90 420,145 C560,60 720,75 840,140 C960,85 1100,95 1200,130 L1200,0 L0,0 Z"
            fill="rgba(186, 230, 253, 0.30)"
          />
        </svg>
      }

      <!-- Fog Mist Layers -->
      @if (kind() === 'fog') {
        <div
          class="absolute inset-x-0 top-1/4 h-44 blur-3xl ww-anim-fog"
          style="background: linear-gradient(90deg, transparent, rgba(226, 232, 240, 0.32), rgba(203, 213, 225, 0.25), transparent);"
        ></div>
        <div
          class="absolute inset-x-0 bottom-1/4 h-52 blur-3xl ww-anim-fog"
          style="animation-delay: -6s; background: linear-gradient(90deg, transparent, rgba(203, 213, 225, 0.28), rgba(148, 163, 184, 0.22), transparent);"
        ></div>
      }

      <!-- Animated Rain Drops -->
      @if (kind() === 'rain' || kind() === 'storm') {
        <div class="absolute inset-0 overflow-hidden">
          @for (drop of rainDrops; track $index) {
            <span
              class="absolute top-0 w-[1.5px] rounded-full bg-gradient-to-b from-transparent via-cyan-200/75 to-sky-300/90 ww-anim-bg-rain"
              [style.left]="drop.left"
              [style.height.px]="drop.size"
              [style.animation-delay]="drop.delay"
              [style.animation-duration]="drop.duration"
            ></span>
          }
        </div>
      }

      <!-- Thunderstorm Ambient Sky Flash -->
      @if (kind() === 'storm') {
        <div class="absolute inset-0 bg-indigo-100/80 ww-anim-sky-lightning"></div>
      }

      <!-- Animated Snowflakes -->
      @if (kind() === 'snow') {
        <div class="absolute inset-0 overflow-hidden">
          @for (flake of snowflakes; track $index) {
            <span
              class="absolute top-0 rounded-full bg-white/85 blur-[0.5px] ww-anim-bg-snow"
              [style.left]="flake.left"
              [style.width.px]="flake.size"
              [style.height.px]="flake.size"
              [style.animation-delay]="flake.delay"
              [style.animation-duration]="flake.duration"
            ></span>
          }
        </div>
      }

      <!-- Atmospheric Mountain / Horizon Depth Layer -->
      <svg
        viewBox="0 0 1440 240"
        class="absolute bottom-0 left-0 h-44 w-full opacity-35 sm:h-56"
        preserveAspectRatio="none"
      >
        <path
          d="M0,180 C240,120 420,205 680,145 C920,90 1160,185 1440,130 L1440,240 L0,240 Z"
          fill="rgba(2, 6, 23, 0.45)"
        />
        <path
          d="M0,205 C280,155 560,220 860,175 C1110,138 1290,195 1440,170 L1440,240 L0,240 Z"
          fill="rgba(2, 6, 23, 0.65)"
        />
      </svg>

      <!-- Subtle Contrast Scrim for WCAG AA Glass Readability -->
      <div class="absolute inset-0 bg-slate-950/20"></div>
    </div>
  `,
})
export class AtmosphericBackgroundComponent {
  private readonly themeService = inject(WeatherThemeService);

  readonly theme = this.themeService.activeTheme;
  readonly kind = computed(() => this.theme().kind);

  readonly stars = Array.from({ length: 28 }, (_, i) => ({
    left: `${(i * 37) % 98}%`,
    top: `${(i * 19) % 58}%`,
    size: i % 3 === 0 ? 3 : 2,
    delay: `${((i * 0.43) % 4).toFixed(2)}s`,
  }));

  readonly rainDrops: ParticleSpec[] = Array.from({ length: 26 }, (_, i) => ({
    left: `${(i * 4.1) % 100}%`,
    delay: `${((i * 0.19) % 1.4).toFixed(2)}s`,
    duration: `${(0.85 + (i % 5) * 0.14).toFixed(2)}s`,
    size: 28 + (i % 4) * 14,
  }));

  readonly snowflakes: ParticleSpec[] = Array.from({ length: 24 }, (_, i) => ({
    left: `${(i * 4.3) % 98}%`,
    delay: `${((i * 0.45) % 4.5).toFixed(2)}s`,
    duration: `${(5.5 + (i % 5) * 1.1).toFixed(2)}s`,
    size: 4 + (i % 4) * 2,
  }));
}
