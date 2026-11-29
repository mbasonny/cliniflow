import { extrairePatientId } from './AuthProvider';

describe('extrairePatientId', () => {
  it('lit la claim patient_id, en nombre ou en texte', () => {
    expect(extrairePatientId({ patient_id: 42 })).toBe(42);
    expect(extrairePatientId({ patient_id: '7' })).toBe(7);
  });

  it('se replie sur le patient 1 si la claim est absente ou invalide', () => {
    expect(extrairePatientId(undefined)).toBe(1);
    expect(extrairePatientId({ patient_id: 'abc' })).toBe(1);
  });
});
