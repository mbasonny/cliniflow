# language: fr
# Scénarios rédigés avec l'équipe clinique : ils servent à la fois de spécification et de tests.
Fonctionnalité: Orientation d'un appel selon les signes rapportés
  En tant qu'infirmière de la ligne de consultation téléphonique
  Je veux une proposition de niveau de priorité et d'orientation
  Afin de diriger l'appelant vers le bon service sans délai

  Scénario: Adulte en détresse respiratoire
    Étant donné un appelant de 34 ans
    Et une saturation en oxygène de 89 %
    Et une fréquence cardiaque de 118
    Quand l'infirmière lance l'évaluation
    Alors le niveau proposé est 2
    Et l'orientation proposée est "URGENCE"
    Et la raison "Saturation en oxygène inférieure à 92 %" est affichée

  Scénario: Nourrisson fiévreux
    Étant donné un appelant de 0 ans
    Et une température de 38,4 °C
    Quand l'infirmière lance l'évaluation
    Alors le niveau proposé est 2
    Et la stratégie utilisée est "PEDIATRIQUE"

  Plan du Scénario: Douleur sans autre signe chez l'adulte
    Étant donné un appelant de 45 ans
    Et une douleur de <douleur> sur 10
    Quand l'infirmière lance l'évaluation
    Alors l'orientation proposée est "<orientation>"

    Exemples:
      | douleur | orientation         |
      | 2       | AUTOSOINS           |
      | 5       | CONSULTATION_24_48H |
      | 9       | URGENCE             |
