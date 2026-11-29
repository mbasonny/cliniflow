import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Disponibilite, RendezVous, RendezVousRequest } from './models';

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

  completer(id: number): Observable<RendezVous> {
    return this.http.post<RendezVous>(`${this.url}/${id}/completion`, null);
  }

  /** Pour un patient connecté, l'API ignore le paramètre et renvoie toujours son propre dossier. */
  mesRendezVous(): Observable<RendezVous[]> {
    return this.http.get<RendezVous[]>(this.url);
  }

  disponibilites(date: string, professionnel?: string): Observable<Disponibilite[]> {
    let params = new HttpParams().set('date', date);
    if (professionnel) {
      params = params.set('professionnel', professionnel);
    }
    return this.http.get<Disponibilite[]>(`${this.url}/disponibilites`, { params });
  }
}
