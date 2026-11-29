import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { RapportMigration } from './models';

/** Import de patients à partir d'un fichier CSV exporté d'Access. */
@Injectable({ providedIn: 'root' })
export class MigrationService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/api/migration/patients`;

  /**
   * Envoie le fichier en multipart/form-data dans le champ « fichier ».
   * On ne fixe pas l'en-tête Content-Type : le navigateur ajoute lui-même la frontière (boundary).
   */
  importerPatients(fichier: File): Observable<RapportMigration> {
    const donnees = new FormData();
    donnees.append('fichier', fichier, fichier.name);
    return this.http.post<RapportMigration>(this.url, donnees);
  }
}
