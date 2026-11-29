import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { catchError, finalize, map, of } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { CliniqueService } from '../core/clinique.service';
import { dateLocaleIso } from '../core/date';
import { I18nService } from '../core/i18n.service';
import { LogoComponent } from '../core/logo.component';
import { Disponibilite, RendezVous } from '../core/models';
import { NotificationService } from '../core/notification.service';
import { RendezVousService } from '../core/rendez-vous.service';

/** Prochain jour ouvrable (lundi à vendredi) à partir de demain. */
export function prochainJourOuvrable(depuis: Date = new Date()): string {
  const jour = new Date(depuis.getFullYear(), depuis.getMonth(), depuis.getDate() + 1);
  while (jour.getDay() === 0 || jour.getDay() === 6) {
    jour.setDate(jour.getDate() + 1);
  }
  return dateLocaleIso(jour);
}

/** Portail patient bilingue : mes rendez-vous, réservation d'une plage libre, annulation. */
@Component({
  selector: 'app-portail',
  imports: [DatePipe, FormsModule, RouterLink, LogoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './portail.component.html',
  styleUrl: './portail.component.scss',
})
export class PortailComponent {
  protected readonly auth = inject(AuthService);
  protected readonly i18n = inject(I18nService);
  private readonly rendezVousService = inject(RendezVousService);
  private readonly notifications = inject(NotificationService);

  protected readonly professionnels = toSignal(
    inject(CliniqueService).clinique$.pipe(map((c) => c.professionnels), catchError(() => of<string[]>([]))),
    { initialValue: [] as string[] },
  );

  protected readonly rendezVous = signal<RendezVous[]>([]);
  protected readonly aVenir = computed(() =>
    this.rendezVous()
      .filter((r) => r.fin > this.maintenantLocal() && (r.statut === 'PLANIFIE' || r.statut === 'CONFIRME'))
      .sort((a, b) => a.debut.localeCompare(b.debut)),
  );
  protected readonly historique = computed(() => this.rendezVous().filter((r) => !this.aVenir().includes(r)));

  protected date = prochainJourOuvrable();
  protected professionnel = '';
  protected motif = '';
  protected readonly plages = signal<Disponibilite[]>([]);
  protected readonly plageChoisie = signal<Disponibilite | null>(null);
  protected readonly chargementPlages = signal(false);
  protected readonly reservation = signal(false);
  protected readonly minimum = dateLocaleIso();

  constructor() {
    this.chargerRendezVous();
    this.chargerPlages();
  }

  protected chargerRendezVous(): void {
    this.rendezVousService
      .mesRendezVous()
      .pipe(catchError(() => of<RendezVous[]>([])))
      .subscribe((liste) => this.rendezVous.set(liste));
  }

  protected chargerPlages(): void {
    this.plageChoisie.set(null);
    this.chargementPlages.set(true);
    this.rendezVousService
      .disponibilites(this.date, this.professionnel || undefined)
      .pipe(
        catchError(() => of<Disponibilite[]>([])),
        finalize(() => this.chargementPlages.set(false)),
      )
      .subscribe((plages) => this.plages.set(plages));
  }

  protected reserver(): void {
    const plage = this.plageChoisie();
    const patientId = this.auth.utilisateur()?.patientId;
    if (!plage || !patientId) {
      return;
    }
    if (!this.motif.trim()) {
      this.notifications.erreur(this.i18n.t('portail.motifrequis'));
      return;
    }
    this.reservation.set(true);
    this.rendezVousService
      .creer({ patientId, debut: plage.debut, dureeMinutes: 30, motif: this.motif.trim(), professionnel: plage.professionnel })
      .pipe(finalize(() => this.reservation.set(false)))
      .subscribe(() => {
        this.notifications.succes(this.i18n.t('portail.reserve'));
        this.motif = '';
        this.chargerRendezVous();
        this.chargerPlages();
      });
  }

  protected annuler(rdv: RendezVous): void {
    this.rendezVousService.annuler(rdv.id).subscribe(() => {
      this.notifications.succes(this.i18n.t('portail.annule'));
      this.chargerRendezVous();
      this.chargerPlages();
    });
  }

  protected statut(rdv: RendezVous): string {
    return this.i18n.t(`statut.${rdv.statut}`);
  }

  private maintenantLocal(): string {
    const d = new Date();
    return `${dateLocaleIso(d)}T${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}:00`;
  }
}
