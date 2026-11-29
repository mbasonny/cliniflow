import { registerLocaleData } from '@angular/common';
import localeEnCa from '@angular/common/locales/en-CA';
import localeFrCa from '@angular/common/locales/fr-CA';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import {
  ApplicationConfig,
  LOCALE_ID,
  inject,
  provideAppInitializer,
  provideZoneChangeDetection,
} from '@angular/core';
import { provideRouter, withComponentInputBinding, withInMemoryScrolling } from '@angular/router';
import { routes } from './app.routes';
import { authInterceptor } from './core/auth.interceptor';
import { AuthService } from './core/auth.service';
import { ConfigService } from './core/config.service';
import { erreurInterceptor } from './core/erreur.interceptor';

// Dates et nombres selon les conventions du Québec (et du Canada anglais pour le portail en anglais).
registerLocaleData(localeFrCa);
registerLocaleData(localeEnCa);

export const appConfig: ApplicationConfig = {
  providers: [
    { provide: LOCALE_ID, useValue: 'fr-CA' },
    provideZoneChangeDetection({ eventCoalescing: true }),
    provideRouter(routes, withComponentInputBinding(), withInMemoryScrolling({ anchorScrolling: 'enabled', scrollPositionRestoration: 'top' })),
    // L'ordre compte : le jeton est ajouté avant que les erreurs ne soient interprétées.
    provideHttpClient(withInterceptors([authInterceptor, erreurInterceptor])),
    // Configuration d'exécution puis restauration de la session, avant le premier rendu.
    provideAppInitializer(async () => {
      const config = inject(ConfigService);
      const auth = inject(AuthService);
      await config.charger();
      await auth.initialiser();
    }),
  ],
};
