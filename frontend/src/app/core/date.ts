/**
 * Renvoie la date locale au format AAAA-MM-JJ.
 * On évite toISOString(), qui convertit en UTC et peut décaler la journée le soir.
 */
export function dateLocaleIso(date: Date = new Date()): string {
  const annee = date.getFullYear();
  const mois = String(date.getMonth() + 1).padStart(2, '0');
  const jour = String(date.getDate()).padStart(2, '0');
  return `${annee}-${mois}-${jour}`;
}
