import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from './auth.service';
import { jetonFactice } from './jwt.spec';

describe('AuthService (mode démo)', () => {
  let auth: AuthService;
  let http: HttpTestingController;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])] });
    auth = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('ouvre une session à partir du jeton émis par l’API', async () => {
    const exp = Math.floor(Date.now() / 1000) + 3600;
    const promesse = auth.connexion('patient.demo', 'Demo123!');
    const requete = http.expectOne('/api/auth/jeton');
    expect(requete.request.body).toEqual({ nomUtilisateur: 'patient.demo', motDePasse: 'Demo123!' });
    requete.flush({
      accessToken: jetonFactice({ preferred_username: 'patient.demo', name: 'Julie Tremblay', exp, patient_id: 1, realm_access: { roles: ['PATIENT'] } }),
      expiresIn: 3600,
    });

    const utilisateur = await promesse;
    expect(utilisateur.patientId).toBe(1);
    expect(auth.estPatient()).toBeTrue();
    expect(auth.accueil()).toBe('/portail');
    expect(auth.aUnDesRoles(['MEDECIN', 'ADMIN'])).toBeFalse();
    expect(await auth.jeton()).not.toBeNull();
    expect(sessionStorage.getItem('cliniflow.jeton')).not.toBeNull();
  });

  it('ignore un jeton expiré resté dans le stockage de session', async () => {
    sessionStorage.setItem('cliniflow.jeton', jetonFactice({ preferred_username: 'x', exp: 1 }));
    await auth.initialiser();
    expect(auth.connecte()).toBeFalse();
    expect(sessionStorage.getItem('cliniflow.jeton')).toBeNull();
  });
});
