import { estRequeteApi } from './auth.interceptor';

describe('estRequeteApi', () => {
  it("joint le jeton aux appels de l'API et du point FHIR", () => {
    expect(estRequeteApi('/api/patients')).toBeTrue();
    expect(estRequeteApi('/fhir/Patient/1')).toBeTrue();
  });

  it("n'envoie jamais le jeton à un autre domaine ni aux points d'authentification", () => {
    expect(estRequeteApi('https://exemple.org/api/patients')).toBeFalse();
    expect(estRequeteApi('/config.json')).toBeFalse();
    expect(estRequeteApi('/api/auth/jeton')).toBeFalse();
  });
});
