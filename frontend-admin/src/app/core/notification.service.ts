import { Injectable, signal } from '@angular/core';

/** Message affiché dans le bandeau global de l'application. */
export interface Notification {
  type: 'succes' | 'erreur';
  message: string;
}

/**
 * Service minimal de notifications reposant sur un signal.
 * Le composant racine lit ce signal pour afficher un bandeau.
 */
@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly _courante = signal<Notification | null>(null);
  private minuterie?: ReturnType<typeof setTimeout>;

  /** Notification en cours d'affichage. */
  readonly courante = this._courante.asReadonly();

  succes(message: string): void {
    this.afficher({ type: 'succes', message });
  }

  erreur(message: string): void {
    this.afficher({ type: 'erreur', message });
  }

  fermer(): void {
    clearTimeout(this.minuterie);
    this._courante.set(null);
  }

  private afficher(notification: Notification): void {
    clearTimeout(this.minuterie);
    this._courante.set(notification);
    this.minuterie = setTimeout(() => this._courante.set(null), 6000);
  }
}
