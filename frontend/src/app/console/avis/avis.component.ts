import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { catchError, of } from 'rxjs';
import { AvisService } from '../../core/avis.service';
import { Avis } from '../../core/models';

/** Journal des avis envoyés aux patients par le service de notifications (ou le bac à sable local). */
@Component({
  selector: 'app-avis',
  imports: [DatePipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="entete">
      <div>
        <h1>Avis aux patients</h1>
        <p class="discret">Courriels et SMS émis à la confirmation d'un rendez-vous. Les coordonnées sont masquées.</p>
      </div>
      <button type="button" class="secondaire" (click)="charger()">Actualiser</button>
    </section>

    <div class="compteurs">
      <div><strong>{{ avis().length }}</strong><span>avis récents</span></div>
      <div class="ok"><strong>{{ envoyes() }}</strong><span>envoyés</span></div>
      <div class="ko"><strong>{{ echecs() }}</strong><span>en échec</span></div>
    </div>

    <section class="carte tableau">
      <table>
        <thead><tr><th>Date</th><th>Canal</th><th>Destinataire</th><th class="large">Message</th><th>Fournisseur</th><th>Statut</th></tr></thead>
        <tbody>
          @for (a of avis(); track a.id) {
            <tr>
              <td>{{ a.traiteLe | date: 'd MMM HH:mm' }}</td>
              <td><span class="canal" [class.sms]="a.canal === 'SMS'">{{ a.canal === 'SMS' ? 'SMS' : 'Courriel' }}</span></td>
              <td><code>{{ a.destinataireMasque }}</code></td>
              <td><strong>{{ a.sujet }}</strong><br /><small class="discret">{{ a.corps }}</small></td>
              <td><small>{{ a.fournisseur }}</small><br /><small class="discret">RDV n° {{ a.rendezVousId }}</small></td>
              <td><span class="statut" [class]="'statut ' + a.statut">{{ a.statut === 'ENVOYE' ? 'Envoyé' : 'Échec' }}</span></td>
            </tr>
          } @empty {
            <tr><td colspan="6" class="vide">Aucun avis pour le moment. Confirmez un rendez-vous pour en générer un.</td></tr>
          }
        </tbody>
      </table>
    </section>
  `,
  styles: `
    .canal { font-size: .78rem; font-weight: 700; padding: .2rem .55rem; border-radius: 6px; background: #e3f5f1; color: var(--sarcelle-fonce); }
    .canal.sms { background: #fff0eb; color: #c2410c; }
  `,
})
export class AvisComponent {
  private readonly service = inject(AvisService);
  protected readonly avis = signal<Avis[]>([]);
  protected readonly envoyes = computed(() => this.avis().filter((a) => a.statut === 'ENVOYE').length);
  protected readonly echecs = computed(() => this.avis().filter((a) => a.statut === 'ECHEC').length);

  constructor() {
    this.charger();
  }

  protected charger(): void {
    this.service.lister().pipe(catchError(() => of<Avis[]>([]))).subscribe((liste) => this.avis.set(liste));
  }
}
