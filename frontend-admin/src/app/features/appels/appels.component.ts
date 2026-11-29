import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { FormControl, NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { catchError, debounceTime, distinctUntilChanged, finalize, map, of, startWith, switchMap } from 'rxjs';
import { AppelService } from '../../core/appel.service';
import { dateLocaleIso } from '../../core/date';
import { Appel, AppelRequest, EvaluationTriageRequest, Patient } from '../../core/models';
import { NotificationService } from '../../core/notification.service';
import { PatientService } from '../../core/patient.service';
import { couleurNiveau, couleurTexteNiveau, creerFormulaireSignesVitaux, libelleOrientation } from '../../core/triage';
import { PastilleNiveauComponent } from '../partage/pastille-niveau.component';
import { SignesVitauxComponent } from '../partage/signes-vitaux.component';

/**
 * Consultation téléphonique (contexte Info-Santé 8-1-1).
 * L'infirmière consigne l'appel, le serveur calcule le niveau et l'orientation, puis l'appel rejoint la liste du jour.
 */
@Component({
  selector: 'app-appels',
  standalone: true,
  imports: [ReactiveFormsModule, DatePipe, SignesVitauxComponent, PastilleNiveauComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './appels.component.html',
})
export class AppelsComponent {
  private readonly appelService = inject(AppelService);
  private readonly patientService = inject(PatientService);
  private readonly notifications = inject(NotificationService);
  private readonly fb = inject(NonNullableFormBuilder);

  /** Recherche facultative d'un patient déjà inscrit. */
  readonly recherchePatient = this.fb.control('');
  readonly patientChoisi = signal<Patient | null>(null);

  readonly suggestions = toSignal(
    this.recherchePatient.valueChanges.pipe(
      debounceTime(300),
      map((texte) => texte.trim()),
      distinctUntilChanged(),
      // Moins de deux caractères : on vide les suggestions sans appeler l'API.
      switchMap((terme) =>
        terme.length < 2
          ? of<Patient[]>([])
          : this.patientService.rechercher(terme).pipe(catchError(() => of<Patient[]>([]))),
      ),
    ),
    { initialValue: [] as Patient[] },
  );

  /** Formulaire principal, avec les signes vitaux dans un groupe imbriqué « evaluation ». */
  readonly formulaire = this.fb.group({
    patientId: new FormControl<number | null>(null),
    nomAppelant: ['', [Validators.required, Validators.maxLength(150)]],
    telephoneAppelant: ['', [Validators.required, Validators.pattern(/^\d{3}-\d{3}-\d{4}$/)]],
    motif: ['', [Validators.required, Validators.maxLength(255)]],
    notes: ['', Validators.maxLength(2000)],
    evaluation: creerFormulaireSignesVitaux(this.fb),
  });

  readonly enregistrement = signal(false);
  readonly dernierAppel = signal<Appel | null>(null);
  readonly appelsDuJour = signal<Appel[]>([]);
  readonly nombreUrgents = computed(() => this.appelsDuJour().filter((a) => a.niveau <= 2).length);

  readonly date = this.fb.control(dateLocaleIso());

  readonly couleur = computed(() => couleurNiveau(this.dernierAppel()?.niveau ?? 0));
  readonly couleurTexte = computed(() => couleurTexteNiveau(this.dernierAppel()?.niveau ?? 0));

  readonly libelleOrientation = libelleOrientation;

  constructor() {
    this.date.valueChanges
      .pipe(
        startWith(this.date.value),
        switchMap((date) => this.appelService.duJour(date).pipe(catchError(() => of<Appel[]>([])))),
        takeUntilDestroyed(),
      )
      .subscribe((appels) => this.appelsDuJour.set(appels));
  }

  /** Associe l'appel à un patient connu et préremplit les coordonnées de l'appelant. */
  choisirPatient(patient: Patient): void {
    this.patientChoisi.set(patient);
    this.formulaire.patchValue({
      patientId: patient.id,
      nomAppelant: `${patient.prenom} ${patient.nom}`,
      telephoneAppelant: patient.telephone,
    });
    this.formulaire.controls.evaluation.controls.age.setValue(ageDepuis(patient.dateNaissance));
    this.recherchePatient.setValue('');
  }

  retirerPatient(): void {
    this.patientChoisi.set(null);
    this.formulaire.controls.patientId.setValue(null);
  }

  invalide(champ: 'nomAppelant' | 'telephoneAppelant' | 'motif'): boolean {
    const controle = this.formulaire.controls[champ];
    return controle.invalid && (controle.touched || controle.dirty);
  }

  consigner(): void {
    if (this.formulaire.invalid) {
      this.formulaire.markAllAsTouched();
      return;
    }
    const valeur = this.formulaire.getRawValue();
    const demande: AppelRequest = {
      ...valeur,
      // Les validateurs garantissent que les signes vitaux sont tous renseignés.
      evaluation: valeur.evaluation as EvaluationTriageRequest,
    };
    this.enregistrement.set(true);
    this.appelService
      .consigner(demande)
      .pipe(finalize(() => this.enregistrement.set(false)))
      .subscribe((appel) => {
        this.dernierAppel.set(appel);
        this.notifications.succes(`Appel consigné : niveau ${appel.niveau}, ${appel.libelle}.`);
        if (appel.recuLe && dateLocaleIso(new Date(appel.recuLe)) === this.date.value) {
          this.appelsDuJour.update((liste) => [appel, ...liste]);
        }
        this.formulaire.reset();
        this.patientChoisi.set(null);
      });
  }
}

/** Calcule l'âge en années révolues à partir d'une date AAAA-MM-JJ. */
export function ageDepuis(dateNaissance: string, aujourdhui: Date = new Date()): number {
  const [annee, mois, jour] = dateNaissance.split('-').map(Number);
  let age = aujourdhui.getFullYear() - annee;
  const anniversairePasse =
    aujourdhui.getMonth() + 1 > mois || (aujourdhui.getMonth() + 1 === mois && aujourdhui.getDate() >= jour);
  if (!anniversairePasse) {
    age--;
  }
  return age;
}
