import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { FormControl, NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { catchError, debounceTime, distinctUntilChanged, map, of, startWith, switchMap, tap } from 'rxjs';
import { CliniqueService } from '../../core/clinique.service';
import { PatientService } from '../../core/patient.service';
import { PastilleNiveauComponent } from '../partage/pastille-niveau.component';
import { dateLocaleIso } from '../../core/date';
import { Patient, RendezVous, RendezVousRequest, StatutRendezVous } from '../../core/models';
import { NotificationService } from '../../core/notification.service';
import { RendezVousService } from '../../core/rendez-vous.service';

const LIBELLES_STATUT: Record<StatutRendezVous, string> = {
  PLANIFIE: 'Planifié',
  CONFIRME: 'Confirmé',
  ANNULE: 'Annulé',
  COMPLETE: 'Complété',
};

/** Agenda du jour : consultation, confirmation, annulation et création de rendez-vous. */
@Component({
  selector: 'app-rendez-vous',
  imports: [ReactiveFormsModule, DatePipe, PastilleNiveauComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './rendez-vous.component.html',
})
export class RendezVousComponent {
  private readonly rendezVousService = inject(RendezVousService);
  private readonly notifications = inject(NotificationService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly patientService = inject(PatientService);

  readonly professionnels = toSignal(
    inject(CliniqueService).clinique$.pipe(map((c) => c.professionnels), catchError(() => of<string[]>([]))),
    { initialValue: [] as string[] },
  );

  /** Recherche du patient par nom plutôt que par numéro de dossier. */
  readonly recherchePatient = this.fb.control('');
  readonly patientChoisi = signal<Patient | null>(null);
  readonly suggestions = toSignal(
    this.recherchePatient.valueChanges.pipe(
      debounceTime(250),
      map((t) => t.trim()),
      distinctUntilChanged(),
      switchMap((t) => (t.length < 2 ? of<Patient[]>([]) : this.patientService.rechercher(t).pipe(catchError(() => of<Patient[]>([]))))),
    ),
    { initialValue: [] as Patient[] },
  );

  readonly date = this.fb.control(dateLocaleIso());

  /** État local de la liste, modifié après chaque action pour éviter un rechargement complet. */
  readonly rendezVous = signal<RendezVous[]>([]);
  readonly chargement = signal(false);
  readonly actionEnCours = signal<number | null>(null);
  readonly nombreConfirmes = computed(
    () => this.rendezVous().filter((rdv) => rdv.statut === 'CONFIRME').length,
  );

  readonly formulaire = this.fb.group({
    patientId: new FormControl<number | null>(null, [Validators.required, Validators.min(1)]),
    debut: ['', Validators.required],
    dureeMinutes: this.fb.control(30, [Validators.required, Validators.min(10), Validators.max(120)]),
    motif: ['', [Validators.required, Validators.maxLength(255)]],
    professionnel: ['', Validators.required],
  });

  constructor() {
    // Chaque changement de date recharge la liste ; switchMap annule une requête devenue inutile.
    this.date.valueChanges
      .pipe(
        startWith(this.date.value),
        tap(() => this.chargement.set(true)),
        switchMap((date) =>
          this.rendezVousService.duJour(date).pipe(catchError(() => of<RendezVous[]>([]))),
        ),
        takeUntilDestroyed(),
      )
      .subscribe((liste) => {
        this.rendezVous.set(liste);
        this.chargement.set(false);
      });
  }

  libelleStatut(statut: StatutRendezVous): string {
    return LIBELLES_STATUT[statut];
  }

  confirmer(rdv: RendezVous): void {
    this.executer(rdv, this.rendezVousService.confirmer(rdv.id), 'Rendez-vous confirmé.');
  }

  completer(rdv: RendezVous): void {
    this.executer(rdv, this.rendezVousService.completer(rdv.id), 'Rendez-vous complété.');
  }

  choisirPatient(patient: Patient): void {
    this.patientChoisi.set(patient);
    this.formulaire.controls.patientId.setValue(patient.id);
    this.recherchePatient.setValue('');
  }

  retirerPatient(): void {
    this.patientChoisi.set(null);
    this.formulaire.controls.patientId.setValue(null);
  }

  annuler(rdv: RendezVous): void {
    this.executer(rdv, this.rendezVousService.annuler(rdv.id), 'Rendez-vous annulé.');
  }

  creer(): void {
    if (this.formulaire.invalid) {
      this.formulaire.markAllAsTouched();
      return;
    }
    const valeur = this.formulaire.getRawValue();
    const demande: RendezVousRequest = {
      patientId: Number(valeur.patientId),
      // Le champ datetime-local renvoie AAAA-MM-JJTHH:mm ; l'API attend les secondes.
      debut: valeur.debut.length === 16 ? `${valeur.debut}:00` : valeur.debut,
      dureeMinutes: valeur.dureeMinutes,
      motif: valeur.motif,
      professionnel: valeur.professionnel,
    };
    this.rendezVousService.creer(demande).subscribe((cree) => {
      this.notifications.succes('Rendez-vous planifié.');
      this.formulaire.reset();
      this.patientChoisi.set(null);
      if (cree.debut.startsWith(this.date.value)) {
        this.rendezVous.update((liste) =>
          [...liste, cree].sort((a, b) => a.debut.localeCompare(b.debut)),
        );
      }
    });
  }

  private executer(rdv: RendezVous, action: ReturnType<RendezVousService['confirmer']>, message: string): void {
    this.actionEnCours.set(rdv.id);
    action.subscribe({
      next: (misAJour) => {
        // Remplacement immuable de l'élément modifié dans le signal.
        this.rendezVous.update((liste) => liste.map((r) => (r.id === misAJour.id ? misAJour : r)));
        this.notifications.succes(message);
        this.actionEnCours.set(null);
      },
      error: () => this.actionEnCours.set(null),
    });
  }
}
