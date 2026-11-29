import type Keycloak from 'keycloak-js';
import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState, type ReactNode } from 'react';
import { ErreurApi, apiAuth, definirGestionnaireNonAutorise } from '../api/client';
import { configuration } from '../config';
import type { CleTraduction } from '../i18n';
import { useLangue } from '../LangueContext';
import { Connexion } from '../pages/Connexion';
import { decoderJeton, jetonExpire, type ContenuJeton } from './jwt';

export interface ValeurAuth {
  /** Retourne un jeton d'accès valide, rafraîchi au besoin. */
  obtenirJeton: () => Promise<string>;
  nom: string;
  patientId: number;
  deconnecter: () => void;
}

// Exporté pour que les tests puissent fournir une session sans passer par la connexion.
export const AuthContext = createContext<ValeurAuth | null>(null);

/**
 * Lit la claim patient_id (nombre ou texte). Sans elle, l'API refuse l'accès au dossier :
 * le portail ne se rabat donc sur aucun dossier par défaut.
 */
export function extrairePatientId(claims: Record<string, unknown> | null | undefined): number | null {
  const brut = claims?.['patient_id'];
  const valeur = typeof brut === 'string' ? Number(brut) : brut;
  return typeof valeur === 'number' && Number.isInteger(valeur) && valeur > 0 ? valeur : null;
}

interface Session {
  jeton: string;
  nom: string;
  patientId: number;
}

/** Session ouverte à partir d'un jeton, ou clé du message d'erreur si le compte n'est pas un patient. */
export function sessionDepuisJeton(jeton: string): Session | CleTraduction {
  const contenu: ContenuJeton | null = decoderJeton(jeton);
  const roles = contenu?.realm_access?.roles ?? [];
  const patientId = extrairePatientId(contenu);
  if (!roles.includes('PATIENT') || patientId === null) {
    return 'erreurPasPatient';
  }
  const nom =
    (typeof contenu?.name === 'string' && contenu.name) ||
    (typeof contenu?.preferred_username === 'string' && contenu.preferred_username) ||
    '';
  return { jeton, nom, patientId };
}

// Le jeton de démonstration reste en sessionStorage : il disparaît à la fermeture de l'onglet.
const CLE_STOCKAGE = 'cliniflow.portail.jeton';

function lireStockage(): string | null {
  try {
    return window.sessionStorage.getItem(CLE_STOCKAGE);
  } catch {
    return null;
  }
}

function ecrireStockage(valeur: string | null): void {
  try {
    if (valeur) {
      window.sessionStorage.setItem(CLE_STOCKAGE, valeur);
    } else {
      window.sessionStorage.removeItem(CLE_STOCKAGE);
    }
  } catch {
    // Stockage indisponible : la session reste en mémoire seulement.
  }
}

/** Session de démonstration encore valable conservée dans l'onglet, s'il y en a une. */
function sessionMemorisee(): Session | null {
  const jeton = lireStockage();
  if (jeton && !jetonExpire(decoderJeton(jeton))) {
    const session = sessionDepuisJeton(jeton);
    if (typeof session !== 'string') {
      return session;
    }
  }
  ecrireStockage(null);
  return null;
}

type Etat =
  | { phase: 'chargement' }
  | { phase: 'connexion'; message?: CleTraduction }
  | { phase: 'pret'; session: Session }
  | { phase: 'erreur' };

/**
 * Deux modes, choisis dans /config.json (voir config.ts) :
 *  - demo : formulaire de connexion, jeton RS256 émis par l'API (POST /api/auth/jeton) ;
 *  - keycloak : flux par code d'autorisation avec PKCE via keycloak-js, chargé à la demande.
 * Le reste de l'application ne voit que useAuth().
 */
export function AuthProvider({ children }: { children: ReactNode }) {
  const { t } = useLangue();
  const modeKeycloak = configuration().authMode === 'keycloak';
  const [etat, setEtat] = useState<Etat>(() => {
    if (modeKeycloak) {
      return { phase: 'chargement' };
    }
    const session = sessionMemorisee();
    return session ? { phase: 'pret', session } : { phase: 'connexion' };
  });
  const keycloak = useRef<Keycloak | null>(null);
  // Le mode strict de React exécute les effets deux fois en développement.
  // Ce drapeau garantit une seule initialisation de Keycloak.
  const initialise = useRef(false);
  // Changer de langue ne doit pas recréer obtenirJeton (ce qui relancerait les chargements).
  const traduction = useRef(t);
  traduction.current = t;

  const fermerSession = useCallback((message?: CleTraduction) => {
    ecrireStockage(null);
    setEtat({ phase: 'connexion', message });
  }, []);

  const initialiserKeycloak = useCallback(async () => {
    setEtat({ phase: 'chargement' });
    try {
      const { url, realm, clientId } = configuration().keycloak;
      const { default: KeycloakJs } = await import('keycloak-js');
      const instance = keycloak.current ?? new KeycloakJs({ url, realm, clientId });
      keycloak.current = instance;
      const authentifie = await instance.init({ onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false });
      if (!authentifie || !instance.token) {
        await instance.login();
        return;
      }
      const session = sessionDepuisJeton(instance.token);
      setEtat(typeof session === 'string' ? { phase: 'connexion', message: session } : { phase: 'pret', session });
    } catch {
      initialise.current = false;
      setEtat({ phase: 'erreur' });
    }
  }, []);

  useEffect(() => {
    if (!modeKeycloak || initialise.current) {
      return;
    }
    initialise.current = true;
    void initialiserKeycloak();
  }, [modeKeycloak, initialiserKeycloak]);

  // Une réponse 401 de l'API met fin à la session.
  useEffect(() => {
    definirGestionnaireNonAutorise(() =>
      modeKeycloak ? void keycloak.current?.login() : fermerSession('sessionExpiree'),
    );
    return () => definirGestionnaireNonAutorise(undefined);
  }, [modeKeycloak, fermerSession]);

  const connecter = useCallback(async (nomUtilisateur: string, motDePasse: string) => {
    try {
      const reponse = await apiAuth.jeton(nomUtilisateur, motDePasse);
      const session = sessionDepuisJeton(reponse.accessToken);
      if (typeof session === 'string') {
        setEtat({ phase: 'connexion', message: session });
        return;
      }
      ecrireStockage(session.jeton);
      setEtat({ phase: 'pret', session });
    } catch (e) {
      const cle: CleTraduction =
        e instanceof ErreurApi && (e.status === 401 || e.status === 400) ? 'erreurIdentifiants' : 'erreurConnexion';
      setEtat({ phase: 'connexion', message: cle });
    }
  }, []);

  const session = etat.phase === 'pret' ? etat.session : null;

  const valeur = useMemo<ValeurAuth | null>(() => {
    if (!session) {
      return null;
    }
    return {
      nom: session.nom,
      patientId: session.patientId,
      obtenirJeton: async () => {
        const instance = keycloak.current;
        if (instance) {
          // Rafraîchit le jeton s'il expire dans moins de 30 secondes.
          await instance.updateToken(30);
          return instance.token ?? '';
        }
        if (jetonExpire(decoderJeton(session.jeton), Date.now(), 0)) {
          fermerSession('sessionExpiree');
          throw new ErreurApi(traduction.current('sessionExpiree'), 401);
        }
        return session.jeton;
      },
      deconnecter: () => {
        const instance = keycloak.current;
        if (instance) {
          void instance.logout({ redirectUri: window.location.origin });
          return;
        }
        fermerSession();
      },
    };
  }, [session, fermerSession]);

  if (etat.phase === 'erreur') {
    return (
      <main className="mx-auto mt-24 max-w-md rounded-xl bg-white p-8 text-center shadow-sm" role="alert">
        <p className="mb-4 text-red-700">{t('erreurConnexion')}</p>
        <button
          type="button"
          onClick={() => void initialiserKeycloak()}
          className="rounded-lg bg-sky-700 px-4 py-2 font-medium text-white hover:bg-sky-800"
        >
          {t('reessayer')}
        </button>
      </main>
    );
  }

  if (etat.phase === 'connexion' && !modeKeycloak) {
    return <Connexion message={etat.message} onConnecter={connecter} />;
  }

  if (etat.phase === 'connexion') {
    // Mode Keycloak avec un compte qui n'est pas un patient : on propose de changer de compte.
    return (
      <main className="mx-auto mt-24 max-w-md rounded-xl bg-white p-8 text-center shadow-sm" role="alert">
        <p className="mb-4 text-rose-800">{etat.message ? t(etat.message) : t('erreurInconnue')}</p>
        <button
          type="button"
          onClick={() => void keycloak.current?.logout({ redirectUri: window.location.origin })}
          className="rounded-lg bg-slate-800 px-4 py-2 font-medium text-white hover:bg-slate-900"
        >
          {t('deconnexion')}
        </button>
      </main>
    );
  }

  if (!valeur) {
    return (
      <main className="mt-24 flex justify-center" role="status" aria-live="polite">
        <p className="text-slate-600">{t('connexionEnCours')}</p>
      </main>
    );
  }

  return <AuthContext.Provider value={valeur}>{children}</AuthContext.Provider>;
}

export function useAuth(): ValeurAuth {
  const valeur = useContext(AuthContext);
  if (!valeur) {
    throw new Error('useAuth doit être utilisé à l’intérieur de AuthProvider.');
  }
  return valeur;
}
