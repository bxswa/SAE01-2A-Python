package iut.sae.controleur;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import iut.sae.modele.Algorithme;
import iut.sae.modele.EtatApplication;
import iut.sae.modele.Metrique;
import iut.sae.modele.PointEnergie;
import iut.sae.modele.ResultatsSimulation;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;

/**
 * Controleur de l'onglet "Comparaison" (vue Comparaison.fxml).
 *
 * <p>Affiche les metriques de chaque algorithme dans un tableau, le meilleur
 * algorithme pour chaque critere et quatre graphiques : les temps (attente,
 * reponse, makespan), l'energie consommee et disponible, le taux
 * d'utilisation de l'energie verte et l'energie au cours du temps.</p>
 *
 * @author Julien Faucher
 */
public class ComparaisonControleur {

    /** Nom du groupe de barres "temps d'attente" dans le graphique des temps. */
    private static final String CAT_ATTENTE = "Temps d'attente moyen";

    /** Nom du groupe de barres "temps de reponse" dans le graphique des temps. */
    private static final String CAT_REPONSE = "Temps de réponse moyen";

    /** Nom du groupe de barres "makespan" dans le graphique des temps. */
    private static final String CAT_MAKESPAN = "Makespan";

    @FXML private Label lblMessage;
    @FXML private TableView<Metrique> tableMetriques;
    @FXML private TableColumn<Metrique, String> colAlgorithme;
    @FXML private TableColumn<Metrique, Double> colAttente;
    @FXML private TableColumn<Metrique, Double> colReponse;
    @FXML private TableColumn<Metrique, Integer> colMakespan;
    @FXML private TableColumn<Metrique, Integer> colConsommee;
    @FXML private TableColumn<Metrique, Integer> colDisponible;
    @FXML private TableColumn<Metrique, Double> colTaux;

    @FXML private VBox vbMeilleurs;
    @FXML private BarChart<String, Number> graphTemps;
    @FXML private LineChart<Number, Number> graphEnergieTemps;
    @FXML private BarChart<String, Number> graphEnergie;
    @FXML private BarChart<String, Number> graphTaux;

    /**
     * Appelee par le FXMLLoader apres le chargement de la vue : relie les
     * colonnes du tableau et s'abonne aux resultats de la simulation. Les
     * graphiques ne sont pas animes, sinon ils sont mal dessines quand on
     * les remplit plusieurs fois.
     */
    @FXML
    private void initialize() {
        colAlgorithme.setCellValueFactory(new PropertyValueFactory<>("nomAlgorithme"));
        configurerColonneDecimale(colAttente, "tempsAttenteMoyen", false);
        configurerColonneDecimale(colReponse, "tempsReponseMoyen", false);
        colMakespan.setCellValueFactory(new PropertyValueFactory<>("makespan"));
        colConsommee.setCellValueFactory(new PropertyValueFactory<>("energieConsommee"));
        colDisponible.setCellValueFactory(new PropertyValueFactory<>("energieDisponible"));
        configurerColonneDecimale(colTaux, "tauxUtilisation", true);

        graphTemps.setAnimated(false);
        graphEnergieTemps.setAnimated(false);
        graphEnergie.setAnimated(false);
        graphTaux.setAnimated(false);

        EtatApplication.resultatsProperty().addListener((obs, ancien, nouveau) -> afficher(nouveau));
        afficher(EtatApplication.getResultats());
    }

    /**
     * Configure une colonne de nombres decimaux, avec 2 chiffres apres la
     * virgule ou en pourcentage.
     *
     * @param colonne    la colonne a configurer
     * @param propriete  le nom de la valeur a afficher (getter sans "get")
     * @param enPourcent true pour afficher 0,3862 sous la forme 38,6 %
     */
    private static void configurerColonneDecimale(TableColumn<Metrique, Double> colonne,
                                                  String propriete, boolean enPourcent) {
        colonne.setCellValueFactory(new PropertyValueFactory<>(propriete));
        colonne.setCellFactory(c -> new TableCell<Metrique, Double>() {
            @Override
            protected void updateItem(Double valeur, boolean vide) {
                super.updateItem(valeur, vide);
                if (vide || valeur == null) {
                    setText(null);
                } else if (enPourcent) {
                    setText(String.format(Locale.FRANCE, "%.1f %%", valeur * 100));
                } else {
                    setText(String.format(Locale.FRANCE, "%.2f", valeur));
                }
            }
        });
    }

    /**
     * Vide puis remplit le tableau, les meilleurs algorithmes et les
     * graphiques.
     *
     * @param resultats les resultats de la derniere simulation (peut etre null)
     */
    private void afficher(ResultatsSimulation resultats) {
        tableMetriques.getItems().clear();
        vbMeilleurs.getChildren().clear();
        graphTemps.getData().clear();
        graphEnergieTemps.getData().clear();
        graphEnergie.getData().clear();
        graphTaux.getData().clear();

        if (resultats == null || resultats.getMetriques().isEmpty()) {
            lblMessage.setText("Aucune métrique : lancez une simulation depuis l'onglet Configuration.");
            return;
        }
        lblMessage.setText("");

        List<Metrique> metriques = resultats.getMetriques();
        tableMetriques.getItems().setAll(metriques);
        remplirMeilleurs(metriques);
        remplirGraphiqueTemps(metriques);
        remplirGraphiqueEnergieTemps(resultats);
        remplirGraphiqueEnergie(metriques);
        remplirGraphiqueTaux(metriques);
    }

    /**
     * Ajoute une ligne "meilleur algorithme" pour chaque critere.
     *
     * @param metriques les metriques de tous les algorithmes
     */
    private void remplirMeilleurs(List<Metrique> metriques) {
        int nombre = metriques.size();
        double[] attentes = new double[nombre];
        double[] reponses = new double[nombre];
        double[] makespans = new double[nombre];
        double[] taux = new double[nombre];
        for (int i = 0; i < nombre; i++) {
            Metrique m = metriques.get(i);
            attentes[i] = m.getTempsAttenteMoyen();
            reponses[i] = m.getTempsReponseMoyen();
            makespans[i] = m.getMakespan();
            taux[i] = m.getTauxUtilisation();
        }

        ajouterMeilleur("Plus petit temps d'attente moyen", metriques, attentes, true);
        ajouterMeilleur("Plus petit temps de réponse moyen", metriques, reponses, true);
        ajouterMeilleur("Plus petit makespan", metriques, makespans, true);
        ajouterMeilleur("Meilleur taux d'utilisation de l'énergie verte", metriques, taux, false);
    }

    /**
     * Ajoute une ligne "critere : algorithme(s)". Si plusieurs algorithmes
     * ont la meilleure valeur, ils sont tous cites.
     *
     * @param critere   le texte du critere
     * @param metriques les metriques de tous les algorithmes
     * @param valeurs   la valeur de chaque algorithme pour ce critere, dans
     *                  le meme ordre que les metriques
     * @param minimiser true si la plus petite valeur est la meilleure,
     *                  false si c'est la plus grande
     */
    private void ajouterMeilleur(String critere, List<Metrique> metriques,
                                 double[] valeurs, boolean minimiser) {
        double meilleure = valeurs[0];
        for (double valeur : valeurs) {
            if (minimiser && valeur < meilleure) {
                meilleure = valeur;
            }
            if (!minimiser && valeur > meilleure) {
                meilleure = valeur;
            }
        }

        List<String> noms = new ArrayList<>();
        for (int i = 0; i < valeurs.length; i++) {
            if (Math.abs(valeurs[i] - meilleure) < 0.000001) {
                noms.add(metriques.get(i).getNomAlgorithme());
            }
        }
        vbMeilleurs.getChildren().add(new Label(critere + " : " + String.join(" / ", noms)));
    }

    /**
     * Graphique des temps : une serie par algorithme, avec trois groupes de
     * barres (attente, reponse, makespan).
     *
     * @param metriques les metriques de tous les algorithmes
     */
    private void remplirGraphiqueTemps(List<Metrique> metriques) {
        for (Metrique m : metriques) {
            XYChart.Series<String, Number> serie = new XYChart.Series<>();
            serie.setName(m.getNomAlgorithme());
            serie.getData().add(new XYChart.Data<>(CAT_ATTENTE, m.getTempsAttenteMoyen()));
            serie.getData().add(new XYChart.Data<>(CAT_REPONSE, m.getTempsReponseMoyen()));
            serie.getData().add(new XYChart.Data<>(CAT_MAKESPAN, m.getMakespan()));
            graphTemps.getData().add(serie);
        }
    }

    /**
     * Graphique de l'energie en fonction du temps : une courbe pour
     * l'energie verte disponible, puis une courbe d'energie consommee par
     * algorithme. Les valeurs viennent des fichiers d'energie de Python (une
     * ligne par instant).
     *
     * @param resultats les resultats de la simulation
     */
    private void remplirGraphiqueEnergieTemps(ResultatsSimulation resultats) {
        List<PointEnergie> plusLongue = new ArrayList<>();
        for (Algorithme algorithme : resultats.getAlgorithmes()) {
            List<PointEnergie> points = resultats.getResultat(algorithme).getEnergie();
            if (points.size() > plusLongue.size()) {
                plusLongue = points;
            }
        }

        XYChart.Series<Number, Number> disponible = new XYChart.Series<>();
        disponible.setName("Énergie disponible");
        for (PointEnergie point : plusLongue) {
            disponible.getData().add(new XYChart.Data<>(point.getInstant(), point.getEnergieDisponible()));
        }
        graphEnergieTemps.getData().add(disponible);

        for (Algorithme algorithme : resultats.getAlgorithmes()) {
            XYChart.Series<Number, Number> consommee = new XYChart.Series<>();
            consommee.setName("Consommée (" + algorithme.getLibelle() + ")");
            for (PointEnergie point : resultats.getResultat(algorithme).getEnergie()) {
                consommee.getData().add(new XYChart.Data<>(point.getInstant(), point.getEnergieConsommee()));
            }
            graphEnergieTemps.getData().add(consommee);
        }
    }

    /**
     * Graphique de l'energie totale : energie consommee et energie
     * disponible pour chaque algorithme.
     *
     * @param metriques les metriques de tous les algorithmes
     */
    private void remplirGraphiqueEnergie(List<Metrique> metriques) {
        XYChart.Series<String, Number> consommee = new XYChart.Series<>();
        consommee.setName("Énergie consommée");
        XYChart.Series<String, Number> disponible = new XYChart.Series<>();
        disponible.setName("Énergie disponible");
        for (Metrique m : metriques) {
            consommee.getData().add(new XYChart.Data<>(m.getNomAlgorithme(), m.getEnergieConsommee()));
            disponible.getData().add(new XYChart.Data<>(m.getNomAlgorithme(), m.getEnergieDisponible()));
        }
        graphEnergie.getData().add(consommee);
        graphEnergie.getData().add(disponible);
    }

    /**
     * Graphique du taux d'utilisation de l'energie verte, en pourcentage.
     *
     * @param metriques les metriques de tous les algorithmes
     */
    private void remplirGraphiqueTaux(List<Metrique> metriques) {
        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        serie.setName("Taux d'utilisation (%)");
        for (Metrique m : metriques) {
            serie.getData().add(new XYChart.Data<>(m.getNomAlgorithme(), m.getTauxUtilisation() * 100));
        }
        graphTaux.getData().add(serie);
    }
}
