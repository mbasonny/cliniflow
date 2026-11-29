import { HttpErrorResponse } from '@angular/common/http';
import { messageErreur } from './erreur.interceptor';

describe('messageErreur', () => {
  it('privilégie le champ detail du ProblemDetail', () => {
    const erreur = new HttpErrorResponse({
      status: 409,
      error: { title: 'Conflit', status: 409, detail: "Ce numéro d'assurance maladie existe déjà." },
    });
    expect(messageErreur(erreur)).toBe("Ce numéro d'assurance maladie existe déjà.");
  });

  it('signale un serveur injoignable', () => {
    expect(messageErreur(new HttpErrorResponse({ status: 0 }))).toContain('Impossible de joindre');
  });

  it('fournit un message par défaut pour un refus sans corps', () => {
    expect(messageErreur(new HttpErrorResponse({ status: 403 }))).toContain('droits');
  });
});
