import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, OnInit, inject, input, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { I18nService } from '../core/i18n.service';
import { LogoComponent } from '../core/logo.component';

const COMPTES = ['infirmier.demo', 'medecin.demo', 'accueil.demo', 'admin.demo', 'patient.demo'];

/** Connexion : formulaire en mode démo, redirection vers Keycloak en mode keycloak. */
@Component({
  selector: 'app-connexion',
  imports: [ReactiveFormsModule, RouterLink, LogoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="connexion">
      <section class="panneau-marque">
        <app-logo [clair]="true" [taille]="44" />
        <h1>{{ i18n.langue() === 'fr' ? 'Chaque appel trouve le bon soin, au bon moment.' : 'Every call finds the right care, at the right time.' }}</h1>
        <ul>
          <li>Triage ÉTG / CTAS</li>
          <li>Kafka · Keycloak · Step Functions</li>
          <li>FR / EN</li>
        </ul>
      </section>

      <section class="panneau-form">
        <div class="langues">
          <button type="button" class="lien" (click)="i18n.basculer()">{{ i18n.langue() === 'fr' ? 'English' : 'Français' }}</button>
        </div>
        <form [formGroup]="formulaire" (ngSubmit)="valider()" novalidate>
          <h2>{{ i18n.t('connexion.titre') }}</h2>
          <p class="discret">{{ i18n.t('connexion.sous') }}</p>

          @if (expiree()) { <p class="info">{{ i18n.t('connexion.expiree') }}</p> }

          @if (auth.modeKeycloak) {
            <button type="button" class="pleine" (click)="valider()">{{ i18n.t('connexion.keycloak') }}</button>
          } @else {
            <label>
              {{ i18n.t('connexion.utilisateur') }}
              <input formControlName="nomUtilisateur" autocomplete="username" list="comptes-demo" />
              <datalist id="comptes-demo">
                @for (c of comptes; track c) { <option [value]="c"></option> }
              </datalist>
            </label>
            <label>
              {{ i18n.t('connexion.motdepasse') }}
              <input type="password" formControlName="motDePasse" autocomplete="current-password" />
            </label>
            @if (echec()) { <p class="erreur" role="alert">{{ i18n.t('connexion.echec') }}</p> }
            <button type="submit" class="pleine" [disabled]="enCours() || formulaire.invalid">
              {{ enCours() ? i18n.t('connexion.encours') : i18n.t('connexion.bouton') }}
            </button>

            <div class="raccourcis">
              @for (c of comptes; track c) {
                <button type="button" class="secondaire" [class.choisi]="formulaire.controls.nomUtilisateur.value === c" (click)="choisir(c)">
                  {{ c.replace('.demo', '') }}
                </button>
              }
            </div>
            <p class="discret petit">Mot de passe / Password : <code>Demo123!</code></p>
          }
          <a routerLink="/" class="retour">← {{ i18n.t('connexion.retour') }}</a>
        </form>
      </section>
    </main>
  `,
  styles: `
    .connexion { min-height: 100vh; display: grid; grid-template-columns: 1fr 1fr; }
    .panneau-marque {
      background: radial-gradient(600px 400px at 20% 0%, rgba(94,234,212,.25), transparent 60%), linear-gradient(160deg, #0e7c7b, #0b2b33);
      color: #fff; padding: 3.5rem; display: flex; flex-direction: column; justify-content: center; gap: 2rem;
    }
    .panneau-marque h1 { font-size: clamp(1.8rem, 3vw, 2.6rem); line-height: 1.15; max-width: 28rem; }
    .panneau-marque ul { list-style: none; padding: 0; margin: 0; display: flex; flex-wrap: wrap; gap: .5rem; }
    .panneau-marque li { background: rgba(255,255,255,.12); border-radius: 999px; padding: .35rem .8rem; font-size: .85rem; font-weight: 600; }
    .panneau-form { display: flex; flex-direction: column; justify-content: center; padding: 2rem; position: relative; background: #fff; }
    .langues { position: absolute; top: 1.2rem; right: 1.5rem; }
    form { width: min(400px, 100%); margin: 0 auto; display: flex; flex-direction: column; gap: 1rem; }
    .pleine { justify-content: center; padding: .8rem; }
    .raccourcis { display: flex; flex-wrap: wrap; gap: .4rem; }
    .raccourcis button { padding: .3rem .65rem; font-size: .82rem; }
    .raccourcis .choisi { border-color: var(--sarcelle); background: #e3f5f1; }
    .info { background: #fff7e6; color: #92400e; padding: .6rem .8rem; border-radius: 10px; margin: 0; }
    .petit { font-size: .85rem; margin: 0; }
    .retour { font-size: .9rem; text-decoration: none; }
    @media (max-width: 860px) { .connexion { grid-template-columns: 1fr; } .panneau-marque { padding: 2rem; } }
  `,
})
export class ConnexionComponent implements OnInit {
  protected readonly auth = inject(AuthService);
  protected readonly i18n = inject(I18nService);
  private readonly router = inject(Router);
  private readonly fb = inject(NonNullableFormBuilder);

  /** Paramètres d'URL liés par withComponentInputBinding. */
  readonly utilisateur = input<string>();
  readonly retour = input<string>();
  readonly expiree = input<string>();

  protected readonly comptes = COMPTES;
  protected readonly enCours = signal(false);
  protected readonly echec = signal(false);

  protected readonly formulaire = this.fb.group({
    nomUtilisateur: ['', [Validators.required, Validators.maxLength(100)]],
    motDePasse: ['', [Validators.required, Validators.maxLength(200)]],
  });

  ngOnInit(): void {
    if (this.auth.connecte()) {
      void this.router.navigateByUrl(this.auth.accueil());
      return;
    }
    const prerempli = this.utilisateur();
    if (prerempli) {
      this.choisir(prerempli);
    }
  }

  protected choisir(compte: string): void {
    this.formulaire.setValue({ nomUtilisateur: compte, motDePasse: 'Demo123!' });
    this.echec.set(false);
  }

  protected async valider(): Promise<void> {
    if (!this.auth.modeKeycloak && this.formulaire.invalid) {
      return;
    }
    this.enCours.set(true);
    this.echec.set(false);
    try {
      const { nomUtilisateur, motDePasse } = this.formulaire.getRawValue();
      await this.auth.connexion(nomUtilisateur, motDePasse);
      const retour = this.retour();
      await this.router.navigateByUrl(retour && retour.startsWith('/') && !retour.startsWith('//') ? retour : this.auth.accueil());
    } catch (e) {
      this.echec.set(e instanceof HttpErrorResponse && e.status === 401);
    } finally {
      this.enCours.set(false);
    }
  }
}
