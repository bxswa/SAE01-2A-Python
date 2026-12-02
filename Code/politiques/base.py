"""
politiques/base.py

Ce qu'est une "politique d'ordonnancement" dans notre projet.

Le simulateur (simulateur.py) sait faire avancer le temps, gerer la RAM et
l'energie verte. Mais il ne decide PAS lui-meme "qui passe en premier" :
il pose la question a la politique. Chaque politique repond a 3 questions :

  1. Dans quel ordre je parcours la file d'attente pour donner les
     processeurs libres ?                             -> ordre_de_service()
  2. Si l'energie baisse et qu'il faut mettre des processus en pause,
     lesquels je garde ?                              -> ordre_de_priorite()
  3. Est-ce que ce processus doit rendre le processeur maintenant
     (quantum epuise) ?                               -> doit_rendre_le_processeur()

Ajouter un nouvel algorithme = creer une nouvelle classe qui repond a ces
3 questions, sans toucher au simulateur.
"""


class Politique:
    """Classe de base : les trois vraies politiques en heritent."""

    nom = "?"            # code utilise dans config.txt ("FIFO", "RR", "EDF")
    nom_complet = "?"    # nom lisible, pour l'affichage

    # ---------------------------------------------------------
    # Commun a TOUTES les politiques
    # ---------------------------------------------------------

    def trier_les_arrivants(self, arrivants):
        """Ordre d'entree dans la file quand plusieurs processus arrivent
        a la meme date : priorite la plus grande d'abord, puis identifiant.

        C'est la meme regle pour les 3 algorithmes (le sujet l'impose).
        """
        return sorted(arrivants, key=self._cle_arrivee)

    @staticmethod
    def _cle_arrivee(etat):
        return (-etat.proc.priorite, etat.proc.id_processus)

    # ---------------------------------------------------------
    # Specifique a chaque politique (a redefinir)
    # ---------------------------------------------------------

    def ordre_de_service(self, file):
        """Renvoie une COPIE de la file, dans l'ordre ou on va servir les
        processus. Le premier de la liste est le premier a recevoir un CPU."""
        raise NotImplementedError

    def ordre_de_priorite(self, en_cours):
        """Renvoie les processus en cours, du plus prioritaire au moins
        prioritaire. En cas de manque d'energie, on garde les premiers et on
        met en pause les derniers."""
        raise NotImplementedError

    def doit_rendre_le_processeur(self, etat):
        """Vrai si le processus doit lacher son CPU alors qu'il n'a pas fini.
        Par defaut non : un processus garde son CPU jusqu'a la fin."""
        return False
