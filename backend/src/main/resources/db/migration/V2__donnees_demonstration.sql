-- Données fictives pour la démonstration. Aucune personne réelle.

INSERT INTO patient (nom, prenom, date_naissance, numero_assurance_maladie, courriel, telephone, langue_preferee)
VALUES ('Tremblay', 'Julie', '1985-04-12', 'TREJ85541218', 'julie.tremblay@example.com', '514-555-0101', 'FR'),
       ('Gagnon', 'Marc', '1962-09-03', 'GAGM62090311', 'marc.gagnon@example.com', '418-555-0144', 'FR'),
       ('Roy', 'Emily', '2016-01-25', 'ROYE16512511', 'parent.roy@example.com', '819-555-0177', 'EN'),
       ('Côté', 'Amadou', '1990-07-30', 'COTA90073012', 'amadou.cote@example.com', '450-555-0190', 'FR');

INSERT INTO rendez_vous (patient_id, debut, fin, motif, professionnel, statut)
VALUES (1, '2026-11-03 09:30', '2026-11-03 10:00', 'Suivi de diabète', 'Dre Martin', 'PLANIFIE'),
       (2, '2026-11-03 10:00', '2026-11-03 10:30', 'Renouvellement d''ordonnance', 'Dre Martin', 'CONFIRME'),
       (3, '2026-11-03 13:00', '2026-11-03 13:20', 'Vaccination', 'Inf. Bouchard', 'PLANIFIE');
