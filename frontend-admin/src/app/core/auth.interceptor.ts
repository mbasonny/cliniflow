import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { from, switchMap } from 'rxjs';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

/**
 * Ajoute l'en-tête Authorization uniquement pour les appels vers l'API CliniFlow.
 * Les autres domaines ne reçoivent jamais le jeton, ce qui évite une fuite vers un tiers.
 */
export const authInterceptor: HttpInterceptorFn = (requete, suivant) => {
  if (!requete.url.startsWith(environment.apiUrl)) {
    return suivant(requete);
  }
  const auth = inject(AuthService);
  return from(auth.jeton()).pipe(
    switchMap((jeton) =>
      suivant(requete.clone({ setHeaders: { Authorization: `Bearer ${jeton}` } })),
    ),
  );
};
