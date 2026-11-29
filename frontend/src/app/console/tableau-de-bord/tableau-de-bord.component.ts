import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, of } from 'rxjs';
import { AuthService } from '../../core/auth.service';
import { CliniqueService } from '../../core/clinique.service';
import { TableauDeBord } from '../../core/models';
import { couleurNiveau, libelleOrientation } from '../../core/triage';
import { PastilleNiveauComponent } from '../partage/pastille-niveau.component';

/** Accueil de la console : indicateurs du jour, prochains rendez-vous et derniers appels. */
@Component({
  selector: 'app-tableau-de-bord',
  imports: [DatePipe, RouterLink, PastilleNiveauComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="entete">
      <div>
        <h1>Bonjour, {{ prenom() }}</h1>
        <p class="discret">{{ (tdb()?.date ?? '') | date: 'fullDate' }}</p>
      </div>
      <div class="en-ligne">
        @if (auth.aUnDesRoles(['INFIRMIER', 'MEDECIN'])) { <a class="bouton" routerLink="/console/appels">Consigner un appel</a> }
        <a class="bouton secondaire" routerLink="/console/rendez-vous">Agenda</a>
      </div>
    </section>

    @if (tdb(); as t) {
      <div class="indicateurs">
        <article><span>Appels aujourd'hui</span><strong>{{ t.appelsDuJour }}</strong><small>{{ t.appelsUrgents }} de niveau 1 ou 2</small></article>
        <article><span>Rendez-vous du jour</span><strong>{{ t.rendezVousDuJour }}</strong><small>{{ t.rendezVousConfirmes }} confirmés</small></article>
        <article><span>Avis envoyés (24 h)</span><strong>{{ t.avisDernieres24h }}</strong><small>courriel et SMS</small></article>
        <article><span>Patients inscrits</span><strong>{{ t.patients }}</strong><small>dossiers actifs</small></article>
      </div>

      <div class="deux-colonnes">
        <section class="carte">
          <div class="entete"><h2>Prochains rendez-vous</h2><a routerLink="/console/rendez-vous">Voir l'agenda</a></div>
          <ul class="liste">
            @for (r of t.prochainsRendezVous; track r.id) {
              <li>
                <div class="date"><strong>{{ r.debut | date: 'HH:mm' }}</strong><small>{{ r.debut | date: 'EEE d MMM' }}</small></div>
                <div class="corps"><strong>{{ r.patientNomComplet }}</strong><small>{{ r.motif }} · {{ r.professionnel }}</small></div>
                <span class="statut" [class]="'statut ' + r.statut">{{ r.statut === 'CONFIRME' ? 'Confirmé' : 'Planifié' }}</span>
              </li>
            } @empty { <li class="vide">Aucun rendez-vous à venir.</li> }
          </ul>
        </section>

        <section class="carte">
          <div class="entete"><h2>Triage du jour</h2></div>
          <div class="repartition">
            @for (n of niveaux; track n) {
              <div class="colonne">
                <div class="barre" [style.height.%]="hauteur(n)" [style.background]="couleur(n)"></div>
                <strong>{{ compte(n) }}</strong>
                <small>Niv. {{ n }}</small>
              </div>
            }
          </div>
          <h3>Derniers appels</h3>
          <ul class="liste compacte">
            @for (a of t.derniersAppels; track a.id) {
              <li>
                <app-pastille-niveau [niveau]="a.niveau" />
                <div class="corps"><strong>{{ a.motif }}</strong><small>{{ a.recuLe | date: 'HH:mm' }} · {{ orientation(a.orientation) }}</small></div>
              </li>
            } @empty { <li class="vide">Aucun appel aujourd'hui.</li> }
          </ul>
        </section>
      </div>
    } @else {
      <p class="discret">Chargement des indicateurs…</p>
    }
  `,
  styles: `
    .indicateurs { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 1rem; margin-bottom: 1.25rem; }
    .indicateurs article { background: #fff; border: 1px solid var(--bordure); border-radius: 16px; padding: 1.1rem 1.2rem; display: flex; flex-direction: column; gap: .2rem; }
    .indicateurs article:first-child { background: linear-gradient(135deg, #0e7c7b, #0b3c49); color: #fff; border: 0; }
    .indicateurs article:first-child small, .indicateurs article:first-child span { color: rgba(255,255,255,.8); }
    .indicateurs span { color: var(--encre-douce); font-size: .85rem; font-weight: 600; }
    .indicateurs strong { font-family: var(--police-titre); font-size: 2.1rem; }
    .indicateurs small { color: var(--encre-douce); }
    .liste { list-style: none; margin: 0; padding: 0; }
    .liste li { display: flex; align-items: center; gap: .9rem; padding: .7rem 0; border-bottom: 1px solid #edf3f1; }
    .liste li:last-child { border-bottom: 0; }
    .liste .date { display: flex; flex-direction: column; min-width: 78px; }
    .liste .date small, .corps small { color: var(--encre-douce); font-size: .8rem; }
    .corps { display: flex; flex-direction: column; flex: 1; min-width: 0; }
    .vide { color: var(--encre-douce); justify-content: center; }
    .repartition { display: flex; gap: .8rem; align-items: flex-end; height: 150px; margin-bottom: 1.2rem; }
    .colonne { flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: flex-end; height: 100%; gap: .25rem; }
    .colonne .barre { width: 100%; max-width: 46px; border-radius: 8px 8px 3px 3px; min-height: 4px; }
    .colonne small { color: var(--encre-douce); font-size: .75rem; }
    @media (max-width: 1000px) { .indicateurs { grid-template-columns: repeat(2, 1fr); } }
  `,
})
export class TableauDeBordComponent {
  protected readonly auth = inject(AuthService);
  private readonly clinique = inject(CliniqueService);

  protected readonly tdb = toSignal(this.clinique.tableauDeBord().pipe(catchError(() => of<TableauDeBord | null>(null))), {
    initialValue: null,
  });
  protected readonly niveaux = ['1', '2', '3', '4', '5'];
  protected readonly prenom = computed(() => this.auth.utilisateur()?.nomComplet.split(' ').slice(-2, -1)[0] ?? '');
  protected readonly maximum = computed(() => Math.max(1, ...Object.values(this.tdb()?.appelsParNiveau ?? {})));

  protected compte(n: string): number {
    return this.tdb()?.appelsParNiveau[n] ?? 0;
  }

  protected hauteur(n: string): number {
    return (this.compte(n) / this.maximum()) * 85 + 3;
  }

  protected couleur(n: string): string {
    return couleurNiveau(Number(n));
  }

  protected orientation(o: Parameters<typeof libelleOrientation>[0]): string {
    return libelleOrientation(o);
  }
}
