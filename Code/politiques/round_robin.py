"""
politiques/round_robin.py

Round Robin (tourniquet), avec un quantum.

PRINCIPE
    Chacun son tour. Un processus n'a le droit d'utiliser un CPU que
    pendant 'quantum' instants d'affilee. Si apres ca il n'a pas fini, on
    lui retire le CPU et il retourne A LA FIN de la file : le suivant passe.

    Exemple avec quantum = 2 et deux processus P1, P2 de duree 3 :
        P1 P1 | P2 P2 | P1 | P2        (chaque "|" = un changement)

POINTS FORTS
    - Equitable : aucun processus n'est bloque longtemps derriere un gros.
    - Bon temps de reponse : tout le monde demarre vite.

POINTS FAIBLES
    - Beaucoup de changements de processus (dans la vraie vie, ca coute).
    - Si le quantum est trop petit : on ne fait que changer. Trop grand :
      on retombe sur FIFO.
    - Les temps de fin sont souvent plus tardifs qu'avec FIFO pour les
      processus courts-moyens.

DANS NOTRE PROJET
    - L'ordre de service est celui de la file, comme FIFO.
    - Quand le quantum est fini, le simulateur remet le processus en fin de
      file (apres les nouveaux arrivants de cet instant).
    - Une pause pour manque d'energie remet le compteur du quantum a zero.
"""
from erreurs import ErreurFormat
from politiques.base import Politique


class RoundRobin(Politique):
    nom = "RR"
    nom_complet = "Round Robin"

    def __init__(self, quantum):
        if quantum is None or quantum <= 0:
            raise ErreurFormat("RR a besoin d'un quantum > 0")
        self.quantum = quantum

    def ordre_de_service(self, file):
        # Comme FIFO : on suit l'ordre de la file.
        return list(file)

    def ordre_de_priorite(self, en_cours):
        return list(en_cours)

    def doit_rendre_le_processeur(self, etat):
        # Le seul endroit ou RR se distingue de FIFO.
        return etat.quantum_utilise >= self.quantum
