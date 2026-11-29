import { useLangue } from '../LangueContext';
import type { StatutRendezVous } from '../types';

// Chaque statut a sa couleur, mais le libellé texte reste toujours affiché :
// la couleur seule ne doit jamais porter l'information (WCAG 1.4.1).
const styles: Record<StatutRendezVous, string> = {
  PLANIFIE: 'bg-sky-100 text-sky-800 ring-sky-300',
  CONFIRME: 'bg-emerald-100 text-emerald-800 ring-emerald-300',
  ANNULE: 'bg-rose-100 text-rose-800 ring-rose-300',
  COMPLETE: 'bg-slate-200 text-slate-800 ring-slate-300',
};

export function BadgeStatut({ statut }: { statut: StatutRendezVous }) {
  const { t } = useLangue();
  return (
    <span
      data-statut={statut}
      className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-semibold ring-1 ring-inset ${styles[statut]}`}
    >
      {t(`statut${statut}`)}
    </span>
  );
}
