import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, shareReplay } from 'rxjs';
import { environment } from '../../environments/environment';
import { Clinique, TableauDeBord } from './models';

@Injectable({ providedIn: 'root' })
export class CliniqueService {
  private readonly http = inject(HttpClient);

  /** Les paramètres de la clinique changent rarement : une seule requête par session. */
  readonly clinique$: Observable<Clinique> = this.http
    .get<Clinique>(`${environment.apiUrl}/api/clinique`)
    .pipe(shareReplay({ bufferSize: 1, refCount: false }));

  tableauDeBord(): Observable<TableauDeBord> {
    return this.http.get<TableauDeBord>(`${environment.apiUrl}/api/tableau-de-bord`);
  }
}
