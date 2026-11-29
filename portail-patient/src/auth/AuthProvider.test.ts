import { extrairePatientId, sessionDepuisJeton } from './AuthProvider';
import { CLAIMS_PATIENT, jetonFactice } from '../test/utilitaires';

describe('extrairePatientId', () => {
  it('lit la claim patient_id, en nombre ou en texte', () => {
    expect(extrairePatientId({ patient_id: 42 })).toBe(42);
    expect(extrairePatientId({ patient_id: '7' })).toBe(7);
  });

  it('ne se rabat sur aucun dossier si la claim est absente ou invalide', () => {
    expect(extrairePatientId(undefined)).toBeNull();
    expect(extrairePatientId({ patient_id: 'abc' })).toBeNull();
    expect(extrairePatientId({ patient_id: 0 })).toBeNull();
  });
});

describe('sessionDepuisJeton', () => {
  it('ouvre une session pour un patient, avec son nom et son dossier', () => {
    const jeton = jetonFactice(CLAIMS_PATIENT);
    expect(sessionDepuisJeton(jeton)).toEqual({ jeton, nom: 'Julie Tremblay', patientId: 1 });
  });

  it('refuse un compte du personnel, qui n’a ni rôle PATIENT ni dossier', () => {
    const jeton = jetonFactice({ preferred_username: 'medecin.demo', realm_access: { roles: ['MEDECIN'] } });
    expect(sessionDepuisJeton(jeton)).toBe('erreurPasPatient');
  });
});
