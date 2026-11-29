import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Patient, PatientRequest } from './models';

/** Accès à la ressource /api/patients. */
@Injectable({ providedIn: 'root' })
export class PatientService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/api/patients`;

  rechercher(recherche = ''): Observable<Patient[]> {
    const texte = recherche.trim();
    const params = texte ? new HttpParams().set('recherche', texte) : undefined;
    return this.http.get<Patient[]>(this.url, { params });
  }

  parId(id: number): Observable<Patient> {
    return this.http.get<Patient>(`${this.url}/${id}`);
  }

  creer(patient: PatientRequest): Observable<Patient> {
    return this.http.post<Patient>(this.url, patient);
  }
}
