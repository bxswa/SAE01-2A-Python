# SAE01-2A-Python : simulateur d'ordonnancement

Groupe : Besma Bezzaz, Lilian Francisco, Julien Faucher, Alexis Sudre-Brito

## But

Le programme Python simule l'ordonnancement de processus sur plusieurs processeurs avec trois algorithmes : **FIFO**, **Round Robin** et **EDF**, en respectant la RAM disponible et l'énergie verte disponible.
Il écrit les résultats dans des fichiers CSV, que l'application JavaFX permet de configurer, de lancer et d'afficher pour comparer les algorithmes.

## Lancement

Prérequis : Java 21 et Python 3.

**Application complète (Java + Python)** : depuis le dossier du projet, qui contient le `.jar`, `Code/`, `Inputs/` et `Outputs/` :

```bash
java -jar SAE-Ordonnancement-1.0-shaded.jar
```

Dans l'onglet Configuration, cliquer sur **Enregistrer et lancer** : les résultats s'affichent dans les autres onglets.

**Partie Python seule** :

```bash
python Code/main.py Inputs/Test1/config.txt
python -m unittest discover -s Code/tests
```

Les résultats sont écrits dans `Outputs/Test1`.
## Organisation

- `Code/` : programme Python et tests
- `Inputs/` : fichiers d'entrée des jeux d'essai
- `Outputs/` : résultats des jeux d'essai
- `ProjetMavenJavaFxBase/` : application JavaFX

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
      <ul>
        <li>Lecture des fichiers d'entrée</li>
        <li>Écriture des fichiers de résultats</li>
        <li>Gestion des erreurs</li>
      </ul>
    </td>
    <td>
      <ul>
        <li>Design des interfaces</li>
        <li>Écran de configuration</li>
        <li>Lancement du programme Python</li>
        <li>Lecture des résultats pour les autres écrans</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td><b>Lilian Francisco</b></td>
    <td></td>
    <td>
      <ul>
        <li>Algorithme EDF</li>
      </ul>
    </td>
    <td>
      <ul>
        <li>Design des interfaces</li>
        <li>Diagramme de Gantt par processus</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td><b>Julien Faucher</b></td>
    <td></td>
    <td>
      <ul>
        <li>Algorithme FIFO</li>
      </ul>
    </td>
    <td>
      <ul>
        <li>Design des interfaces</li>
        <li>Affichage des processus</li>
        <li>Comparaison des algorithmes</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td><b>Alexis Sudre-Brito</b></td>
    <td></td>
    <td>
      <ul>
        <li>Algorithme Round Robin</li>
        <li>Moteur de simulation (RAM et énergie)</li>
        <li>Calcul des métriques</li>
        <li>Programme principal et tests</li>
      </ul>
    </td>
    <td>
      <ul>
        <li>Design des interfaces</li>
        <li>Diagramme de Gantt par processeur</li>
      </ul>
    </td>
  </tr>
</table>

## Documentation technique

