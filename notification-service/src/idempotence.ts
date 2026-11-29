/**
 * Registre des événements déjà traités, pour respecter l'idempotence.
 * Kafka garantit une livraison « au moins une fois » : après un rééquilibrage du groupe ou un
 * redémarrage avant la validation du décalage, le même événement peut être relu.
 * Sans ce registre, le patient recevrait deux fois la même confirmation.
 */
export interface RegistreIdempotence {
  dejaTraite(evenementId: string): boolean;
  marquerTraite(evenementId: string): void;
}

/**
 * Implémentation en mémoire, suffisante pour la démonstration.
 * Elle se vide à chaque redémarrage et n'est pas partagée entre plusieurs répliques.
 * En production, on utiliserait Redis (SET avec NX et une expiration) ou une table
 * avec une contrainte d'unicité sur evenementId, partagée par toutes les répliques.
 * La taille est bornée pour éviter une fuite de mémoire : les plus anciens identifiants sont retirés.
 */
export class RegistreIdempotenceMemoire implements RegistreIdempotence {
  private readonly identifiants = new Set<string>();

  constructor(private readonly tailleMaximale = 10_000) {}

  dejaTraite(evenementId: string): boolean {
    return this.identifiants.has(evenementId);
  }

  marquerTraite(evenementId: string): void {
    this.identifiants.add(evenementId);
    if (this.identifiants.size > this.tailleMaximale) {
      // Un Set conserve l'ordre d'insertion : la première valeur est la plus ancienne.
      const plusAncien = this.identifiants.values().next().value;
      if (plusAncien !== undefined) {
        this.identifiants.delete(plusAncien);
      }
    }
  }

  get taille(): number {
    return this.identifiants.size;
  }
}
