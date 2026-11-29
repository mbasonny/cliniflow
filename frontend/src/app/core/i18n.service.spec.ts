import { TestBed } from '@angular/core/testing';
import { DICTIONNAIRE } from './i18n';
import { I18nService } from './i18n.service';

describe('I18nService', () => {
  beforeEach(() => localStorage.removeItem('cliniflow.langue'));

  it('bascule entre le français et l’anglais et mémorise le choix', () => {
    const i18n = TestBed.inject(I18nService);
    i18n.changer('fr');
    expect(i18n.t('hero.titre1')).toBe('Du premier appel');
    expect(i18n.locale()).toBe('fr-CA');

    i18n.basculer();
    expect(i18n.langue()).toBe('en');
    expect(i18n.t('hero.titre1')).toBe('From the first call');
    expect(localStorage.getItem('cliniflow.langue')).toBe('en');
  });

  it('propose les mêmes clés dans les deux langues', () => {
    expect(Object.keys(DICTIONNAIRE.en).sort()).toEqual(Object.keys(DICTIONNAIRE.fr).sort());
  });
});
