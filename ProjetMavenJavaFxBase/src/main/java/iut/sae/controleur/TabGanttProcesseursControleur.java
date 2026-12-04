package iut.sae.controleur;

import java.net.URL;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.fx.ChartViewer;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.renderer.category.CategoryItemRenderer;
import org.jfree.data.gantt.Task;
import org.jfree.data.gantt.TaskSeries;
import org.jfree.data.gantt.TaskSeriesCollection;
import org.jfree.data.time.SimpleTimePeriod;

import iut.sae.modele.Algorithme;
import iut.sae.modele.Allocation;
import iut.sae.modele.EtatApplication;
import iut.sae.modele.Metrique;
import iut.sae.modele.Processus;
import iut.sae.modele.ResultatAlgorithme;
import iut.sae.modele.ResultatsSimulation;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import java.awt.Color;
/**
 * TabGanttProcesseursControleur
 * 
 * @Author Alexis Sudre Brito
 * Controleur de la page qui genere les diagrammes de "Gantt"
 * Pour chaque allocation de chaque algorithme
 * Se structure avec l'ensemble des processeurs disponibles
 * 
 * @Version 2.0
 */
public class TabGanttProcesseursControleur implements Initializable {

    //Liste des couleurs associees aux processus
    //10 au total
    private static final List<String> PALETTE_COULEURS = List.of(
            "#4E79A7", "#F28E2B", "#E15759", "#76B7B2",
            "#59A14F", "#EDC948", "#B07AA1", "#FF9DA7",
            "#9C755F", "#BAB0AC"
    );

    //Longueur de la colonne contenant le nom des processeurs
    //Longueur d'une case normale
    private static final double LARGEUR_CASE = 32.0;
    private static final double ECART_VERTICAL_LIGNES = 6.0;
    private static final double HAUTEUR_BARRE_TEMPS = 20.0;

    //Resultats de la derniere simulation
    private ResultatsSimulation resultatsLancement;
    private final Map<String, String> couleursParProcessus = new LinkedHashMap<>();
    private final Map<String, Processus> processusParId = new LinkedHashMap<>();

    private final FlowPane zoneLegende = new FlowPane();

    @FXML
    private ScrollPane scrollPaneRacine;

    @FXML
    private VBox boiteConteneurElements;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        this.scrollPaneRacine.setFitToWidth(true);
        this.scrollPaneRacine.setFitToHeight(true);
        this.scrollPaneRacine.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        this.boiteConteneurElements.setMaxWidth(Double.MAX_VALUE);
        this.boiteConteneurElements.setFillWidth(true);

        EtatApplication.resultatsProperty().addListener((obs, ancien, nouveau) ->
                lancerAffichageParProcesseurs(nouveau));
        lancerAffichageParProcesseurs(EtatApplication.getResultats());
    }

    /**
     * Fonction "principale" de la classe
     * @param resultats resultats de la derniere simulation
     */
    public void lancerAffichageParProcesseurs(ResultatsSimulation resultats) {
        this.resultatsLancement = resultats;

        this.boiteConteneurElements.getChildren().clear();
        zoneLegende.getChildren().clear();
        couleursParProcessus.clear();
        processusParId.clear();

        if (resultats == null || resultats.getAlgorithmes().isEmpty()) {
            afficherEtatVide();
        }
        else{
            Label lblTitrePage = new Label("Dernieres relevés de l'application");
            lblTitrePage.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #140d0d;");
            lblTitrePage.setPadding(new Insets(12, 14, 4, 14));
            lblTitrePage.setAlignment(Pos.TOP_CENTER);

            this.boiteConteneurElements.getChildren().add(lblTitrePage);

            //Association de chaque processus a une couleur
            associationProcessusCouleurs();
            //Affichage de tous les diagrammes
            afficherDiagrammes();
            //Affichage de la legende a la fin
            afficherLegende();
        }
    }

    /**
     * Affiche l'hypothetique etat vide
     */
    private void afficherEtatVide() {
        Label lblEtatVide = new Label("Aucun résultat n'a été obtenu...");

        lblEtatVide.setMaxWidth(Double.MAX_VALUE);
        lblEtatVide.setAlignment(Pos.CENTER);
        VBox.setVgrow(lblEtatVide, Priority.ALWAYS);

        this.boiteConteneurElements.getChildren().add(lblEtatVide);
    }

    /**
     * Association entre les processus et leurs couleurs
     */
    private void associationProcessusCouleurs() {
        int index = 0;

        if (this.resultatsLancement.getProcessus() != null) {
            for (Processus p : this.resultatsLancement.getProcessus()) {
                processusParId.put(p.getId(), p);
                if (!couleursParProcessus.containsKey(p.getId())) {
                    couleursParProcessus.put(p.getId(), PALETTE_COULEURS.get(index % PALETTE_COULEURS.size()));
                    index++;
                }
            }
        }
        for (Algorithme algo : this.resultatsLancement.getAlgorithmes()) {
            ResultatAlgorithme r = this.resultatsLancement.getResultat(algo);
            if (r == null) {
                continue;
            }
            for (Allocation alloc : r.getAllocations()) {
                String idProc = alloc.getIdProcessus();
                if (!couleursParProcessus.containsKey(idProc)) {
                    //Si plus de 10 processus, on repette la palette de couleur depuis le debut
                    couleursParProcessus.put(idProc, PALETTE_COULEURS.get(index % PALETTE_COULEURS.size()));
                    index++;
                }
            }
        }
    }

    /**
     * Construit et affiches les diagrammes
     * dans la VBox principale
     */
    private void afficherDiagrammes() {
        List<String> processeurs = this.resultatsLancement.getProcesseurs();
        int nbProcs = processeurs.size();

        int nbLignesRef = Math.max(nbProcs, 2);
        double hauteurDeuxLignes = (nbLignesRef * LARGEUR_CASE)
                + (Math.max(0, nbLignesRef - 1) * ECART_VERTICAL_LIGNES);
        double hauteurGraphique = Math.max(240.0, HAUTEUR_BARRE_TEMPS + hauteurDeuxLignes + 150.0);

        for (Algorithme algo : this.resultatsLancement.getAlgorithmes()) {
            ResultatAlgorithme resultatAlgo = this.resultatsLancement.getResultat(algo);
            if (resultatAlgo == null) {
                continue;
            }

            //Nous commencons par rechercher l'etape de temps la plus grande de tout l'ordonnancement
            int makespanAlgo = retrouverNombrePas(algo, resultatAlgo);

            TaskSeriesCollection gantt = new TaskSeriesCollection();
            List<String> idsProcessus = new ArrayList<>(couleursParProcessus.keySet());

            for (String idProc : idsProcessus) {
                //Chaque serie aura une "ligne" de donnees
                TaskSeries serie = new TaskSeries(idProc);

                for (String idProcess : processeurs) {
                    long minDebut = Long.MAX_VALUE;
                    long maxFin = Long.MIN_VALUE;
                    List<Task> sousTaches = new ArrayList<>();

                    for (Allocation a : resultatAlgo.getAllocations()) {
                        //SI l'allocation correspond, notation de la tache (afin de composer la ligne du processus)
                        if (a.getIdProcessus().equals(idProc) && a.getIdProcesseur().equals(idProcess)) {
                            long debut = a.getDateDebut();
                            long fin = Math.max(a.getDateFin(), debut + 1L);
                            minDebut = Math.min(minDebut, debut);
                            maxFin = Math.max(maxFin, fin);
                            sousTaches.add(new Task(idProc, new SimpleTimePeriod(debut, fin)));
                        }
                    }

                    if (!sousTaches.isEmpty()) {
                        Task ligneGantt = new Task(idProcess, new SimpleTimePeriod(minDebut, maxFin));
                        for (Task st : sousTaches) {
                            ligneGantt.addSubtask(st);
                        }
                        serie.add(ligneGantt);
                    }
                }

                gantt.add(serie);
            }

            //Diagramme de la librairie JFC
            //Choisie par demande des professeurs
            JFreeChart diagramme = ChartFactory.createGanttChart(
                algo.getLibelle(),
                "Processeur",
                "Etape",
                gantt,
                false,
                false,
                false
            );

            //Pour distinguer les lignes des processeurs dans le diagramme
            //On ne peut pas centrer les lignes a causes des limites de la librairie
            CategoryPlot plot = (CategoryPlot) diagramme.getPlot();
            plot.setBackgroundPaint(Color.WHITE);

            plot.setDomainGridlinesVisible(true);
            plot.setDomainGridlinePosition(org.jfree.chart.axis.CategoryAnchor.END);
            plot.setDomainGridlinePaint(new Color(120, 120, 120));
            plot.setDomainGridlineStroke(new java.awt.BasicStroke(1.5f));

            plot.setRangeGridlinesVisible(true);
            plot.setRangeGridlinePaint(new Color(220, 220, 220));

            //Toutes les lignes utilisent les couleurs associees aux processus
            appliquerCouleursSeries(plot, idsProcessus);

            NumberAxis axeTemps = new NumberAxis("Etape temps");
            axeTemps.setRange(0.0, Math.max(makespanAlgo, 1));
            axeTemps.setStandardTickUnits(NumberAxis.createIntegerTickUnits());
            axeTemps.setNumberFormatOverride(java.text.NumberFormat.getIntegerInstance());
            plot.setRangeAxis(axeTemps);

            ChartViewer viewer = new ChartViewer(diagramme);
            viewer.setMinHeight(hauteurGraphique);
            viewer.setPrefHeight(hauteurGraphique);
            viewer.setPrefWidth(Math.max(680.0, makespanAlgo * LARGEUR_CASE + 160.0));

            //Tous les diagrammes seront mis dans un ScrollPane
            //Car ils peuvent etre hypothetiquement tres long, surtout horizontalement
            ScrollPane scrollDiagramme = new ScrollPane(viewer);
            scrollDiagramme.setFitToWidth(false);
            scrollDiagramme.setFitToHeight(true);
            scrollDiagramme.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
            scrollDiagramme.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            scrollDiagramme.setMaxWidth(Double.MAX_VALUE);
            scrollDiagramme.setPadding(new Insets(10, 14, 10, 14));
            scrollDiagramme.setMinHeight(hauteurGraphique + 18.0);
            scrollDiagramme.setPrefHeight(hauteurGraphique + 18.0);
            scrollDiagramme.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

            //Le SC est place dans la VBox principale
            this.boiteConteneurElements.getChildren().add(scrollDiagramme);
        }
    }

    /**
     * Associe a chaque serie JFreeChart la couleur definie pour le processus
     */
    private void appliquerCouleursSeries(CategoryPlot plot, List<String> idProc) {
        CategoryItemRenderer renderer = plot.getRenderer();
        if (renderer == null) {
            return;
        }
        for (int i = 0; i < idProc.size(); i++) {
            String couleurHex = couleursParProcessus.getOrDefault(idProc.get(i), "#4E79A7");
            renderer.setSeriesPaint(i, Color.decode(couleurHex));
        }
    }

    /**
     * Permet de construire la legende, ainsi que
     * de la placer dans la placer dans la VBox principale
     */
    private void afficherLegende() {
        String texte = "";
        this.zoneLegende.setHgap(18);
        this.zoneLegende.setVgap(8);
        this.zoneLegende.setPadding(new Insets(10, 14, 10, 14));
        this.zoneLegende.setMaxWidth(Double.MAX_VALUE);
        this.zoneLegende.setStyle("-fx-background-color: #EAEAEA; -fx-background-radius: 4;");

        for (Map.Entry<String, String> entry : couleursParProcessus.entrySet()) {
            String idProc = entry.getKey();
            Region carre = new Region();
            carre.setPrefSize(14, 14);
            carre.setStyle(
                    "-fx-background-color: " + entry.getValue() + ";" +
                    "-fx-background-radius: 2;" +
                    "-fx-border-color: #333333;"
            );

            Processus p = processusParId.get(idProc);
            if(p != null){
                texte = p.getId();
            }

            Label lblProc = new Label(texte);
            lblProc.setStyle("-fx-font-size: 12px;");

            HBox item = new HBox(6, carre, lblProc);
            item.setAlignment(Pos.CENTER_LEFT);
            zoneLegende.getChildren().add(item);
        }

        boiteConteneurElements.getChildren().add(zoneLegende);
    }

    /**
     * Permet de recuperer le Makespan d'une simulatio,
     * @param algo algorithme traite
     * @param resultatAlgo resultats de toute la simulation (ou se trouve le Makespan)
     * @return Makespan concordant avec l'algorithme
     */
    private int retrouverNombrePas(Algorithme algo, ResultatAlgorithme resultatAlgo) {
        for (Metrique m : resultatsLancement.getMetriques()) {
            if (m.getAlgorithme() == algo && m.getMakespan() > 0) {
                return m.getMakespan();
            }
        }
        return resultatAlgo.getDateFinMax();
    }
}
