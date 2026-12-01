import { Component, Input } from '@angular/core';
import { WeatherConditionKind } from '../utils/weather-theme';

@Component({
  selector: 'ww-weather-scene',
  standalone: true,
  template: `
    <div
      class="relative flex items-center justify-center select-none shrink-0"
      [style.width.px]="size"
      [style.height.px]="size"
      aria-hidden="true"
    >
      @switch (kind) {
        @case ('sun') {
          <svg viewBox="0 0 96 96" class="h-full w-full overflow-visible">
            <circle cx="48" cy="48" r="30" class="fill-amber-300/25 ww-anim-sun-pulse" />
            <g class="ww-anim-sun-spin stroke-amber-300" stroke-width="3.5" stroke-linecap="round">
              <line x1="48" y1="8" x2="48" y2="17" />
              <line x1="48" y1="79" x2="48" y2="88" />
              <line x1="8" y1="48" x2="17" y2="48" />
              <line x1="79" y1="48" x2="88" y2="48" />
              <line x1="19.7" y1="19.7" x2="26.1" y2="26.1" />
              <line x1="69.9" y1="69.9" x2="76.3" y2="76.3" />
              <line x1="76.3" y1="19.7" x2="69.9" y2="26.1" />
              <line x1="26.1" y1="69.9" x2="19.7" y2="76.3" />
            </g>
            <circle cx="48" cy="48" r="20" class="fill-amber-400" />
            <circle cx="43" cy="43" r="8" class="fill-yellow-200/75" />
          </svg>
        }
        @case ('heat') {
          <svg viewBox="0 0 96 96" class="h-full w-full overflow-visible">
            <circle cx="48" cy="44" r="32" class="fill-orange-300/30 ww-anim-sun-pulse" />
            <circle cx="48" cy="44" r="21" class="fill-amber-300" />
            <path
              d="M20 76 Q32 70 42 76 T64 76 T82 76"
              fill="none"
              stroke="rgba(255,255,255,0.8)"
              stroke-width="3"
              stroke-linecap="round"
              class="ww-anim-float"
            />
          </svg>
        }
        @case ('partly-cloudy') {
          <svg viewBox="0 0 96 96" class="h-full w-full overflow-visible">
            <circle cx="62" cy="34" r="15" class="fill-amber-300 ww-anim-sun-pulse" />
            <g class="ww-anim-float">
              <path d="M24 67h44a13 13 0 0 0 2-25.8A18 18 0 0 0 35 37a15 15 0 0 0-11 30z" fill="rgba(255,255,255,0.95)" />
            </g>
          </svg>
        }
        @case ('clouds') {
          <svg viewBox="0 0 96 96" class="h-full w-full overflow-visible">
            <g class="ww-anim-float">
              <path d="M26 62h42a13 13 0 0 0 2-25.8A18 18 0 0 0 35 32a15 15 0 0 0-9 30z" fill="rgba(226,232,240,0.92)" />
              <path d="M18 70h42a10 10 0 0 0 1-19.9A13 13 0 0 0 34 48a11 11 0 0 0-16 22z" fill="rgba(241,245,249,0.85)" />
            </g>
          </svg>
        }
        @case ('rain') {
          <svg viewBox="0 0 96 96" class="h-full w-full overflow-visible">
            <g class="ww-anim-float">
              <path d="M24 56h44a13 13 0 0 0 2-25.8A18 18 0 0 0 35 26a15 15 0 0 0-11 30z" fill="rgba(255,255,255,0.94)" />
            </g>
            <g stroke="#67e8f9" stroke-width="3.2" stroke-linecap="round">
              <line x1="34" y1="62" x2="30" y2="73" class="ww-anim-rain-1" />
              <line x1="48" y1="62" x2="44" y2="73" class="ww-anim-rain-2" />
              <line x1="62" y1="62" x2="58" y2="73" class="ww-anim-rain-3" />
            </g>
          </svg>
        }
        @case ('storm') {
          <svg viewBox="0 0 96 96" class="h-full w-full overflow-visible">
            <g class="ww-anim-float">
              <path d="M23 54h46a13 13 0 0 0 2-25.8A18 18 0 0 0 36 24a15 15 0 0 0-13 30z" fill="rgba(226,232,240,0.92)" />
            </g>
            <polygon points="50,53 39,71 48,71 44,86 60,65 50,65" class="fill-amber-300 ww-anim-lightning" />
          </svg>
        }
        @case ('snow') {
          <svg viewBox="0 0 96 96" class="h-full w-full overflow-visible">
            <g class="ww-anim-float">
              <path d="M24 56h44a13 13 0 0 0 2-25.8A18 18 0 0 0 35 26a15 15 0 0 0-11 30z" fill="rgba(255,255,255,0.95)" />
            </g>
            <g fill="#e0f2fe">
              <circle cx="34" cy="66" r="3.2" class="ww-anim-snow-1" />
              <circle cx="48" cy="64" r="3.5" class="ww-anim-snow-2" />
              <circle cx="62" cy="67" r="3" class="ww-anim-snow-1" />
            </g>
          </svg>
        }
        @case ('fog') {
          <svg viewBox="0 0 96 96" class="h-full w-full overflow-visible">
            <g class="ww-anim-float">
              <path d="M24 52h44a12 12 0 0 0 2-23.8A16 16 0 0 0 36 25a14 14 0 0 0-12 27z" fill="rgba(226,232,240,0.88)" />
            </g>
            <g stroke="rgba(203,213,225,0.85)" stroke-width="3.5" stroke-linecap="round">
              <line x1="20" y1="64" x2="72" y2="64" />
              <line x1="26" y1="74" x2="78" y2="74" />
            </g>
          </svg>
        }
        @case ('night') {
          <svg viewBox="0 0 96 96" class="h-full w-full overflow-visible">
            <circle cx="46" cy="48" r="28" class="fill-indigo-300/20 ww-anim-sun-pulse" />
            <path d="M54 22A24 24 0 1 0 74 62 19 19 0 1 1 54 22Z" fill="#fde68a" />
            <circle cx="70" cy="26" r="2.5" fill="#fef3c7" class="ww-anim-star" />
            <circle cx="24" cy="28" r="2" fill="#e0f2fe" class="ww-anim-star" />
          </svg>
        }
      }
    </div>
  `,
})
export class WeatherSceneComponent {
  @Input() kind: WeatherConditionKind = 'sun';
  @Input() size = 88;
}
