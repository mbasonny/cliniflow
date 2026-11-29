import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Avis } from './models';

@Injectable({ providedIn: 'root' })
export class AvisService {
  private readonly http = inject(HttpClient);

  lister(rendezVousId?: number): Observable<Avis[]> {
    const params = rendezVousId ? new HttpParams().set('rendezVousId', rendezVousId) : undefined;
    return this.http.get<Avis[]>(`${environment.apiUrl}/api/avis`, { params });
  }
}
