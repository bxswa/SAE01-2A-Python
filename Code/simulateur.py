"""
simulateur.py

Simulation de l'ordonnancement : UNE fonction par politique.

    ordonnancer_fifo(...)   FIFO        premier arrive, premier servi
    ordonnancer_rr(...)     Round Robin chacun son tour, 'quantum' instants
    ordonnancer_edf(...)    EDF         date butoir la plus proche d'abord

Chaque fonction se lit de haut en bas, sans appeler d'autre fonction de
simulation. Elle fait avancer le temps instant par instant (t = 0, 1, 2...).
A chaque instant :
  1. les processus soumis a la date t entrent dans la file
     (s'ils arrivent en meme temps : le plus prioritaire d'abord)
  2. (RR) les processus dont le quantum est fini retournent en fin de file
  3. on calcule combien de processeurs l'energie permet d'alimenter
  4. si l'energie a baisse, on met en pause les processus en trop
     (ils retournent en tete de file)
  5. on parcourt la file et on donne un processeur libre a chaque processus
     dont la RAM tient dans la RAM libre (sinon on passe au suivant)
  6. chaque processus en cours avance d'une unite de temps

Les 3 fonctions ne different que sur :
  - l'ordre de la file : arrivee (FIFO, RR) ou date butoir (EDF)
  - RR retire le processeur au bout de 'quantum' instants
"""

from erreurs import ErreurFormat

ALGORITHMES = ("FIFO", "RR", "EDF")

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


def verifier_energie(ressources, energie):
    """Erreur si l'energie ne permet jamais d'allumer un seul processeur."""
    if max(energie.values()) < ressources.energie_par_proc:
        raise ErreurFormat("L'energie disponible ne suffit jamais pour allumer "
                           "un seul processeur : aucun processus ne peut tourner.")


# =========================================================
# FIFO : premier arrive, premier servi
# =========================================================

def ordonnancer_fifo(processus, ressources, energie):
    """Simule FIFO : on sert la file dans l'ordre d'arrivee et un processus
    garde son processeur jusqu'a la fin de son execution."""
    verifier_energie(ressources, energie)
    resultat = Resultat("FIFO")

    # Un processus qui demande plus que la RAM totale ne pourra jamais
    # tourner : on le garde dans les resultats, mais on ne le simule pas.
    a_traiter = []
    for p in processus:
        etat = EtatProcessus(p)
        resultat.etats.append(etat)
        if p.ram_necessaire <= ressources.ram_totale:
            a_traiter.append(etat)

    file = []          # processus prets, en attente d'un processeur
    en_cours = []      # processus qui ont un processeur
    nb_termines = 0
    t = 0

    while nb_termines < len(a_traiter):
        if t > LIMITE_TEMPS:
            raise ErreurFormat("Simulation arretee : plus de %d instants." % LIMITE_TEMPS)

        # ---- 1. Arrivees (le plus prioritaire d'abord) ----
        arrivants = []
        for etat in a_traiter:
            if etat.proc.date_soumission == t:
                arrivants.append(etat)
        arrivants.sort(key=lambda e: (-e.proc.priorite, e.proc.id_processus))
        file = file + arrivants

        # ---- 3. Nombre de processeurs alimentables ----
        energie_t = energie_a(energie, t)
        nb_alimentables = min(ressources.nb_processeurs,
                              energie_t // ressources.energie_par_proc)

        # ---- 4. Pause si l'energie a baisse : on garde les premiers arrives ----
        if len(en_cours) > nb_alimentables:
            a_suspendre = en_cours[nb_alimentables:]
            en_cours = en_cours[:nb_alimentables]
            for etat in a_suspendre:
                etat.cpu = None
            file = a_suspendre + file                 # retour en tete de file

        # ---- 5. On donne les processeurs libres, dans l'ordre de la file ----
        ram_libre = ressources.ram_totale
        for etat in en_cours:
            ram_libre = ram_libre - etat.proc.ram_necessaire

        cpus_libres = []
        for cpu in ressources.processeurs:
            if processus_sur(en_cours, cpu) is None:
                cpus_libres.append(cpu)

        for etat in list(file):
            if len(en_cours) >= nb_alimentables:
                break                                  # plus de CPU alimentable
            if etat.proc.ram_necessaire > ram_libre:
                continue                               # pas assez de RAM : suivant
            # On reprend le meme CPU qu'avant s'il est libre (Gantt plus lisible)
            if etat.dernier_cpu in cpus_libres:
                cpu = etat.dernier_cpu
            else:
                cpu = cpus_libres[0]
            cpus_libres.remove(cpu)
            file.remove(etat)
            etat.cpu = cpu
            en_cours.append(etat)
            ram_libre = ram_libre - etat.proc.ram_necessaire
            if etat.date_debut is None:
                etat.date_debut = t

        # ---- 6. Execution de l'instant t ----
        resultat.energie_dispo.append(energie_t)
        resultat.energie_conso.append(len(en_cours) * ressources.energie_par_proc)
        resultat.nb_cpu_actifs.append(len(en_cours))

        for cpu in ressources.processeurs:            # dans l'ordre des CPU
            etat = processus_sur(en_cours, cpu)
            if etat is None:
                continue
            resultat.trace.append((etat.proc.id_processus, cpu, t))
            etat.restant = etat.restant - 1
            etat.dernier_cpu = cpu
            if etat.restant == 0:                      # termine
                etat.date_fin = t + 1
                etat.cpu = None
                en_cours.remove(etat)
                nb_termines = nb_termines + 1

        t = t + 1

    return resultat


# =========================================================
# Round Robin : chacun son tour, pendant 'quantum' instants
# =========================================================

def ordonnancer_rr(processus, ressources, energie, quantum):
    """Simule Round Robin : on sert la file dans l'ordre d'arrivee, mais un
    processus rend son processeur au bout de 'quantum' instants et retourne
    en fin de file s'il n'a pas fini."""
    if quantum is None or quantum <= 0:
        raise ErreurFormat("RR a besoin d'un quantum > 0")
    verifier_energie(ressources, energie)
    resultat = Resultat("RR")

    a_traiter = []
    for p in processus:
        etat = EtatProcessus(p)
        resultat.etats.append(etat)
        if p.ram_necessaire <= ressources.ram_totale:
            a_traiter.append(etat)

    file = []          # processus prets, en attente d'un processeur
    en_cours = []      # processus qui ont un processeur
    expires = []       # processus dont le quantum vient de finir
    nb_termines = 0
    t = 0

    while nb_termines < len(a_traiter):
        if t > LIMITE_TEMPS:
            raise ErreurFormat("Simulation arretee : plus de %d instants." % LIMITE_TEMPS)

        # ---- 1. Arrivees (le plus prioritaire d'abord) ----
        arrivants = []
        for etat in a_traiter:
            if etat.proc.date_soumission == t:
                arrivants.append(etat)
        arrivants.sort(key=lambda e: (-e.proc.priorite, e.proc.id_processus))
        file = file + arrivants

        # ---- 2. Quantum fini -> fin de file, apres les arrivants ----
        file = file + expires
        expires = []

        # ---- 3. Nombre de processeurs alimentables ----
        energie_t = energie_a(energie, t)
        nb_alimentables = min(ressources.nb_processeurs,
                              energie_t // ressources.energie_par_proc)

        # ---- 4. Pause si l'energie a baisse : on garde les premiers servis ----
        if len(en_cours) > nb_alimentables:
            a_suspendre = en_cours[nb_alimentables:]
            en_cours = en_cours[:nb_alimentables]
            for etat in a_suspendre:
                etat.cpu = None
                etat.quantum_utilise = 0
            file = a_suspendre + file                 # retour en tete de file

        # ---- 5. On donne les processeurs libres, dans l'ordre de la file ----
        ram_libre = ressources.ram_totale
        for etat in en_cours:
            ram_libre = ram_libre - etat.proc.ram_necessaire

        cpus_libres = []
        for cpu in ressources.processeurs:
            if processus_sur(en_cours, cpu) is None:
                cpus_libres.append(cpu)

        for etat in list(file):
            if len(en_cours) >= nb_alimentables:
                break
            if etat.proc.ram_necessaire > ram_libre:
                continue
            if etat.dernier_cpu in cpus_libres:
                cpu = etat.dernier_cpu
            else:
                cpu = cpus_libres[0]
            cpus_libres.remove(cpu)
            file.remove(etat)
            etat.cpu = cpu
            etat.quantum_utilise = 0                   # nouveau quantum
            en_cours.append(etat)
            ram_libre = ram_libre - etat.proc.ram_necessaire
            if etat.date_debut is None:
                etat.date_debut = t

        # ---- 6. Execution de l'instant t ----
        resultat.energie_dispo.append(energie_t)
        resultat.energie_conso.append(len(en_cours) * ressources.energie_par_proc)
        resultat.nb_cpu_actifs.append(len(en_cours))

        for cpu in ressources.processeurs:
            etat = processus_sur(en_cours, cpu)
            if etat is None:
                continue
            resultat.trace.append((etat.proc.id_processus, cpu, t))
            etat.restant = etat.restant - 1
            etat.quantum_utilise = etat.quantum_utilise + 1
            etat.dernier_cpu = cpu
            if etat.restant == 0:                      # termine
                etat.date_fin = t + 1
                etat.cpu = None
                en_cours.remove(etat)
                nb_termines = nb_termines + 1
            elif etat.quantum_utilise >= quantum:      # quantum fini
                etat.cpu = None
                en_cours.remove(etat)
                expires.append(etat)

        t = t + 1

    return resultat


# =========================================================
# EDF : la date butoir la plus proche d'abord
# =========================================================

def ordonnancer_edf(processus, ressources, energie):
    """Simule EDF : on sert d'abord le processus dont la date butoir est la
    plus proche (puis le plus prioritaire). Non preemptif : un processus
    garde son processeur jusqu'a la fin de son execution."""
    verifier_energie(ressources, energie)
    resultat = Resultat("EDF")

    def urgence(etat):
        # Plus petit = plus urgent : date butoir proche, puis priorite haute
        return (etat.proc.date_butoir, -etat.proc.priorite)

    a_traiter = []
    for p in processus:
        etat = EtatProcessus(p)
        resultat.etats.append(etat)
        if p.ram_necessaire <= ressources.ram_totale:
            a_traiter.append(etat)

    file = []          # processus prets, en attente d'un processeur
    en_cours = []      # processus qui ont un processeur
    nb_termines = 0
    t = 0

    while nb_termines < len(a_traiter):
        if t > LIMITE_TEMPS:
            raise ErreurFormat("Simulation arretee : plus de %d instants." % LIMITE_TEMPS)

        # ---- 1. Arrivees (le plus prioritaire d'abord) ----
        arrivants = []
        for etat in a_traiter:
            if etat.proc.date_soumission == t:
                arrivants.append(etat)
        arrivants.sort(key=lambda e: (-e.proc.priorite, e.proc.id_processus))
        file = file + arrivants

        # ---- 3. Nombre de processeurs alimentables ----
        energie_t = energie_a(energie, t)
        nb_alimentables = min(ressources.nb_processeurs,
                              energie_t // ressources.energie_par_proc)

        # ---- 4. Pause si l'energie a baisse : on garde les plus urgents ----
        if len(en_cours) > nb_alimentables:
            ordre = sorted(en_cours, key=urgence)
            a_suspendre = ordre[nb_alimentables:]
            for etat in a_suspendre:
                en_cours.remove(etat)
                etat.cpu = None
            file = a_suspendre + file                 # retour en tete de file

        # ---- 5. On donne les processeurs libres, le plus urgent d'abord ----
        ram_libre = ressources.ram_totale
        for etat in en_cours:
            ram_libre = ram_libre - etat.proc.ram_necessaire

        cpus_libres = []
        for cpu in ressources.processeurs:
            if processus_sur(en_cours, cpu) is None:
                cpus_libres.append(cpu)

        # sorted() est stable : a egalite, l'ordre de la file est conserve.
        for etat in sorted(file, key=urgence):
            if len(en_cours) >= nb_alimentables:
                break
            if etat.proc.ram_necessaire > ram_libre:
                continue
            if etat.dernier_cpu in cpus_libres:
                cpu = etat.dernier_cpu
            else:
                cpu = cpus_libres[0]
            cpus_libres.remove(cpu)
            file.remove(etat)
            etat.cpu = cpu
            en_cours.append(etat)
            ram_libre = ram_libre - etat.proc.ram_necessaire
            if etat.date_debut is None:
                etat.date_debut = t

        # ---- 6. Execution de l'instant t ----
        resultat.energie_dispo.append(energie_t)
        resultat.energie_conso.append(len(en_cours) * ressources.energie_par_proc)
        resultat.nb_cpu_actifs.append(len(en_cours))

        for cpu in ressources.processeurs:
            etat = processus_sur(en_cours, cpu)
            if etat is None:
                continue
            resultat.trace.append((etat.proc.id_processus, cpu, t))
            etat.restant = etat.restant - 1
            etat.dernier_cpu = cpu
            if etat.restant == 0:                      # termine
                etat.date_fin = t + 1
                etat.cpu = None
                en_cours.remove(etat)
                nb_termines = nb_termines + 1

        t = t + 1

    return resultat


# =========================================================
# Choix de la fonction selon config.txt
# =========================================================

def simuler(processus, ressources, energie, algorithme, quantum=None):
    """Lance la fonction de l'algorithme demande ("FIFO", "RR" ou "EDF")."""
    if algorithme == "FIFO":
        return ordonnancer_fifo(processus, ressources, energie)
    if algorithme == "RR":
        return ordonnancer_rr(processus, ressources, energie, quantum)
    if algorithme == "EDF":
        return ordonnancer_edf(processus, ressources, energie)
    raise ErreurFormat("Algorithme inconnu : %s" % algorithme)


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
