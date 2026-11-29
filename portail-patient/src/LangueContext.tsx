import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { lireLangueMemorisee, localeParLangue, memoriserLangue, traduire, type CleTraduction, type Langue } from './i18n';

interface ValeurLangue {
  langue: Langue;
  locale: string;
  t: (cle: CleTraduction) => string;
  basculer: () => void;
}

// La valeur par défaut permet de rendre un composant isolé (par exemple dans un test)
// sans fournisseur : l'interface s'affiche alors en français.
const LangueContext = createContext<ValeurLangue>({
  langue: 'fr',
  locale: localeParLangue.fr,
  t: (cle) => traduire('fr', cle),
  basculer: () => undefined,
});

export function LangueProvider({ children }: { children: ReactNode }) {
  const [langue, setLangue] = useState<Langue>(lireLangueMemorisee);

  // L'attribut lang du document aide les lecteurs d'écran à choisir la bonne prononciation.
  useEffect(() => {
    document.documentElement.lang = langue;
  }, [langue]);

  const basculer = useCallback(() => {
    setLangue((actuelle) => {
      const suivante: Langue = actuelle === 'fr' ? 'en' : 'fr';
      memoriserLangue(suivante);
      return suivante;
    });
  }, []);

  const valeur = useMemo<ValeurLangue>(
    () => ({ langue, locale: localeParLangue[langue], t: (cle) => traduire(langue, cle), basculer }),
    [langue, basculer],
  );

  return <LangueContext.Provider value={valeur}>{children}</LangueContext.Provider>;
}

export function useLangue(): ValeurLangue {
  return useContext(LangueContext);
}
