import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { AppelsParNiveau, ResultatRapportQuotidien } from './models';

/** Accès aux rapports statistiques de l'API. */
@Injectable({ providedIn: 'root' })
export class RapportService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/api/rapports`;

  /** Répartition des appels par niveau entre deux dates incluses (format AAAA-MM-JJ). */
  appelsParNiveau(debut: string, fin: string): Observable<AppelsParNiveau[]> {
    const params = new HttpParams().set('debut', debut).set('fin', fin);
    return this.http.get<AppelsParNiveau[]>(`${this.url}/appels-par-niveau`, { params });
  }

  /** Exécute le rapport quotidien (Lambda Java orchestrées comme par Step Functions, simulation locale). */
  quotidien(date: string): Observable<ResultatRapportQuotidien> {
    return this.http.post<ResultatRapportQuotidien>(`${this.url}/quotidien`, null, {
      params: new HttpParams().set('date', date),
    });
  }
}
