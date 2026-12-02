"""
politiques/fifo.py

FIFO : First In, First Out ("premier arrive, premier servi").

PRINCIPE
    On sert les processus dans l'ordre ou ils sont arrives dans la file,
    comme une file d'attente a une caisse de supermarche.

    Un processus qui a un CPU le garde jusqu'a la fin de son execution
    (pas de quantum, pas de date butoir regardee).

POINTS FORTS
    - Tres simple, facile a coder et a expliquer.
    - Equitable : personne ne double personne.

POINTS FAIBLES
    - "Effet de convoi" : un long processus arrive en premier fait attendre
      tous les petits derriere lui.
    - Ne regarde ni la priorite (sauf pour departager une arrivee
      simultanee), ni la date butoir : un processus urgent peut rater sa
      deadline.

DANS NOTRE PROJET
    - Ordre de service = ordre de la file (arrivee).
    - Si l'energie verte baisse, on met en pause le dernier arrive des
      processus en cours.
"""
from politiques.base import Politique


class FIFO(Politique):
    nom = "FIFO"
    nom_complet = "First In, First Out"

    def ordre_de_service(self, file):
        # La file est deja dans l'ordre d'arrivee : on ne change rien.
        return list(file)

    def ordre_de_priorite(self, en_cours):
        # Les premiers arrives sont gardes, les derniers sont mis en pause.
        return list(en_cours)
