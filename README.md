# SAE01-2A-Python : simulateur d'ordonnancement

Groupe : Besma Bezzaz, Lilian Francisco, Julien Faucher, Alexis Sudre-Brito

## But

Le programme simule l'ordonnancement d'un ensemble de processus sur plusieurs
processeurs, avec trois algorithmes : **FIFO**, **Round Robin** et **EDF**.
Il écrit les résultats dans des fichiers CSV, que l'application Java affiche.

Deux contraintes sont respectées à chaque instant :
- **RAM** : la somme des RAM des processus en cours ne dépasse jamais la RAM totale ;
- **énergie verte** : on n'allume que `energie_disponible // energieParProc` processeurs.

## Lancement

On utilise Python 3, sans bibliothèque externe. Les commandes se lancent depuis le dossier du projet :

```bash
python3 Code/main.py Inputs/Test1/config.txt                  # résultats dans Outputs/Test1
python3 Code/main.py Inputs/Test1/config.txt mon/dossier      # dossier de sortie au choix
python3 -m unittest discover -s Code/tests -v                 # 26 tests
```

Le code retour vaut 0 si tout s'est bien passé, et 1 en cas d'erreur (message sur `stderr`).

## Organisation du code

| Fichier | Rôle | Sous-groupe |
|---|---|---|
| `erreurs.py` | les 3 exceptions (lecture, format, écriture) | lecture/écriture |
| `lecture.py` | lecture et vérification des 4 fichiers d'entrée | lecture/écriture |
| `ecriture.py` | écriture des fichiers CSV de sortie | lecture/écriture |
| `simulateur.py` | une fonction par politique : `ordonnancer_fifo`, `ordonnancer_rr`, `ordonnancer_edf` | algorithmes |
| `metriques.py` | calcul des métriques | algorithmes |
| `main.py` | enchaîne lecture → simulation → écriture | tous |
| `tests/test_simulateur.py` | 26 tests unitaires | tous |

## La simulation (simulateur.py)

Chaque politique a sa propre fonction, qui contient toute la simulation et se
lit de haut en bas : `ordonnancer_fifo`, `ordonnancer_rr` et `ordonnancer_edf`.
La fonction `simuler()` appelle la bonne fonction selon l'algorithme demandé
dans `config.txt`.

| | Ordre de parcours de la file | Règle de préemption |
|---|---|---|
| FIFO | ordre d'arrivée | aucune : garde le CPU jusqu'à la fin |
| RR | ordre d'arrivée | retour en fin de file après `quantum` instants |
| EDF | date butoir la plus proche (puis priorité) | aucune : garde le CPU jusqu'à la fin |

Voici ce qui se passe à chaque instant `t` :

1. Les processus soumis à `t` entrent dans la file. S'ils arrivent en même temps, le plus prioritaire passe d'abord.
2. (RR) Les processus dont le quantum est fini retournent en fin de file.
3. On calcule `nb_alimentables = min(nbProcesseurs, energie(t) // energieParProc)`.
4. Si l'énergie a baissé, on met en pause les processus en trop. Ils retournent en tête de file.
5. On parcourt la file et on donne un CPU libre à chaque processus dont la RAM tient dans la RAM libre. Sinon, on passe au suivant.
6. Chaque processus en cours avance d'une unité de temps. S'il a fini, `date_fin = t + 1`.

## Fichiers de sortie

- **global** : `id_processus, date_soumission, date_debut, date_fin, ram_demandee, ram_utilisee`
- **allocations** : `id_processus, date_debut, date_fin, id_processeur`. `date_fin` est exclue : `P1,7,12,CPU1` veut dire que P1 tourne aux instants 7 à 11. Un processus a plusieurs lignes s'il a été interrompu (quantum RR ou manque d'énergie).
- **métriques** : `algorithme, temps_attente_moyen, temps_reponse_moyen, makespan, energie_consommee_totale, energie_disponible_totale, taux_utilisation`
- **métriques d'énergie** (un fichier par algorithme) : `instant, energie_disponible, energie_consommee, nb_cpu_actifs`. Le nom se choisit dans `config.txt` avec les clés `fichier_metriques_energie_FIFO`, `fichier_metriques_energie_RoundRobin` et `fichier_metriques_energie_EDF`. Ces clés sont facultatives : sans elles, le nom est déduit du fichier global (`resultats_fifo_global.csv` → `resultats_fifo_energie.csv`).

| Métrique | Calcul |
|---|---|
| temps de réponse | `date_fin − date_soumission` |
| temps d'attente | `temps de réponse − duree_execution` |
| makespan | date de fin du dernier processus |
| taux d'utilisation | énergie consommée / énergie disponible (sur `[0, makespan[`) |

## Répartition du travail

<table>
  <tr>
    <th>Membre</th>
    <th>Tâches réalisées</th>
    <th>Python</th>
    <th>Java</th>
  </tr>
  <tr>
    <td><b>Besma Bezzaz</b></td>
    <td></td>
    <td>
      <p><b>Sous-groupe : lecture / écriture</b></p>
      <ul>
        <li>Lecture et vérification du fichier <code>config.txt</code> (<code>lecture.py</code>)</li>
        <li>Lecture et vérification de <code>ressources.json</code> (<code>lecture.py</code>)</li>
        <li>Lecture et vérification de <code>processus.csv</code> (<code>lecture.py</code>)</li>
        <li>Lecture et vérification de <code>energie.csv</code> (<code>lecture.py</code>)</li>
        <li>Exceptions de lecture, de format et d'écriture (<code>erreurs.py</code>)</li>
        <li>Écriture des fichiers CSV de sortie : global, allocations, métriques, énergie (<code>ecriture.py</code>)</li>
      </ul>
    </td>
    <td>
      <p><b>Sous-groupe : configuration / lancement</b></p>
      <ul>
        <li>Design des interfaces (maquettes des écrans)</li>
        <li>Mise en place du projet Maven / JavaFX (<code>pom.xml</code>, <code>Main</code>, <code>App</code>)</li>
        <li>Fenêtre principale à onglets (<code>Principale.fxml</code>)</li>
        <li>Classe des constantes et des chemins (<code>Constantes</code>, <code>Chemins</code>)</li>
        <li>Modèle de la configuration (<code>Configuration</code>, <code>Algorithme</code>, <code>ErreurConfiguration</code>)</li>
        <li>Lecture et écriture du <code>config.txt</code> (<code>LecteurConfig</code>, <code>EcrivainConfig</code>)</li>
        <li>Écran de configuration (<code>Configuration.fxml</code>, <code>style.css</code>, <code>ConfigurationControleur</code>)</li>
        <li>Lancement de Python dans un thread séparé (<code>PythonService</code>)</li>
        <li>Lecture des résultats CSV pour les autres écrans (<code>LecteurCSV</code>, <code>LecteurResultats</code>, <code>EtatApplication</code>)</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td><b>Lilian Francisco</b></td>
    <td></td>
    <td>
      <p><b>Sous-groupe : politique EDF</b></p>
      <ul>
        <li>Politique EDF : tri de la file par date butoir puis par priorité, non préemptive (<code>ordonnancer_edf</code>)</li>
        <li>Tests de la politique EDF</li>
      </ul>
    </td>
    <td>
      <p><b>Sous-groupe : Gantt par processus</b></p>
      <ul>
        <li>Design des interfaces (maquettes des écrans)</li>
        <li>Diagramme de Gantt par processus (<code>GanttProcessus.fxml</code>, <code>GanttProcessusControleur</code>)</li>
        <li>Activation des onglets après la première simulation (<code>PrincipaleControleur</code>)</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td><b>Julien Faucher</b></td>
    <td></td>
    <td>
      <p><b>Sous-groupe : politique FIFO</b></p>
      <ul>
        <li>Politique FIFO : ordre d'arrivée, départage par priorité en cas d'arrivée simultanée (<code>ordonnancer_fifo</code>)</li>
        <li>Tests de la politique FIFO</li>
      </ul>
    </td>
    <td>
      <p><b>Sous-groupe : affichages généraux</b></p>
      <ul>
        <li>Design des interfaces (maquettes des écrans)</li>
        <li>Liste des processus et dates d'exécution (<code>Processus.fxml</code>, <code>ProcessusControleur</code>)</li>
        <li>Métriques et graphiques de comparaison (<code>Comparaison.fxml</code>, <code>ComparaisonControleur</code>)</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td><b>Alexis Sudre-Brito</b></td>
    <td></td>
    <td>
      <p><b>Sous-groupe : moteur de simulation, Round Robin, métriques et programme principal</b></p>
      <ul>
        <li>Boucle de simulation instant par instant, reprise dans les 3 fonctions (<code>simulateur.py</code>)</li>
        <li>Politique Round Robin avec quantum (<code>ordonnancer_rr</code>)</li>
        <li>Contrainte de RAM (<code>simulateur.py</code>)</li>
        <li>Contrainte d'énergie verte et mise en pause des processus (<code>simulateur.py</code>)</li>
        <li>Calcul des métriques : temps d'attente, temps de réponse, makespan, énergie, taux d'utilisation (<code>metriques.py</code>)</li>
        <li>Programme principal en ligne de commande (<code>main.py</code>)</li>
        <li>Tests unitaires (<code>tests/test_simulateur.py</code>)</li>
        <li>Jeux d'essai <code>Inputs/Test2</code> et <code>Inputs/Test3</code></li>
        <li>Vérification des résultats à la main sur le Test1</li>
      </ul>
    </td>
    <td>
      <p><b>Sous-groupe : Gantt par processeur</b></p>
      <ul>
        <li>Design des interfaces (maquettes des écrans)</li>
        <li>Diagramme de Gantt par processeur (<code>GanttProcesseurs.fxml</code>, <code>TabGanttProcesseursControleur</code>)</li>
      </ul>
    </td>
  </tr>
</table>

### Liste des tâches réalisées

**Partie Python**

- Lecture et vérification du fichier `config.txt` (`lecture.py`)
- Lecture et vérification de `ressources.json` (`lecture.py`)
- Lecture et vérification de `processus.csv` (`lecture.py`)
- Lecture et vérification de `energie.csv` (`lecture.py`)
- Exceptions de lecture, de format et d'écriture (`erreurs.py`)
- Écriture des fichiers CSV de sortie : global, allocations, métriques, énergie (`ecriture.py`)
- Programme principal en ligne de commande (`main.py`)
- Boucle de simulation instant par instant (`simulateur.py`)
- Politique FIFO (`ordonnancer_fifo` dans `simulateur.py`)
- Politique Round Robin avec quantum (`ordonnancer_rr` dans `simulateur.py`)
- Politique EDF (`ordonnancer_edf` dans `simulateur.py`)
- Contrainte de RAM (`simulateur.py`)
- Contrainte d'énergie verte et mise en pause des processus (`simulateur.py`)
- Calcul des métriques : temps d'attente, temps de réponse, makespan, énergie, taux d'utilisation (`metriques.py`)
- Tests unitaires (`tests/test_simulateur.py`)
- Jeux d'essai `Inputs/Test2` et `Inputs/Test3`
- Vérification des résultats à la main sur le Test1
- Rédaction du README

**Partie Java**

- Maquettes des 5 écrans : configuration, processus, Gantt par processus, Gantt par processeur, comparaison
- Mise en place du projet Maven / JavaFX (`pom.xml`, `Main`, `App`)
- Fenêtre principale à onglets (`Principale.fxml`, `PrincipaleControleur`)
- Classe des constantes et des chemins (`Constantes`, `Chemins`)
- Modèle de la configuration (`Configuration`, `Algorithme`, `ErreurConfiguration`)
- Lecture et écriture du `config.txt` (`LecteurConfig`, `EcrivainConfig`)
- Écran de configuration (`Configuration.fxml`, `ConfigurationControleur`)
- Lancement de Python dans un thread séparé (`PythonService`)
- Lecture des résultats CSV (`LecteurCSV`, `LecteurResultats`, `EtatApplication`)
- Liste des processus et dates d'exécution (`Processus.fxml`, `ProcessusControleur`)
- Diagramme de Gantt par processus (`GanttProcessus.fxml`, `GanttProcessusControleur`)
- Diagramme de Gantt par processeur (`GanttProcesseurs.fxml`, `TabGanttProcesseursControleur`)
- Métriques et graphiques de comparaison (`Comparaison.fxml`, `ComparaisonControleur`)

**Documentation Technique**

Document à rendre le Dimanche 6 décembre pour rappel!
https://docs.google.com/document/d/1h_WLNh24JlxTMbA_HHInaGh7Fn7tVOcw2P4ba-2ALL4/edit?usp=sharing
