import { Injectable, effect, inject, signal } from '@angular/core';
import { Title } from '@angular/platform-browser';
import { RouterStateSnapshot, TitleStrategy } from '@angular/router';
import { TranslationService } from './translation.service';

/** Titre de l'onglet (« WeatherWise — Prévisions ») dans la langue de l'interface. */
@Injectable({ providedIn: 'root' })
export class TranslatedTitleStrategy extends TitleStrategy {
  private readonly title = inject(Title);
  private readonly i18n = inject(TranslationService);
  private readonly current = signal<string | undefined>(undefined);

  constructor() {
    super();
    effect(() => {
      const [app, page] = this.current()?.split(' — ') ?? [];
      if (app) this.title.setTitle(page ? `${app} — ${this.i18n.t(page)}` : app);
    });
  }

  override updateTitle(snapshot: RouterStateSnapshot): void {
    this.current.set(this.buildTitle(snapshot));
  }
}
