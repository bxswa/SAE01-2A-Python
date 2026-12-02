"""
politiques/edf.py

EDF : Earliest Deadline First ("la date butoir la plus proche d'abord").

PRINCIPE
    Parmi les processus qui attendent, on sert celui dont la date butoir
    (deadline) arrive le plus tot. C'est le plus "urgent".

    A date butoir egale, on prend celui qui a la plus grande priorite.

    Comme FIFO, un processus qui a un CPU le garde jusqu'a la fin : EDF est
    ici NON preemptif. Si un processus plus urgent arrive pendant qu'un
    autre tourne, il attend que le CPU se libere.

POINTS FORTS
    - Concu pour respecter les echeances : c'est la politique des systemes
      temps reel.
    - Si un ordonnancement qui respecte toutes les deadlines existe, EDF le
      trouve (dans le cas classique d'un seul processeur preemptif).

POINTS FAIBLES
    - Il faut connaitre la date butoir de chaque processus.
    - En cas de surcharge, EDF peut faire rater beaucoup de deadlines d'un
      coup (les processus deja en retard sont servis en dernier... ou en
      premier, selon leur date).
    - Les processus a deadline lointaine peuvent attendre longtemps.

DANS NOTRE PROJET
    - Ordre de service : tri de la file par (date_butoir, -priorite).
      sorted() est stable : a egalite complete, l'ordre d'arrivee reste.
    - Si l'energie verte baisse, on garde les processus les plus urgents et
      on met en pause les moins urgents.
"""
from politiques.base import Politique


class EDF(Politique):
    nom = "EDF"
    nom_complet = "Earliest Deadline First"

    def ordre_de_service(self, file):
        return sorted(file, key=self._cle_urgence)

    def ordre_de_priorite(self, en_cours):
        # Les plus urgents sont gardes, les moins urgents mis en pause.
        return sorted(en_cours, key=self._cle_urgence)

    @staticmethod
    def _cle_urgence(etat):
        """Plus petit = plus urgent : date butoir proche, puis priorite haute."""
        return (etat.proc.date_butoir, -etat.proc.priorite)
