import { useState } from 'react';
import { useAuth } from './auth/AuthProvider';
import { useLangue } from './LangueContext';
import { MesRendezVous } from './pages/MesRendezVous';
import { PrendreRendezVous } from './pages/PrendreRendezVous';

type Ecran = 'liste' | 'creation';

// La navigation se limite à deux écrans : un état local suffit, sans routeur.
export function App() {
  const { nom, deconnecter } = useAuth();
  const { t, basculer } = useLangue();
  const [ecran, setEcran] = useState<Ecran>('liste');

  const classeOnglet = (actif: boolean) =>
    `rounded-lg px-3 py-2 text-sm font-medium ${actif ? 'bg-sky-700 text-white' : 'text-slate-700 hover:bg-slate-200'}`;

  return (
    <div className="min-h-screen">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-3xl flex-wrap items-center justify-between gap-3 px-4 py-4">
          <div>
            <h1 className="text-lg font-bold text-sky-800">{t('titreApplication')}</h1>
            {nom && (
              <p className="text-sm text-slate-600">
                {t('bonjour')}, {nom}
              </p>
            )}
          </div>
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={basculer}
              aria-label={t('basculerLangueAria')}
              className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm hover:bg-slate-100"
            >
              {t('basculerLangue')}
            </button>
            <button
              type="button"
              onClick={deconnecter}
              className="rounded-lg bg-slate-800 px-3 py-1.5 text-sm text-white hover:bg-slate-900"
            >
              {t('deconnexion')}
            </button>
          </div>
        </div>
        <nav aria-label={t('navigation')} className="mx-auto flex max-w-3xl gap-2 px-4 pb-3">
          <button
            type="button"
            aria-current={ecran === 'liste' ? 'page' : undefined}
            onClick={() => setEcran('liste')}
            className={classeOnglet(ecran === 'liste')}
          >
            {t('ongletMesRendezVous')}
          </button>
          <button
            type="button"
            aria-current={ecran === 'creation' ? 'page' : undefined}
            onClick={() => setEcran('creation')}
            className={classeOnglet(ecran === 'creation')}
          >
            {t('ongletPrendreRendezVous')}
          </button>
        </nav>
      </header>
      <main className="mx-auto max-w-3xl px-4 py-6">
        {ecran === 'liste' ? (
          <MesRendezVous onPrendreRendezVous={() => setEcran('creation')} />
        ) : (
          <PrendreRendezVous />
        )}
      </main>
    </div>
  );
}
