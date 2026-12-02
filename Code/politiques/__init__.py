"""
Package politiques : UN fichier par politique d'ordonnancement.

    fifo.py         FIFO        premier arrive, premier servi
    round_robin.py  RR          chacun son tour, 'quantum' instants
    edf.py          EDF         date butoir la plus proche d'abord
    base.py         Politique   les 3 questions que le simulateur pose

Resume des differences :

                | ordre de service        | garde le CPU jusqu'a la fin ?
    ------------+-------------------------+------------------------------
    FIFO        | ordre d'arrivee         | oui
    Round Robin | ordre d'arrivee         | non : rendu apres 'quantum'
    EDF         | date butoir (puis prio) | oui
"""
from erreurs import ErreurFormat
from politiques.base import Politique
from politiques.fifo import FIFO
from politiques.round_robin import RoundRobin
from politiques.edf import EDF

# Les codes acceptes dans config.txt et la classe correspondante.
POLITIQUES = {
    "FIFO": FIFO,
    "RR": RoundRobin,
    "EDF": EDF,
}


def creer_politique(nom, quantum=None):
    """Construit la politique demandee ("FIFO", "RR" ou "EDF")."""
    if nom not in POLITIQUES:
        raise ErreurFormat("Algorithme inconnu : %s" % nom)
    if nom == "RR":
        return RoundRobin(quantum)      # seule politique qui a besoin du quantum
    return POLITIQUES[nom]()
