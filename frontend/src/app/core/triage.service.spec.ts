import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../environments/environment';
import { EvaluationTriageRequest, EvaluationTriageResponse } from './models';
import { TriageService } from './triage.service';

describe('TriageService', () => {
  let service: TriageService;
  let http: HttpTestingController;

  const demande: EvaluationTriageRequest = {
    age: 34,
    frequenceCardiaque: 128,
    saturationOxygene: 91,
    temperature: 39.4,
    douleur: 7,
    etatConscience: 'ALERTE',
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(TriageService);
    http = TestBed.inject(HttpTestingController);
  });

  // On vérifie qu'aucune requête inattendue n'est restée en suspens.
  afterEach(() => http.verify());

  it('envoie les signes vitaux en POST et renvoie le niveau calculé', () => {
    const reponse: EvaluationTriageResponse = {
      niveau: 2,
      libelle: 'Très urgent',
      delaiMaximalMinutes: 15,
      strategie: 'ADULTE',
      raisons: ['Saturation en oxygène inférieure à 92 %', 'Tachycardie'],
      orientation: 'URGENCE',
    };
    let resultat: EvaluationTriageResponse | undefined;

    service.evaluer(demande).subscribe((r) => (resultat = r));

    const requete = http.expectOne(`${environment.apiUrl}/api/triage/evaluation`);
    expect(requete.request.method).toBe('POST');
    expect(requete.request.body).toEqual(demande);
    requete.flush(reponse);

    expect(resultat).toEqual(reponse);
  });

  it('propage une erreur ProblemDetail au souscripteur', () => {
    let statut: number | undefined;

    service.evaluer(demande).subscribe({ error: (e: { status: number }) => (statut = e.status) });

    http
      .expectOne(`${environment.apiUrl}/api/triage/evaluation`)
      .flush(
        { title: 'Requête invalide', status: 400, detail: 'La saturation doit être entre 50 et 100.' },
        { status: 400, statusText: 'Bad Request' },
      );

    expect(statut).toBe(400);
  });
});
