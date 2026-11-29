import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState, type ReactNode } from 'react';
import { keycloak } from './keycloak';
import { useLangue } from '../LangueContext';

export interface ValeurAuth {
  /** Retourne un jeton d'accès valide, rafraîchi au besoin. */
  obtenirJeton: () => Promise<string>;
  nom: string;
  patientId: number;
  deconnecter: () => void;
}

const AuthContext = createContext<ValeurAuth | null>(null);

// Lorsque le jeton ne contient pas la claim personnalisée patient_id, on se replie
// sur le patient 1. Ce repli convient à la démonstration, car patient.demo est lié
// au patient 1 dans les données initiales. En production, il faudrait plutôt
// refuser l'accès, puisqu'un mapper Keycloak doit toujours fournir cet attribut.
const PATIENT_ID_PAR_DEFAUT = 1;

export function extrairePatientId(claims: Record<string, unknown> | undefined): number {
  const brut = claims?.['patient_id'];
  const valeur = typeof brut === 'string' ? Number(brut) : brut;
  return typeof valeur === 'number' && Number.isInteger(valeur) && valeur > 0 ? valeur : PATIENT_ID_PAR_DEFAUT;
}

type Etat = { phase: 'chargement' } | { phase: 'pret' } | { phase: 'erreur' };

export function AuthProvider({ children }: { children: ReactNode }) {
  const { t } = useLangue();
  const [etat, setEtat] = useState<Etat>({ phase: 'chargement' });
  // Le mode strict de React exécute les effets deux fois en développement.
  // Ce drapeau garantit une seule initialisation de Keycloak.
  const initialise = useRef(false);

  const initialiser = useCallback(() => {
    setEtat({ phase: 'chargement' });
    keycloak
      .init({
        onLoad: 'login-required',
        pkceMethod: 'S256',
        checkLoginIframe: false,
      })
      .then((authentifie) => {
        if (authentifie) {
          setEtat({ phase: 'pret' });
        } else {
          void keycloak.login();
        }
      })
      .catch(() => {
        initialise.current = false;
        setEtat({ phase: 'erreur' });
      });
  }, []);

  useEffect(() => {
    if (initialise.current) {
      return;
    }
    initialise.current = true;
    initialiser();
  }, [initialiser]);

  const valeur = useMemo<ValeurAuth | null>(() => {
    if (etat.phase !== 'pret') {
      return null;
    }
    const claims = keycloak.tokenParsed as Record<string, unknown> | undefined;
    const nom =
      (typeof claims?.['name'] === 'string' && claims['name']) ||
      (typeof claims?.['preferred_username'] === 'string' && claims['preferred_username']) ||
      '';
    return {
      nom,
      patientId: extrairePatientId(claims),
      obtenirJeton: async () => {
        // Rafraîchit le jeton s'il expire dans moins de 30 secondes.
        await keycloak.updateToken(30);
        return keycloak.token ?? '';
      },
      deconnecter: () => {
        void keycloak.logout({ redirectUri: window.location.origin });
      },
    };
  }, [etat.phase]);

  if (etat.phase === 'erreur') {
    return (
      <main className="mx-auto mt-24 max-w-md rounded-xl bg-white p-8 text-center shadow-sm" role="alert">
        <p className="mb-4 text-red-700">{t('erreurConnexion')}</p>
        <button
          type="button"
          onClick={initialiser}
          className="rounded-lg bg-sky-700 px-4 py-2 font-medium text-white hover:bg-sky-800"
        >
          {t('reessayer')}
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
