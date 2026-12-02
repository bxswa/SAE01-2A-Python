"""
simulateur.py

Le moteur de simulation, COMMUN aux trois algorithmes.

Ce fichier ne contient aucune regle propre a FIFO, Round Robin ou EDF :
ces regles sont dans le package politiques/ (un fichier par politique).
Le moteur fait avancer le temps et applique les contraintes (RAM, energie,
nombre de processeurs) ; quand il doit decider "qui passe en premier ?", il
demande a la politique.

Deroulement d'un instant t :
  1. les processus soumis a la date t entrent dans la file
     (s'ils arrivent en meme temps : le plus prioritaire d'abord)
  2. (RR) les processus dont le quantum est fini retournent en fin de file
  3. on calcule combien de processeurs l'energie permet d'alimenter
  4. si l'energie a baisse, on met en pause les processus en trop
     (ils retournent en tete de file)
  5. on parcourt la file, dans l'ordre voulu par la politique, et on donne
     un processeur libre a chaque processus dont la RAM tient dans la RAM
     libre (sinon on passe au suivant)
  6. chaque processus en cours avance d'une unite de temps
"""

from erreurs import ErreurFormat
from politiques import POLITIQUES, creer_politique

ALGORITHMES = tuple(POLITIQUES)       # ("FIFO", "RR", "EDF")

# Garde-fou : on arrete si la simulation depasse cette duree.
LIMITE_TEMPS = 100000


# =========================================================
# Etat d'un processus pendant la simulation
# =========================================================

class EtatProcessus:
    def __init__(self, proc):
        self.proc = proc                       # objet Processus (lecture.py)
        self.restant = proc.duree_execution    # temps d'execution qu'il reste
        self.date_debut = None                 # premier instant ou il a tourne
        self.date_fin = None                   # instant ou il a fini
        self.cpu = None                        # processeur actuel
        self.dernier_cpu = None                # dernier processeur utilise
        self.quantum_utilise = 0               # (RR) instants consecutifs sur le CPU


class Resultat:
    """Tout ce que produit la simulation d'un algorithme."""

    def __init__(self, algorithme):
        self.algorithme = algorithme
        self.etats = []           # un EtatProcessus par processus
        self.trace = []           # (id_processus, cpu, t) : qui tourne ou, a chaque instant
        self.energie_dispo = []   # energie disponible a chaque instant
        self.energie_conso = []   # energie consommee a chaque instant
        self.nb_cpu_actifs = []   # nombre de CPU allumes a chaque instant


# =========================================================
# Petites fonctions utiles
# =========================================================

def energie_a(energie, t):
    """Energie disponible a l'instant t.

    energie.csv decrit une journee (instants 0 a 23). Si la simulation dure
    plus longtemps, on recommence au debut du fichier (journee suivante).
    Sans cela, un processus pas fini le soir ne pourrait jamais finir.
    """
    periode = max(energie) + 1
    return energie.get(t % periode, 0)


def processus_sur(en_cours, cpu):
    """Renvoie le processus qui tourne sur ce CPU, ou None."""
    for etat in en_cours:
        if etat.cpu == cpu:
            return etat
    return None


# =========================================================
# Le moteur
# =========================================================

class Simulation:
    """Une simulation complete, avec UNE politique d'ordonnancement."""

    def __init__(self, processus, ressources, energie, politique):
        self.ressources = ressources
        self.energie = energie
        self.politique = politique
        self.resultat = Resultat(politique.nom)

        # Un processus qui demande plus que la RAM totale ne pourra jamais
        # tourner : on le garde dans les resultats, mais on ne le simule pas.
        self.a_traiter = []
        for p in processus:
            etat = EtatProcessus(p)
            self.resultat.etats.append(etat)
            if p.ram_necessaire <= ressources.ram_totale:
                self.a_traiter.append(etat)

        self.file = []         # processus prets, en attente d'un processeur
        self.en_cours = []     # processus qui ont un processeur
        self.expires = []      # (RR) processus dont le quantum vient de finir
        self.nb_termines = 0
        self.t = 0

    # ---------- boucle principale ----------

    def lancer(self):
        while self.nb_termines < len(self.a_traiter):
            if self.t > LIMITE_TEMPS:
                raise ErreurFormat("Simulation arretee : plus de %d instants."
                                   % LIMITE_TEMPS)

            self._faire_entrer_les_arrivants()                          # 1
            self._remettre_les_quantums_finis_dans_la_file()            # 2
            energie_t = energie_a(self.energie, self.t)
            nb_alimentables = min(self.ressources.nb_processeurs,       # 3
                                  energie_t // self.ressources.energie_par_proc)
            self._mettre_en_pause_les_processus_en_trop(nb_alimentables)  # 4
            self._donner_les_processeurs_libres(nb_alimentables)        # 5
            self._executer_un_instant(energie_t)                        # 6

            self.t = self.t + 1
        return self.resultat

    # ---------- les 6 etapes d'un instant ----------

    def _faire_entrer_les_arrivants(self):
        """Etape 1 : les processus soumis a l'instant t entrent dans la file."""
        arrivants = []
        for etat in self.a_traiter:
            if etat.proc.date_soumission == self.t:
                arrivants.append(etat)
        self.file = self.file + self.politique.trier_les_arrivants(arrivants)

    def _remettre_les_quantums_finis_dans_la_file(self):
        """Etape 2 (RR) : fin de file, apres les arrivants de cet instant."""
        self.file = self.file + self.expires
        self.expires = []

    def _mettre_en_pause_les_processus_en_trop(self, nb_alimentables):
        """Etape 4 : si l'energie a baisse, il y a trop de processus en cours.

        La politique dit lesquels sont les plus prioritaires : on garde les
        premiers, on suspend les autres (retour en tete de file).
        """
        if len(self.en_cours) <= nb_alimentables:
            return
        ordre = self.politique.ordre_de_priorite(self.en_cours)
        a_suspendre = ordre[nb_alimentables:]
        for etat in a_suspendre:
            self.en_cours.remove(etat)
            etat.cpu = None
            etat.quantum_utilise = 0
        self.file = a_suspendre + self.file

    def _donner_les_processeurs_libres(self, nb_alimentables):
        """Etape 5 : on sert la file dans l'ordre choisi par la politique."""
        ram_libre = self.ressources.ram_totale
        for etat in self.en_cours:
            ram_libre = ram_libre - etat.proc.ram_necessaire

        cpus_libres = []
        for cpu in self.ressources.processeurs:
            if processus_sur(self.en_cours, cpu) is None:
                cpus_libres.append(cpu)

        for etat in self.politique.ordre_de_service(self.file):
            if len(self.en_cours) >= nb_alimentables:
                break                                  # plus de CPU alimentable
            if etat.proc.ram_necessaire > ram_libre:
                continue                               # pas assez de RAM : suivant
            # On reprend le meme CPU qu'avant s'il est libre (Gantt plus lisible)
            if etat.dernier_cpu in cpus_libres:
                cpu = etat.dernier_cpu
            else:
                cpu = cpus_libres[0]
            cpus_libres.remove(cpu)
            self.file.remove(etat)
            etat.cpu = cpu
            etat.quantum_utilise = 0
            self.en_cours.append(etat)
            ram_libre = ram_libre - etat.proc.ram_necessaire
            if etat.date_debut is None:
                etat.date_debut = self.t

    def _executer_un_instant(self, energie_t):
        """Etape 6 : chaque processus en cours avance d'une unite de temps."""
        r = self.resultat
        r.energie_dispo.append(energie_t)
        r.energie_conso.append(len(self.en_cours) * self.ressources.energie_par_proc)
        r.nb_cpu_actifs.append(len(self.en_cours))

        for cpu in self.ressources.processeurs:        # dans l'ordre des CPU
            etat = processus_sur(self.en_cours, cpu)
            if etat is None:
                continue
            r.trace.append((etat.proc.id_processus, cpu, self.t))
            etat.restant = etat.restant - 1
            etat.quantum_utilise = etat.quantum_utilise + 1
            etat.dernier_cpu = cpu

            if etat.restant == 0:                      # termine
                etat.date_fin = self.t + 1
                etat.cpu = None
                self.en_cours.remove(etat)
                self.nb_termines = self.nb_termines + 1
            elif self.politique.doit_rendre_le_processeur(etat):
                etat.cpu = None                        # ex. quantum fini (RR)
                self.en_cours.remove(etat)
                self.expires.append(etat)


def simuler(processus, ressources, energie, algorithme, quantum=None):
    """Simule un algorithme. Renvoie un objet Resultat.

    processus  : liste de Processus (lire_processus)
    ressources : objet Ressources (lire_ressources)
    energie    : dictionnaire {instant: energie} (lire_energie)
    algorithme : "FIFO", "RR" ou "EDF"
    quantum    : entier > 0, obligatoire pour RR
    """
    politique = creer_politique(algorithme, quantum)   # verifie nom et quantum
    if max(energie.values()) < ressources.energie_par_proc:
        raise ErreurFormat("L'energie disponible ne suffit jamais pour allumer "
                           "un seul processeur : aucun processus ne peut tourner.")
    return Simulation(processus, ressources, energie, politique).lancer()


# Une fonction par politique (pratique pour appeler directement un algorithme).
# Les regles de chaque politique sont dans politiques/fifo.py, round_robin.py, edf.py.

def simuler_fifo(processus, ressources, energie):
    """FIFO : premier arrive, premier servi."""
    return simuler(processus, ressources, energie, "FIFO")


def simuler_rr(processus, ressources, energie, quantum=None):
    """Round Robin : un processus rend le CPU apres 'quantum' instants."""
    return simuler(processus, ressources, energie, "RR", quantum)


def simuler_edf(processus, ressources, energie):
    """EDF : la date butoir la plus proche passe en premier."""
    return simuler(processus, ressources, energie, "EDF")


# =========================================================
# Mise en forme des resultats pour ecriture.py
# =========================================================

def cle_trace(element):
    """Trie la trace par processus puis par instant."""
    return (element[0], element[2])


def lignes_allocations(resultat):
    """Regroupe les instants consecutifs d'un processus sur un meme CPU.

    Exemple : P1 sur CPU1 aux instants 7, 8, 9  ->  P1, debut 7, fin 10, CPU1
    (date_fin exclue).
    """
    lignes = []
    for id_proc, cpu, t in sorted(resultat.trace, key=cle_trace):
        if lignes:
            derniere = lignes[-1]
            if (derniere["id_processus"] == id_proc
                    and derniere["id_processeur"] == cpu
                    and derniere["date_fin"] == t):
                derniere["date_fin"] = t + 1           # on prolonge
                continue
        lignes.append({"id_processus": id_proc, "date_debut": t,
                       "date_fin": t + 1, "id_processeur": cpu})
    return lignes


def lignes_global(resultat):
    """Une ligne par processus. Processus rejete : dates vides, RAM utilisee 0."""
    lignes = []
    for etat in resultat.etats:
        p = etat.proc
        execute = etat.date_fin is not None
        lignes.append({
            "id_processus": p.id_processus,
            "date_soumission": p.date_soumission,
            "date_debut": etat.date_debut if execute else "",
            "date_fin": etat.date_fin if execute else "",
            "ram_demandee": p.ram_necessaire,
            "ram_utilisee": p.ram_necessaire if execute else 0,
        })
    return lignes


def lignes_energie(resultat):
    lignes = []
    for t in range(len(resultat.energie_dispo)):
        lignes.append({"instant": t,
                       "energie_disponible": resultat.energie_dispo[t],
                       "energie_consommee": resultat.energie_conso[t],
                       "nb_cpu_actifs": resultat.nb_cpu_actifs[t]})
    return lignes
