import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { EvaluationTriageRequest, EvaluationTriageResponse } from './models';

/** Accès au moteur de triage de l'API. */
@Injectable({ providedIn: 'root' })
export class TriageService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/api/triage/evaluation`;

  evaluer(demande: EvaluationTriageRequest): Observable<EvaluationTriageResponse> {
    return this.http.post<EvaluationTriageResponse>(this.url, demande);
  }
}
