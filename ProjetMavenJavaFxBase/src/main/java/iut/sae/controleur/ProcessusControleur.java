package iut.sae.controleur;

import java.util.ArrayList;
import java.util.List;

import iut.sae.modele.Algorithme;
import iut.sae.modele.EtatApplication;
import iut.sae.modele.LigneProcessus;
import iut.sae.modele.Processus;
import iut.sae.modele.ResultatAlgorithme;
import iut.sae.modele.ResultatsSimulation;
import javafx.collections.FXCollections;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;

/**
 * Controleur de l'onglet "Processus" (vue Processus.fxml).
 *
 * <p>Affiche, pour chaque algorithme de la simulation, un tableau des
 * processus avec leurs caracteristiques, leurs dates de debut et de fin, leur
 * temps d'attente et leur temps de reponse. Les tableaux sont affiches les
 * uns sous les autres. L'ecran ecoute {@link EtatApplication} : il se met a
 * jour apres chaque simulation.</p>
 *
 * @author Julien Faucher
 */
public class ProcessusControleur {

    /** Texte affiche quand une valeur n'existe pas (processus non execute). */
    private static final String TEXTE_VIDE = "—";

    /** Classe CSS des lignes des processus non executes (en rouge). */
    private static final String STYLE_NON_EXECUTE = "ligne-non-executee";

    /** Hauteur d'une ligne d'un tableau, en pixels. */
    private static final double HAUTEUR_LIGNE = 32;

    /** Hauteur de l'en-tete d'un tableau, en pixels. */
    private static final double HAUTEUR_ENTETE = 36;

    @FXML private Label lblMessage;
    @FXML private VBox vbTableaux;

    /**
     * Appelee par le FXMLLoader apres le chargement de la vue : s'abonne aux
     * resultats de la simulation.
     */
    @FXML
    private void initialize() {
        EtatApplication.resultatsProperty().addListener((obs, ancien, nouveau) -> afficher(nouveau));
        afficher(EtatApplication.getResultats());
    }

    /**
     * Vide l'ecran puis cree un tableau par algorithme.
     *
     * @param resultats les resultats de la derniere simulation (peut etre null)
     */
    private void afficher(ResultatsSimulation resultats) {
        vbTableaux.getChildren().clear();

        if (resultats == null) {
            lblMessage.setText("Aucune simulation : lancez-en une depuis l'onglet Configuration.");
            return;
        }
        lblMessage.setText("");

        for (Algorithme algorithme : resultats.getAlgorithmes()) {
            ajouterSection(resultats, algorithme);
        }
    }

    /**
     * Ajoute a l'ecran la section d'un algorithme : son nom, une phrase de
     * resume et son tableau de processus.
     *
     * @param resultats  les resultats de la simulation
     * @param algorithme l'algorithme a afficher
     */
    private void ajouterSection(ResultatsSimulation resultats, Algorithme algorithme) {
        ResultatAlgorithme resultat = resultats.getResultat(algorithme);

        List<LigneProcessus> lignes = new ArrayList<>();
        int executes = 0;
        for (Processus p : resultats.getProcessus()) {
            LigneProcessus ligne;
            if (resultat == null) {
                ligne = new LigneProcessus(p, null);
            } else {
                ligne = new LigneProcessus(p, resultat.getResultat(p.getId()));
            }
            if (ligne.estExecute()) {
                executes++;
            }
            lignes.add(ligne);
        }

        Label titre = new Label(algorithme.getLibelle());
        titre.getStyleClass().add("titre-section");

        Label resume = new Label(creerResume(lignes.size(), executes));
        resume.getStyleClass().add("aide");

        TableView<LigneProcessus> tableau = creerTableau(lignes);

        vbTableaux.getChildren().addAll(titre, resume, tableau);
    }

    /**
     * Ecrit la phrase de resume d'un tableau.
     *
     * @param total    le nombre de processus
     * @param executes le nombre de processus executes
     * @return la phrase, par exemple "3 processus : 3 executes."
     */
    private static String creerResume(int total, int executes) {
        int nonExecutes = total - executes;
        String texte = total + " processus : " + executes + " exécuté(s)";
        if (nonExecutes > 0) {
            texte += ", " + nonExecutes + " jamais exécuté(s) (lignes en rouge : RAM demandée"
                    + " supérieure à la RAM totale)";
        }
        return texte + ".";
    }

    /**
     * Cree un tableau de processus. Les lignes passent par un tri (clic sur
     * un en-tete) avant d'arriver dans le tableau. Les processus non
     * executes sont colores en rouge.
     *
     * @param lignes les lignes a afficher
     * @return le tableau, pret a etre ajoute a l'ecran
     */
    private TableView<LigneProcessus> creerTableau(List<LigneProcessus> lignes) {
        TableView<LigneProcessus> tableau = new TableView<>();

        SortedList<LigneProcessus> lignesTriees =
                new SortedList<>(FXCollections.observableArrayList(lignes));
        lignesTriees.comparatorProperty().bind(tableau.comparatorProperty());
        tableau.setItems(lignesTriees);

        tableau.getColumns().add(creerColonneTexte("Processus", "id", 90));
        tableau.getColumns().add(creerColonneEntier("Soumission", "dateSoumission", 90));
        tableau.getColumns().add(creerColonneEntier("Durée", "dureeExecution", 70));
        tableau.getColumns().add(creerColonneEntier("RAM", "ramNecessaire", 70));
        tableau.getColumns().add(creerColonneEntier("Priorité", "priorite", 70));
        tableau.getColumns().add(creerColonneEntier("Date butoir", "dateButoir", 90));
        tableau.getColumns().add(creerColonneEntier("Début", "dateDebut", 70));
        tableau.getColumns().add(creerColonneEntier("Fin", "dateFin", 70));
        tableau.getColumns().add(creerColonneEntier("Attente", "tempsAttente", 75));
        tableau.getColumns().add(creerColonneEntier("Réponse", "tempsReponse", 80));
        tableau.getColumns().add(creerColonneTexte("Statut", "statut", 120));

        tableau.setRowFactory(t -> new TableRow<LigneProcessus>() {
            @Override
            protected void updateItem(LigneProcessus ligne, boolean vide) {
                super.updateItem(ligne, vide);
                getStyleClass().remove(STYLE_NON_EXECUTE);
                if (!vide && ligne != null && !ligne.estExecute()) {
                    getStyleClass().add(STYLE_NON_EXECUTE);
                }
            }
        });

        double hauteur = HAUTEUR_ENTETE + HAUTEUR_LIGNE * lignes.size() + 2;
        tableau.setFixedCellSize(HAUTEUR_LIGNE);
        tableau.setMinHeight(hauteur);
        tableau.setPrefHeight(hauteur);
        tableau.setMaxHeight(hauteur);
        return tableau;
    }

    /**
     * Cree une colonne de texte.
     *
     * @param titre     le titre de la colonne
     * @param propriete le nom de la valeur a afficher (getter sans "get")
     * @param largeur   la largeur de la colonne
     * @return la colonne
     */
    private static TableColumn<LigneProcessus, String> creerColonneTexte(String titre,
                                                                         String propriete,
                                                                         double largeur) {
        TableColumn<LigneProcessus, String> colonne = new TableColumn<>(titre);
        colonne.setCellValueFactory(new PropertyValueFactory<>(propriete));
        colonne.setPrefWidth(largeur);
        return colonne;
    }

    /**
     * Cree une colonne d'entiers. Une valeur null (processus non execute)
     * est affichee par un tiret.
     *
     * @param titre     le titre de la colonne
     * @param propriete le nom de la valeur a afficher (getter sans "get")
     * @param largeur   la largeur de la colonne
     * @return la colonne
     */
    private static TableColumn<LigneProcessus, Integer> creerColonneEntier(String titre,
                                                                           String propriete,
                                                                           double largeur) {
        TableColumn<LigneProcessus, Integer> colonne = new TableColumn<>(titre);
        colonne.setCellValueFactory(new PropertyValueFactory<>(propriete));
        colonne.setPrefWidth(largeur);
        colonne.setCellFactory(c -> new TableCell<LigneProcessus, Integer>() {
            @Override
            protected void updateItem(Integer valeur, boolean vide) {
                super.updateItem(valeur, vide);
                if (vide) {
                    setText(null);
                } else if (valeur == null) {
                    setText(TEXTE_VIDE);
                } else {
                    setText(valeur.toString());
                }
            }
        });
        return colonne;
    }
}
