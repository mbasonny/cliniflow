import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { I18nService } from '../core/i18n.service';
import { LandingComponent } from './landing.component';

describe('LandingComponent', () => {
  beforeEach(() =>
    TestBed.configureTestingModule({
      imports: [LandingComponent],
      providers: [provideRouter([]), provideHttpClient()],
    }),
  );

  it('affiche la proposition de valeur, six fonctionnalités et les cinq comptes de démonstration', () => {
    TestBed.inject(I18nService).changer('fr');
    const fixture = TestBed.createComponent(LandingComponent);
    fixture.detectChanges();
    const page: HTMLElement = fixture.nativeElement;

    expect(page.querySelector('h1')?.textContent).toContain('Du premier appel');
    expect(page.querySelectorAll('.fonction').length).toBe(6);
    expect(page.querySelectorAll('.compte').length).toBe(5);
    expect(page.textContent).toContain('Demo123!');
  });

  it('traduit la page en anglais', () => {
    const fixture = TestBed.createComponent(LandingComponent);
    TestBed.inject(I18nService).changer('en');
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).querySelector('h1')?.textContent).toContain('From the first call');
  });
});
