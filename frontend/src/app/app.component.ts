import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { NotificationService } from './core/notification.service';

/** Racine : zone de routage et bandeau de notification global. */
@Component({
  selector: 'app-root',
  imports: [RouterOutlet],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <router-outlet />
    @if (notifications.courante(); as notification) {
      <div class="toast" [class]="'toast ' + notification.type" role="status" aria-live="polite">
        <span>{{ notification.message }}</span>
        <button type="button" aria-label="Fermer" (click)="notifications.fermer()">×</button>
      </div>
    }
  `,
})
export class AppComponent {
  protected readonly notifications = inject(NotificationService);
}
