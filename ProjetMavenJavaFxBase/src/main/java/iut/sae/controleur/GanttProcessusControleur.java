package iut.sae.controleur;

import iut.sae.modele.Algorithme;
import iut.sae.modele.Allocation;
import iut.sae.modele.EtatApplication;
import iut.sae.modele.Processus;
import iut.sae.modele.ResultatAlgorithme;
import iut.sae.modele.ResultatsSimulation;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.util.StringConverter;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.fx.ChartViewer;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.data.gantt.Task;
import org.jfree.data.gantt.TaskSeries;
import org.jfree.data.gantt.TaskSeriesCollection;
import org.jfree.data.time.SimpleTimePeriod;

/**
 * Controleur de l'onglet "Gantt par processus" (GanttProcessus.fxml).
 *
 * <p>Le diagramme de Gantt est dessine par la librairie JFreeChart :
 * on lui donne les donnees, elle fait le dessin.</p>
 *
 * <ul>
 *   <li>une LIGNE du diagramme = un processus (P1, P2, ...)</li>
 *   <li>une COULEUR = un processeur (CPU1, CPU2, ...)</li>
 *   <li>un BLOC colore = une allocation (une periode d'execution)</li>
 * </ul>
 */
public class GanttProcessusControleur {

    @FXML private BorderPane racine;
    @FXML private ComboBox<Algorithme> cbAlgorithme;
    @FXML private Label lblInfo;

    /** Appelee automatiquement apres le chargement du FXML. */
    @FXML
    private void initialize() {
        // La liste deroulante affiche le nom de l'algorithme
        cbAlgorithme.setConverter(new StringConverter<>() {
            @Override
            public String toString(Algorithme algo) {
                return algo == null ? "" : algo.getLibelle();
            }

            @Override
            public Algorithme fromString(String texte) {
                return null;
            }
        });

        // On redessine quand on change d'algorithme...
        cbAlgorithme.valueProperty().addListener((obs, ancien, nouveau) -> afficherGantt());

        // ... et quand une nouvelle simulation est lancee
        EtatApplication.resultatsProperty().addListener((obs, ancien, nouveau) -> remplirListe(nouveau));
        remplirListe(EtatApplication.getResultats());
    }

    /** Remplit la liste deroulante avec les algorithmes simules. */
    private void remplirListe(ResultatsSimulation resultats) {
        cbAlgorithme.getItems().clear();
        cbAlgorithme.setValue(null);
        if (resultats != null && !resultats.getAlgorithmes().isEmpty()) {
            cbAlgorithme.getItems().addAll(resultats.getAlgorithmes());
            cbAlgorithme.setValue(cbAlgorithme.getItems().get(0));
        }
        afficherGantt();
    }

    /** Construit et affiche le diagramme de Gantt de l'algorithme choisi. */
    private void afficherGantt() {
        ResultatsSimulation resultats = EtatApplication.getResultats();
        Algorithme algo = cbAlgorithme.getValue();
        ResultatAlgorithme resultat = null;
        if (resultats != null && algo != null) {
            resultat = resultats.getResultat(algo);
        }

        if (resultat == null) {
            lblInfo.setText("Aucune simulation disponible.");
            racine.setCenter(null);
            return;
        }

        int dateFin = resultat.getDateFinMax();
        lblInfo.setText(resultats.getProcessus().size() + " processus - fin max : " + dateFin);

        // 1) Les donnees : une "serie" par processeur.
        //    Dans chaque serie, une ligne par processus, avec un bloc par allocation.
        TaskSeriesCollection donnees = new TaskSeriesCollection();
        for (String cpu : resultats.getProcesseurs()) {
            TaskSeries serie = new TaskSeries(cpu);
            for (Processus p : resultats.getProcessus()) {
                // La ligne du processus (vide : seuls les blocs ci-dessous sont dessines).
                // On la cree meme sans bloc pour garder l'ordre P1, P2, P3...
                Task ligne = new Task(p.getId(), new SimpleTimePeriod(0, 0));
                for (Allocation a : resultat.getAllocations()) {
                    if (a.getIdProcessus().equals(p.getId()) && a.getIdProcesseur().equals(cpu)) {
                        ligne.addSubtask(new Task(cpu, new SimpleTimePeriod(a.getDateDebut(), a.getDateFin())));
                    }
                }
                serie.add(ligne);
            }
            donnees.add(serie);
        }

        // 2) Le graphique (la librairie dessine le Gantt toute seule)
        JFreeChart graphique = ChartFactory.createGanttChart(
                algo.getLibelle(), "Processus", "Temps", donnees, true, false, false);

        // 3) L'axe du temps : des entiers de 0 a la fin (au lieu de dates)
        NumberAxis axeTemps = new NumberAxis("Temps");
        axeTemps.setRange(0, Math.max(dateFin, 1));
        axeTemps.setStandardTickUnits(NumberAxis.createIntegerTickUnits());
        ((CategoryPlot) graphique.getPlot()).setRangeAxis(axeTemps);

        // 4) On l'affiche au centre de l'onglet
        racine.setCenter(new ChartViewer(graphique));
    }
}
