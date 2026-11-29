import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import type Keycloak from 'keycloak-js';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../environments/environment';
import { ConfigService } from './config.service';
import { decoderJeton, jetonExpire } from './jwt';
import { Role } from './models';

/** Informations minimales sur la personne connectée. */
export interface Utilisateur {
  nomUtilisateur: string;
  nomComplet: string;
  roles: string[];
  patientId: number | null;
}

interface ReponseJeton {
  accessToken: string;
  expiresIn: number;
}

const CLE_STOCKAGE = 'cliniflow.jeton';

/**
 * Authentification. Deux modes, choisis dans /config.json :
 *  - demo : formulaire de connexion, jeton RS256 émis par l'API (POST /api/auth/jeton) ;
 *  - keycloak : flux par code d'autorisation avec PKCE via keycloak-js.
 * Le reste de l'application ne voit que des signaux et une méthode jeton().
 * Le jeton démo est gardé en sessionStorage : il disparaît à la fermeture de l'onglet.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly configService = inject(ConfigService);
  private keycloak?: Keycloak;

  private readonly _jeton = signal<string | null>(null);
  private readonly _utilisateur = signal<Utilisateur | null>(null);

  readonly utilisateur = this._utilisateur.asReadonly();
  readonly connecte = computed(() => this._utilisateur() !== null);
  readonly estPatient = computed(() => this.aRole('PATIENT'));

  get modeKeycloak(): boolean {
    return this.configService.config().authMode === 'keycloak';
  }

  /** Restaure la session au démarrage (sessionStorage ou session Keycloak existante). */
  async initialiser(): Promise<void> {
    if (this.modeKeycloak) {
      await this.initialiserKeycloak();
      return;
    }
    const enregistre = lireStockage();
    if (enregistre && !jetonExpire(decoderJeton(enregistre))) {
      this.ouvrirSession(enregistre);
    } else {
      ecrireStockage(null);
    }
  }

  async connexion(nomUtilisateur: string, motDePasse: string): Promise<Utilisateur> {
    if (this.modeKeycloak) {
      await this.keycloak?.login();
      throw new Error('Redirection vers Keycloak');
    }
    const reponse = await firstValueFrom(
      this.http.post<ReponseJeton>(`${environment.apiUrl}/api/auth/jeton`, { nomUtilisateur, motDePasse }),
    );
    this.ouvrirSession(reponse.accessToken);
    ecrireStockage(reponse.accessToken);
    return this._utilisateur()!;
  }

  /** Jeton valide, ou null si la session est terminée. */
  async jeton(): Promise<string | null> {
    if (this.keycloak) {
      try {
        await this.keycloak.updateToken(30);
        return this.keycloak.token ?? null;
      } catch {
        return null;
      }
    }
    const jeton = this._jeton();
    if (jeton && jetonExpire(decoderJeton(jeton), Date.now(), 0)) {
      this.fermerSession();
      return null;
    }
    return jeton;
  }

  async deconnexion(): Promise<void> {
    this.fermerSession();
    if (this.keycloak) {
      await this.keycloak.logout({ redirectUri: window.location.origin });
      return;
    }
    await this.router.navigateByUrl('/');
  }

  /** Appelé par l'intercepteur sur une réponse 401 : la session n'est plus valable. */
  sessionExpiree(): void {
    this.fermerSession();
    void this.router.navigate(['/connexion'], { queryParams: { expiree: 1 } });
  }

  aRole(role: Role | string): boolean {
    return this._utilisateur()?.roles.includes(role) ?? false;
  }

  aUnDesRoles(roles: readonly string[]): boolean {
    return roles.some((role) => this.aRole(role));
  }

  /** Page d'arrivée après connexion selon le profil. */
  accueil(): string {
    return this.estPatient() ? '/portail' : '/console';
  }

  private ouvrirSession(jeton: string): void {
    const contenu = decoderJeton(jeton);
    const nomUtilisateur = String(contenu?.preferred_username ?? '');
    this._jeton.set(jeton);
    this._utilisateur.set({
      nomUtilisateur,
      nomComplet: String(contenu?.name ?? nomUtilisateur),
      roles: contenu?.realm_access?.roles ?? [],
      patientId: contenu?.patient_id != null ? Number(contenu.patient_id) : null,
    });
  }

  private fermerSession(): void {
    this._jeton.set(null);
    this._utilisateur.set(null);
    ecrireStockage(null);
  }

  private async initialiserKeycloak(): Promise<void> {
    const { url, realm, clientId } = this.configService.config().keycloak;
    const { default: KeycloakJs } = await import('keycloak-js');
    this.keycloak = new KeycloakJs({ url: new URL(url, window.location.origin).toString(), realm, clientId });
    const authentifie = await this.keycloak.init({ onLoad: 'check-sso', pkceMethod: 'S256', checkLoginIframe: false });
    if (authentifie && this.keycloak.token) {
      this.ouvrirSession(this.keycloak.token);
    }
    this.keycloak.onAuthRefreshSuccess = () => this.keycloak?.token && this.ouvrirSession(this.keycloak.token);
  }
}

function lireStockage(): string | null {
  try {
    return sessionStorage.getItem(CLE_STOCKAGE);
  } catch {
    return null;
  }
}

function ecrireStockage(valeur: string | null): void {
  try {
    if (valeur) {
      sessionStorage.setItem(CLE_STOCKAGE, valeur);
    } else {
      sessionStorage.removeItem(CLE_STOCKAGE);
    }
  } catch {
    // Stockage indisponible (navigation privée stricte) : la session reste en mémoire.
  }
}
