import { registerLocaleData } from '@angular/common';
import localeFrCa from '@angular/common/locales/fr-CA';
import {
  APP_INITIALIZER,
  ApplicationConfig,
  LOCALE_ID,
  provideZoneChangeDetection,
} from '@angular/core';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { routes } from './app.routes';
import { AuthService } from './core/auth.service';
import { authInterceptor } from './core/auth.interceptor';
import { erreurInterceptor } from './core/erreur.interceptor';

// Les dates et les nombres sont formatés selon les conventions du Québec.
registerLocaleData(localeFrCa);

export const appConfig: ApplicationConfig = {
  providers: [
    { provide: LOCALE_ID, useValue: 'fr-CA' },
    provideZoneChangeDetection({ eventCoalescing: true }),
    provideRouter(routes, withComponentInputBinding()),
    // L'ordre compte : le jeton est ajouté avant que les erreurs ne soient interprétées.
    provideHttpClient(withInterceptors([authInterceptor, erreurInterceptor])),
    // L'application ne s'affiche qu'une fois la session Keycloak établie.
    // Angular 17 n'offre pas provideAppInitializer : la fabrique renvoie une fonction qui retourne la promesse attendue.
    {
      provide: APP_INITIALIZER,
      multi: true,
      deps: [AuthService],
      useFactory: (auth: AuthService) => () => auth.initialiser(),
    },
  ],
};
