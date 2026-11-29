import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { catchError, debounceTime, distinctUntilChanged, map, of, startWith, Subject, switchMap } from 'rxjs';
import { Langue, Patient, PatientRequest } from '../../core/models';
import { NotificationService } from '../../core/notification.service';
import { PatientService } from '../../core/patient.service';

/** Liste des patients avec recherche réactive et formulaire de création. */
@Component({
  selector: 'app-patients',
  standalone: true,
  imports: [ReactiveFormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './patients.component.html',
})
export class PatientsComponent {
  private readonly patientService = inject(PatientService);
  private readonly notifications = inject(NotificationService);
  private readonly fb = inject(NonNullableFormBuilder);

  /** Champ de recherche, distinct du formulaire de création. */
  readonly recherche = this.fb.control('');

  /** Déclencheur manuel pour recharger la liste après une création. */
  private readonly rafraichir$ = new Subject<void>();

  /**
   * Flux de résultats : on attend 300 ms après la dernière frappe, on ignore les valeurs identiques,
   * puis switchMap annule la requête précédente si une nouvelle recherche arrive entre-temps.
   */
  private readonly termes$ = this.recherche.valueChanges.pipe(
    startWith(this.recherche.value),
    debounceTime(300),
    map((texte) => texte.trim()),
    distinctUntilChanged(),
  );

  readonly patients = toSignal(
    this.rafraichir$.pipe(
      startWith(undefined),
      switchMap(() => this.termes$),
      switchMap((terme) =>
        this.patientService.rechercher(terme).pipe(catchError(() => of<Patient[]>([]))),
      ),
    ),
    { initialValue: [] as Patient[] },
  );

  readonly nombreResultats = computed(() => this.patients().length);

  readonly enregistrement = signal(false);
  readonly formulaireVisible = signal(false);

  readonly langues: readonly Langue[] = ['FR', 'EN'];

  /** Formulaire typé : chaque contrôle est une chaîne non nulle. */
  readonly formulaire = this.fb.group({
    nom: ['', [Validators.required, Validators.maxLength(100)]],
    prenom: ['', [Validators.required, Validators.maxLength(100)]],
    dateNaissance: ['', Validators.required],
    numeroAssuranceMaladie: ['', [Validators.required, Validators.pattern(/^[A-Z]{4}\d{8}$/)]],
    courriel: ['', [Validators.required, Validators.email]],
    telephone: ['', [Validators.required, Validators.pattern(/^\d{3}-\d{3}-\d{4}$/)]],
    languePreferee: this.fb.control<Langue>('FR', Validators.required),
  });

  basculerFormulaire(): void {
    this.formulaireVisible.update((visible) => !visible);
  }

  /** Indique si un champ doit afficher son message d'erreur. */
  invalide(champ: keyof typeof this.formulaire.controls): boolean {
    const controle = this.formulaire.controls[champ];
    return controle.invalid && (controle.touched || controle.dirty);
  }

  enregistrer(): void {
    if (this.formulaire.invalid) {
      this.formulaire.markAllAsTouched();
      return;
    }
    const demande: PatientRequest = this.formulaire.getRawValue();
    this.enregistrement.set(true);
    this.patientService.creer(demande).subscribe({
      next: (patient) => {
        this.notifications.succes(`Patient ${patient.prenom} ${patient.nom} créé.`);
        this.formulaire.reset();
        this.formulaireVisible.set(false);
        this.enregistrement.set(false);
        this.rafraichir$.next();
      },
      error: () => this.enregistrement.set(false),
    });
  }
}
