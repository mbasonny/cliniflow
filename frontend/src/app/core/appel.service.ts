import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Appel, AppelRequest } from './models';

/** Accès à la ressource /api/appels (consultation téléphonique). */
@Injectable({ providedIn: 'root' })
export class AppelService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/api/appels`;

  /** Consigne un appel. Le serveur calcule le niveau et l'orientation. */
  consigner(appel: AppelRequest): Observable<Appel> {
    return this.http.post<Appel>(this.url, appel);
  }

  /** Appels reçus pendant une journée, la date étant au format AAAA-MM-JJ. */
  duJour(date: string): Observable<Appel[]> {
    return this.http.get<Appel[]>(this.url, { params: new HttpParams().set('date', date) });
  }
}
