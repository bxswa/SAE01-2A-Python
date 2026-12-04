package iut.sae.controleur;

import iut.sae.modele.Algorithme;
import iut.sae.modele.Allocation;
import iut.sae.modele.EtatApplication;
import iut.sae.modele.Processus;
import iut.sae.modele.ResultatAlgorithme;
import iut.sae.modele.ResultatsSimulation;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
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
 * <p>Les Gantt de tous les algorithmes simules (FIFO, Round Robin, EDF)
 * sont affiches en meme temps, les uns sous les autres.</p>
 *
 * <ul>
 *   <li>une LIGNE du diagramme = un processus (P1, P2, ...)</li>
 *   <li>une COULEUR = un processeur (CPU1, CPU2, ...)</li>
 *   <li>un BLOC colore = une allocation (une periode d'execution)</li>
 * </ul>
 */
public class GanttProcessusControleur {

    @FXML private VBox zoneGantt;
    @FXML private Label lblInfo;

    /** Appelee automatiquement apres le chargement du FXML. */
    @FXML
    private void initialize() {
        // On redessine a chaque nouvelle simulation
        EtatApplication.resultatsProperty().addListener((obs, ancien, nouveau) -> afficherGantts());
        afficherGantts();
    }

    /** Construit et affiche un diagramme de Gantt par algorithme simule. */
    private void afficherGantts() {
        zoneGantt.getChildren().clear();

        ResultatsSimulation resultats = EtatApplication.getResultats();
        if (resultats == null || resultats.getAlgorithmes().isEmpty()) {
            lblInfo.setText("Aucune simulation disponible.");
            return;
        }
        lblInfo.setText(resultats.getProcessus().size() + " processus");

        // Meme echelle de temps pour les 3 graphiques, pour pouvoir les comparer
        int dateFinMax = 1;
        for (Algorithme algo : resultats.getAlgorithmes()) {
            ResultatAlgorithme resultat = resultats.getResultat(algo);
            if (resultat != null) {
                dateFinMax = Math.max(dateFinMax, resultat.getDateFinMax());
            }
        }

        for (Algorithme algo : resultats.getAlgorithmes()) {
            ResultatAlgorithme resultat = resultats.getResultat(algo);
            if (resultat == null) {
                continue;
            }
            ChartViewer vue = new ChartViewer(creerGraphique(resultats, algo, resultat, dateFinMax));
            VBox.setVgrow(vue, Priority.ALWAYS);   // les graphiques se partagent la hauteur
            zoneGantt.getChildren().add(vue);
        }
    }

    /** Cree le diagramme de Gantt d'un algorithme. */
    private JFreeChart creerGraphique(ResultatsSimulation resultats, Algorithme algo,
                                      ResultatAlgorithme resultat, int dateFinMax) {
        // 1) Les donnees : une "serie" par processeur.
        //    Dans chaque serie, une ligne par processus, avec un bloc par allocation.
        TaskSeriesCollection donnees = new TaskSeriesCollection();
        for (String cpu : resultats.getProcesseurs()) {
            TaskSeries serie = new TaskSeries(cpu);
            for (Processus p : resultats.getProcessus()) {
                // On cree la ligne meme sans bloc pour garder l'ordre P1, P2, P3...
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
        axeTemps.setRange(0, dateFinMax);
        axeTemps.setStandardTickUnits(NumberAxis.createIntegerTickUnits());
        ((CategoryPlot) graphique.getPlot()).setRangeAxis(axeTemps);

        return graphique;
    }
}