import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { RendezVous, RendezVousRequest } from './models';

/** Accès à la ressource /api/rendez-vous. */
@Injectable({ providedIn: 'root' })
export class RendezVousService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/api/rendez-vous`;

  /** Rendez-vous d'une journée, la date étant au format AAAA-MM-JJ. */
  duJour(date: string): Observable<RendezVous[]> {
    return this.http.get<RendezVous[]>(this.url, { params: new HttpParams().set('date', date) });
  }

  duPatient(patientId: number): Observable<RendezVous[]> {
    return this.http.get<RendezVous[]>(this.url, {
      params: new HttpParams().set('patientId', patientId),
    });
  }

  creer(rendezVous: RendezVousRequest): Observable<RendezVous> {
    return this.http.post<RendezVous>(this.url, rendezVous);
  }

  /** Confirme le rendez-vous. Le serveur publie alors un événement Kafka. */
  confirmer(id: number): Observable<RendezVous> {
    return this.http.post<RendezVous>(`${this.url}/${id}/confirmation`, null);
  }

  annuler(id: number): Observable<RendezVous> {
    return this.http.post<RendezVous>(`${this.url}/${id}/annulation`, null);
  }
}
