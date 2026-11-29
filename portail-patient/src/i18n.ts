// Petit dictionnaire bilingue. Dans un contexte de santé, offrir les soins dans la
// langue préférée du patient réduit les erreurs de compréhension.

export type Langue = 'fr' | 'en';

const fr = {
  titreApplication: 'CliniFlow, portail patient',
  bonjour: 'Bonjour',
  deconnexion: 'Se déconnecter',
  basculerLangue: 'English',
  basculerLangueAria: 'Display the portal in English',
  navigation: 'Navigation principale',
  ongletMesRendezVous: 'Mes rendez-vous',
  ongletPrendreRendezVous: 'Prendre un rendez-vous',
  chargement: 'Chargement en cours…',
  connexionEnCours: 'Connexion sécurisée en cours…',
  erreurConnexion: 'Impossible de joindre le service d’authentification.',
  reessayer: 'Réessayer',
  listeVide: 'Vous n’avez aucun rendez-vous pour le moment.',
  listeVideAction: 'Prendre un premier rendez-vous',
  annuler: 'Annuler',
  annulationEnCours: 'Annulation…',
  confirmerAnnulation: 'Voulez-vous vraiment annuler ce rendez-vous ?',
  rendezVousAnnule: 'Le rendez-vous a été annulé.',
  avec: 'avec',
  motif: 'Motif',
  statut: 'Statut',
  statutPLANIFIE: 'Planifié',
  statutCONFIRME: 'Confirmé',
  statutANNULE: 'Annulé',
  statutCOMPLETE: 'Complété',
  champDate: 'Date',
  champHeure: 'Heure',
  champMotif: 'Motif de la consultation',
  champProfessionnel: 'Professionnel de la santé',
  choisirProfessionnel: 'Choisir un professionnel',
  aideHeure: 'Entre 8 h et 17 h. Le rendez-vous dure 30 minutes.',
  envoyer: 'Demander le rendez-vous',
  envoiEnCours: 'Envoi en cours…',
  rendezVousCree: 'Votre demande de rendez-vous a été enregistrée.',
  erreurDateRequise: 'Veuillez indiquer une date.',
  erreurHeureRequise: 'Veuillez indiquer une heure.',
  erreurDatePassee: 'Le rendez-vous doit être dans le futur.',
  erreurHeureHorsPlage: 'Les rendez-vous ont lieu entre 8 h et 17 h (dernier début à 16 h 30).',
  erreurMotifRequis: 'Veuillez décrire le motif de la consultation.',
  erreurProfessionnelRequis: 'Veuillez choisir un professionnel.',
  erreursFormulaire: 'Le formulaire contient des erreurs. Veuillez les corriger.',
  erreurInconnue: 'Une erreur inattendue est survenue.',
  connexionSousTitre: 'Connectez-vous pour consulter et demander vos rendez-vous.',
  champUtilisateur: 'Nom d’utilisateur',
  champMotDePasse: 'Mot de passe',
  seConnecter: 'Se connecter',
  compteDemo: 'Compte de démonstration :',
  utiliserCompteDemo: 'Remplir avec le compte de démonstration',
  erreurChampsConnexion: 'Veuillez saisir votre nom d’utilisateur et votre mot de passe.',
  erreurIdentifiants: 'Nom d’utilisateur ou mot de passe invalide.',
  erreurPasPatient: 'Ce portail est réservé aux patients. Le personnel utilise la console CliniFlow.',
  sessionExpiree: 'Votre session a expiré. Veuillez vous reconnecter.',
  aVenir: 'À venir',
  historique: 'Historique',
  plagesLibres: 'Plages libres',
  aucunePlage: 'Aucune plage libre ce jour-là pour ce professionnel.',
  aidePlages: 'Choisissez une date et un professionnel pour voir les plages libres.',
  erreurFinDeSemaine: 'La clinique est fermée la fin de semaine.',
};

export type CleTraduction = keyof typeof fr;

const en: Record<CleTraduction, string> = {
  titreApplication: 'CliniFlow patient portal',
  bonjour: 'Hello',
  deconnexion: 'Sign out',
  basculerLangue: 'Français',
  basculerLangueAria: 'Afficher le portail en français',
  navigation: 'Main navigation',
  ongletMesRendezVous: 'My appointments',
  ongletPrendreRendezVous: 'Book an appointment',
  chargement: 'Loading…',
  connexionEnCours: 'Signing you in securely…',
  erreurConnexion: 'Unable to reach the authentication service.',
  reessayer: 'Try again',
  listeVide: 'You have no appointments yet.',
  listeVideAction: 'Book your first appointment',
  annuler: 'Cancel',
  annulationEnCours: 'Cancelling…',
  confirmerAnnulation: 'Do you really want to cancel this appointment?',
  rendezVousAnnule: 'The appointment has been cancelled.',
  avec: 'with',
  motif: 'Reason',
  statut: 'Status',
  statutPLANIFIE: 'Scheduled',
  statutCONFIRME: 'Confirmed',
  statutANNULE: 'Cancelled',
  statutCOMPLETE: 'Completed',
  champDate: 'Date',
  champHeure: 'Time',
  champMotif: 'Reason for the visit',
  champProfessionnel: 'Health professional',
  choisirProfessionnel: 'Choose a professional',
  aideHeure: 'Between 8 a.m. and 5 p.m. Appointments last 30 minutes.',
  envoyer: 'Request appointment',
  envoiEnCours: 'Sending…',
  rendezVousCree: 'Your appointment request has been recorded.',
  erreurDateRequise: 'Please enter a date.',
  erreurHeureRequise: 'Please enter a time.',
  erreurDatePassee: 'The appointment must be in the future.',
  erreurHeureHorsPlage: 'Appointments are between 8 a.m. and 5 p.m. (last start at 4:30 p.m.).',
  erreurMotifRequis: 'Please describe the reason for the visit.',
  erreurProfessionnelRequis: 'Please choose a professional.',
  erreursFormulaire: 'The form contains errors. Please correct them.',
  erreurInconnue: 'An unexpected error occurred.',
  connexionSousTitre: 'Sign in to view and request your appointments.',
  champUtilisateur: 'Username',
  champMotDePasse: 'Password',
  seConnecter: 'Sign in',
  compteDemo: 'Demo account:',
  utiliserCompteDemo: 'Fill in the demo account',
  erreurChampsConnexion: 'Please enter your username and password.',
  erreurIdentifiants: 'Invalid username or password.',
  erreurPasPatient: 'This portal is for patients only. Staff use the CliniFlow console.',
  sessionExpiree: 'Your session has expired. Please sign in again.',
  aVenir: 'Upcoming',
  historique: 'History',
  plagesLibres: 'Available slots',
  aucunePlage: 'No available slot that day for this professional.',
  aidePlages: 'Choose a date and a professional to see the available slots.',
  erreurFinDeSemaine: 'The clinic is closed on weekends.',
};

export const dictionnaires: Record<Langue, Record<CleTraduction, string>> = { fr, en };

// Paramètres régionaux canadiens pour le format des dates et des heures.
export const localeParLangue: Record<Langue, string> = { fr: 'fr-CA', en: 'en-CA' };

const CLE_STOCKAGE = 'cliniflow.langue';

export function traduire(langue: Langue, cle: CleTraduction): string {
  return dictionnaires[langue][cle];
}

// Le stockage local peut être bloqué (navigation privée, politique du navigateur).
// Les accès sont donc protégés pour que l'application fonctionne quand même.
export function lireLangueMemorisee(): Langue {
  try {
    const valeur = window.localStorage.getItem(CLE_STOCKAGE);
    if (valeur === 'fr' || valeur === 'en') {
      return valeur;
    }
  } catch {
    // Le stockage est indisponible : on se replie sur la langue du navigateur.
  }
  if (typeof navigator !== 'undefined' && navigator.language.toLowerCase().startsWith('en')) {
    return 'en';
  }
  return 'fr';
}

export function memoriserLangue(langue: Langue): void {
  try {
    window.localStorage.setItem(CLE_STOCKAGE, langue);
  } catch {
    // Le choix ne sera pas conservé, mais l'interface change quand même de langue.
  }
}
