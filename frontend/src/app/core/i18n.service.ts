import { Injectable, computed, signal } from '@angular/core';
import { DICTIONNAIRE, Langue } from './i18n';

const CLE = 'cliniflow.langue';

/**
 * Traduction légère par signal pour la page d'accueil et le portail patient (FR / EN).
 * La console du personnel reste en français, langue de travail de la clinique.
 */
@Injectable({ providedIn: 'root' })
export class I18nService {
  private readonly _langue = signal<Langue>(langueInitiale());
  readonly langue = this._langue.asReadonly();
  readonly locale = computed(() => (this._langue() === 'fr' ? 'fr-CA' : 'en-CA'));

  t(cle: keyof (typeof DICTIONNAIRE)['fr']): string {
    return DICTIONNAIRE[this._langue()][cle] ?? cle;
  }

  changer(langue: Langue): void {
    this._langue.set(langue);
    document.documentElement.lang = langue === 'fr' ? 'fr-CA' : 'en-CA';
    try {
      localStorage.setItem(CLE, langue);
    } catch {
      // Préférence non mémorisée : sans conséquence.
    }
  }

  basculer(): void {
    this.changer(this._langue() === 'fr' ? 'en' : 'fr');
  }
}

function langueInitiale(): Langue {
  try {
    const enregistree = localStorage.getItem(CLE);
    if (enregistree === 'fr' || enregistree === 'en') {
      return enregistree;
    }
  } catch {
    // ignoré
  }
  return navigator.language?.toLowerCase().startsWith('en') ? 'en' : 'fr';
}
