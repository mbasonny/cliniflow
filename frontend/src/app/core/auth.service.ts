import { Injectable, computed, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { environment } from '../../environments/environment';
import { Role } from './models';

/** Informations minimales sur la personne connectée. */
export interface Utilisateur {
  nomUtilisateur: string;
  nomComplet: string;
  roles: string[];
}

/**
 * Service d'authentification basé sur keycloak-js.
 * Il encapsule l'adaptateur Keycloak pour que le reste de l'application ne dépende que de signaux et de promesses.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly keycloak = new Keycloak({
    url: environment.keycloak.url,
    realm: environment.keycloak.realm,
    clientId: environment.keycloak.clientId,
  });

  private readonly _utilisateur = signal<Utilisateur | null>(null);

  /** Personne connectée, ou null tant que l'initialisation n'est pas terminée. */
  readonly utilisateur = this._utilisateur.asReadonly();

  /** Indique si une session est ouverte. */
  readonly connecte = computed(() => this._utilisateur() !== null);

  /**
   * Initialise Keycloak au démarrage. Le mode login-required redirige vers la page de connexion
   * si aucune session n'existe, et PKCE protège l'échange du code d'autorisation.
   */
  async initialiser(): Promise<void> {
    const authentifie = await this.keycloak.init({
      onLoad: 'login-required',
      pkceMethod: 'S256',
      checkLoginIframe: false,
    });
    if (authentifie) {
      this.mettreAJourUtilisateur();
    }
    // Lorsque le jeton expire, on tente un rafraîchissement silencieux.
    this.keycloak.onTokenExpired = () => {
      this.keycloak.updateToken(30).catch(() => this.keycloak.login());
    };
  }

  /**
   * Renvoie un jeton d'accès valide pour au moins trente secondes.
   * Si le rafraîchissement échoue, la session est considérée comme terminée et on renvoie vers la connexion.
   */
  async jeton(): Promise<string> {
    try {
      await this.keycloak.updateToken(30);
    } catch {
      await this.keycloak.login();
      throw new Error('Session expirée');
    }
    if (!this.keycloak.token) {
      throw new Error('Aucun jeton disponible');
    }
    return this.keycloak.token;
  }

  /** Ferme la session Keycloak et revient à l'accueil de l'application. */
  deconnexion(): Promise<void> {
    return this.keycloak.logout({ redirectUri: window.location.origin });
  }

  /** Vérifie si la personne connectée possède un rôle de royaume. */
  aRole(role: Role | string): boolean {
    return this._utilisateur()?.roles.includes(role) ?? false;
  }

  /** Vérifie si la personne connectée possède au moins un des rôles donnés. */
  aUnDesRoles(roles: readonly string[]): boolean {
    return roles.some((role) => this.aRole(role));
  }

  private mettreAJourUtilisateur(): void {
    const profil = this.keycloak.tokenParsed;
    const nomUtilisateur = String(profil?.['preferred_username'] ?? '');
    const nomComplet = String(profil?.['name'] ?? nomUtilisateur);
    this._utilisateur.set({
      nomUtilisateur,
      nomComplet,
      roles: profil?.realm_access?.roles ?? [],
    });
  }
}
