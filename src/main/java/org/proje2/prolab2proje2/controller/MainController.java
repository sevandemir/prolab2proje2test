package org.proje2.prolab2proje2.controller;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.stage.FileChooser;

import org.proje2.prolab2proje2.alghorithm.DecisionTreeClassifier;
import org.proje2.prolab2proje2.alghorithm.KNNClassifier;
import org.proje2.prolab2proje2.data.DataLoader;
import org.proje2.prolab2proje2.data.PreProcessor;
import org.proje2.prolab2proje2.data.UserRecord;
import org.proje2.prolab2proje2.eval.Evaluator;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

public class MainController {

    // ── Sol Panel ── //
    @FXML private Label       statusLabel;
    @FXML private Button      loadBtn;
    @FXML private Label       fileNameLabel;
    @FXML private Label       recordCountLabel;
    @FXML private RadioButton radioKnn, radioDt, radioBoth;
    @FXML private Slider      kSlider, depthSlider;
    @FXML private Label       kValueLabel, depthValueLabel;
    @FXML private Button      runBtn;
    @FXML private ProgressBar progressBar;
    @FXML private RadioButton radioLoadAll, radioLoadSeparate;
    @FXML private VBox        loadAllBox, loadSeparateBox;
    @FXML private Button      loadTrainBtn, loadTestBtn;
    @FXML private Label       trainFileNameLabel, testFileNameLabel;

    @FXML private Label       errorLabel;

    // ── Performans Kartları ── //
    @FXML private Label knnAccLabel, knnTimeLabel, knnErrLabel;
    @FXML private Label dtAccLabel,  dtTimeLabel,  dtErrLabel;

    // ── Grafikler / Tablo ── //
    @FXML private BarChart<String, Number>              accuracyChart, timeChart;
    @FXML private TableView<Evaluator.EvalResult>       resultTable;
    @FXML private TableColumn<Evaluator.EvalResult, String> colAlgorithm, colAccuracy, colError, colTime, colTestSize;

    // ── Tahmin Paneli ── //
    @FXML private ComboBox<String> genderCombo;
    @FXML private TextField        spendingField, brandCodeField;
    @FXML private TextArea         analysisReportArea;
    @FXML private Button           predictBtn;
    @FXML private Label            knnPredLabel, knnConfLabel;
    @FXML private Label            dtPredLabel,  dtConfLabel;
    @FXML private Label            consensusLabel, consensusInfoLabel;
    @FXML private Label            predictErrorLabel;

    // ── KNN Şeffaflık Tablosu ── //
    @FXML private TableView<KNNClassifier.NeighborInfo>                    neighborTable;
    @FXML private TableColumn<KNNClassifier.NeighborInfo, String>          colNeighRank, colNeighDist;
    @FXML private TableColumn<KNNClassifier.NeighborInfo, String>          colNeighGender, colNeighSpending;
    @FXML private TableColumn<KNNClassifier.NeighborInfo, String>          colNeighBrand, colNeighCat;
    @FXML private Label                                                     voteDistLabel;

    // ── DT Karar Yolu ── //
    @FXML private ListView<DecisionTreeClassifier.PathStep> decisionPathList;

    // ── İç Durum ── //
    private ArrayList<UserRecord>  loadedData  = new ArrayList<>();
    private ArrayList<UserRecord>  rawTrainData= new ArrayList<>();
    private ArrayList<UserRecord>  rawTestData = new ArrayList<>();
    private boolean isDataSeparated = false;
    
    private KNNClassifier          trainedKnn  = null;
    private DecisionTreeClassifier trainedDt   = null;
    private double lineNetMin = 0.0, lineNetMax = 1.0;
    private Map<String, Integer> brandCodeMap = new HashMap<>();
    private int totalBrandCount = 1; // benzersiz marka sayısı (KNN normalize için)

    // ====================================================== //
    //  Başlangıç
    // ====================================================== //

    @FXML
    public void initialize() {
        // Radyo butonları değişimi (Data Loading Mode)
        radioLoadAll.selectedProperty().addListener((o, old, n) -> {
            if (n) {
                loadAllBox.setVisible(true); loadAllBox.setManaged(true);
                loadSeparateBox.setVisible(false); loadSeparateBox.setManaged(false);
                isDataSeparated = false;
                updateRecordCountLabel();
            }
        });
        radioLoadSeparate.selectedProperty().addListener((o, old, n) -> {
            if (n) {
                loadSeparateBox.setVisible(true); loadSeparateBox.setManaged(true);
                loadAllBox.setVisible(false); loadAllBox.setManaged(false);
                isDataSeparated = true;
                updateRecordCountLabel();
            }
        });

        // Slider etiketleri
        kSlider    .valueProperty().addListener((o, old, n) -> kValueLabel    .setText(String.valueOf(n.intValue())));
        depthSlider.valueProperty().addListener((o, old, n) -> depthValueLabel.setText(String.valueOf(n.intValue())));

        // Cinsiyet dropdown
        genderCombo.setItems(FXCollections.observableArrayList("K (Kadın)", "E (Erkek)", "Belirtilmedi"));
        genderCombo.setValue("Belirtilmedi");

        // Performans tablosu sütunları
        colAlgorithm.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().algorithmName));
        colAccuracy .setCellValueFactory(c -> new SimpleStringProperty(String.format("%.2f%%", c.getValue().accuracy  * 100)));
        colError    .setCellValueFactory(c -> new SimpleStringProperty(String.format("%.2f%%", c.getValue().errorRate * 100)));
        colTime     .setCellValueFactory(c -> new SimpleStringProperty(c.getValue().elapsedMs + " ms"));
        colTestSize .setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().testSize)));

        // KNN komşu tablosu sütunları
        colNeighRank    .setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().rank)));
        colNeighDist    .setCellValueFactory(c -> new SimpleStringProperty(String.format("%.5f", c.getValue().distance)));
        colNeighGender  .setCellValueFactory(c -> new SimpleStringProperty(c.getValue().gender));
        colNeighSpending.setCellValueFactory(c -> new SimpleStringProperty(String.format("%.2f ₺", c.getValue().lineNetTotal)));
        colNeighBrand   .setCellValueFactory(c -> new SimpleStringProperty(c.getValue().brandCode));
        colNeighCat     .setCellValueFactory(c -> new SimpleStringProperty(c.getValue().category));

        // DT karar yolu – özel görsel hücreler
        decisionPathList.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(DecisionTreeClassifier.PathStep step, boolean empty) {
                super.updateItem(step, empty);
                if (empty || step == null) { setGraphic(null); setText(null); return; }
                setStyle("-fx-background-color: transparent; -fx-padding: 2 4;");
                setGraphic(buildStepCard(step));
            }
        });
    }

    /** Tek bir PathStep için güzel görsel kart oluşturur */
    private HBox buildStepCard(DecisionTreeClassifier.PathStep step) {

        if (step.type == DecisionTreeClassifier.PathStep.Type.LEAF) {
            // ─── YAPRAK KARTI (yeşil) ───
            HBox card = new HBox(10);
            card.setPadding(new Insets(10, 14, 10, 14));
            card.setAlignment(Pos.CENTER_LEFT);
            card.setMaxWidth(Double.MAX_VALUE);
            card.setStyle("-fx-background-color: #0d2e1a; -fx-background-radius: 10;"
                        + "-fx-border-color: #00e676; -fx-border-radius: 10; -fx-border-width: 2;");

            Label icon = new Label("🎯");
            icon.setStyle("-fx-font-size: 20px;");

            VBox info = new VBox(3);
            HBox.setHgrow(info, Priority.ALWAYS);
            Label cat = new Label(step.leafLabel);
            cat.setStyle("-fx-text-fill: #00e676; -fx-font-size: 16px; -fx-font-weight: bold;");
            int pct = step.leafTotal == 0 ? 0 : (int)(100.0 * step.leafMajority / step.leafTotal);
            Label stat = new Label(step.leafMajority + " / " + step.leafTotal
                                 + " eşleşen örnek  •  Adım " + (step.depth + 1));
            stat.setStyle("-fx-text-fill: #80cbc4; -fx-font-size: 11px;");
            info.getChildren().addAll(cat, stat);

            // Güven çubuğu
            ProgressBar pb = new ProgressBar(step.leafTotal == 0 ? 0.0
                             : (double) step.leafMajority / step.leafTotal);
            pb.setPrefWidth(90);
            pb.setStyle("-fx-accent: #00e676;");
            Label pctLbl = new Label(pct + "%");
            pctLbl.setStyle("-fx-text-fill: #00e676; -fx-font-weight: bold; -fx-font-size: 14px;");
            VBox confBox = new VBox(2, pb, pctLbl);
            confBox.setAlignment(Pos.CENTER_RIGHT);

            card.getChildren().addAll(icon, info, confBox);
            return card;

        } else {
            // ─── DAL KARTI (mavi=SOL, kırmızı=SAĞ) ───
            boolean isLeft = step.type == DecisionTreeClassifier.PathStep.Type.BRANCH_LEFT;
            String bgColor     = isLeft ? "#0a1f3a" : "#2a0d0d";
            String borderColor = isLeft ? "#1976d2" : "#c62828";
            String arrowColor  = isLeft ? "#42a5f5" : "#ef5350";
            String arrow       = isLeft ? "⬅ SOL" : "SAĞ ➡";

            HBox card = new HBox(10);
            card.setPadding(new Insets(8, 14, 8, 14));
            card.setAlignment(Pos.CENTER_LEFT);
            card.setMaxWidth(Double.MAX_VALUE);
            card.setStyle("-fx-background-color: " + bgColor + "; -fx-background-radius: 8;"
                        + "-fx-border-color: " + borderColor + "; -fx-border-radius: 8;"
                        + "-fx-border-width: 1.5;");

            // Adım numarası rozeti (derinliği de gösterir)
            Label stepBadge = new Label("" + (step.depth + 1));
            stepBadge.setMinWidth(28);
            stepBadge.setStyle("-fx-background-color: " + borderColor + "; -fx-text-fill: white;"
                             + "-fx-font-size: 11px; -fx-font-weight: bold;"
                             + "-fx-padding: 2 7; -fx-background-radius: 10;"
                             + "-fx-alignment: center;");

            // Koşul metni
            VBox condBox = new VBox(2);
            HBox.setHgrow(condBox, Priority.ALWAYS);
            Label condLbl = new Label(step.conditionText);
            condLbl.setStyle("-fx-text-fill: #e0e0e0; -fx-font-size: 12px;");
            HBox threshRow = new HBox(6);
            threshRow.setAlignment(Pos.CENTER_LEFT);
            Label opLbl = new Label(step.operator);
            opLbl.setStyle("-fx-text-fill: #ffd54f; -fx-font-size: 14px; -fx-font-weight: bold;"
                         + "-fx-min-width: 16px;");
            Label threshLbl = new Label(step.thresholdText);
            threshLbl.setStyle("-fx-text-fill: #b0bec5; -fx-font-size: 12px;");
            threshRow.getChildren().addAll(opLbl, threshLbl);
            condBox.getChildren().addAll(condLbl, threshRow);

            // Yön etiketi
            Label dirLbl = new Label(arrow);
            dirLbl.setStyle("-fx-text-fill: " + arrowColor + "; -fx-font-weight: bold;"
                          + "-fx-font-size: 13px;");

            card.getChildren().addAll(stepBadge, condBox, dirLbl);
            return card;
        }
    }

    // ====================================================== //
    //  Dosya Yükleme
    // ====================================================== //

    private void updateRecordCountLabel() {
        if (isDataSeparated) {
            recordCountLabel.setText("Eğitim: " + rawTrainData.size() + " | Test: " + rawTestData.size());
            runBtn.setDisable(rawTrainData.isEmpty() || rawTestData.isEmpty());
        } else {
            recordCountLabel.setText("Kayıt: " + loadedData.size());
            runBtn.setDisable(loadedData.isEmpty());
        }
    }

    @FXML
    private void onLoadFile() {
        loadFile("all");
    }

    @FXML
    private void onLoadTrainFile() {
        loadFile("train");
    }

    @FXML
    private void onLoadTestFile() {
        loadFile("test");
    }

    private void loadFile(String type) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Veri Dosyası Seç");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Excel / CSV", "*.xlsx", "*.csv"),
                new FileChooser.ExtensionFilter("Tümü", "*.*"));

        File file = chooser.showOpenDialog(loadBtn.getScene().getWindow());
        if (file == null) return;

        clearError();
        statusLabel.setText("Veriler yükleniyor…");
        progressBar.setVisible(true);
        progressBar.setProgress(-1);

        Task<ArrayList<UserRecord>> task = new Task<>() {
            @Override
            protected ArrayList<UserRecord> call() throws Exception {
                return file.getName().toLowerCase().endsWith(".xlsx")
                        ? DataLoader.loadFromXlsx(file)
                        : DataLoader.loadFromCsv(file);
            }
        };

        task.setOnSucceeded(e -> {
            progressBar.setVisible(false);
            ArrayList<UserRecord> raw = task.getValue();
            if (type.equals("all")) {
                loadedData = raw;
                fileNameLabel.setText("Dosya: " + file.getName());
            } else if (type.equals("train")) {
                rawTrainData = raw;
                trainFileNameLabel.setText("Eğitim Dosyası: " + file.getName());
            } else if (type.equals("test")) {
                rawTestData = raw;
                testFileNameLabel.setText("Test Dosyası: " + file.getName());
            }
            updateRecordCountLabel();
            statusLabel.setText("Veri hazır ✓");
        });

        task.setOnFailed(e -> {
            progressBar.setVisible(false);
            showError("Dosya yüklenemedi: " + task.getException().getMessage());
        });

        new Thread(task, "data-loader").start();
    }

    // ====================================================== //
    //  Model Eğitimi
    // ====================================================== //

    @FXML
    private void onRunModel() {
        if (!isDataSeparated && loadedData.isEmpty()) { showError("Önce veri yükleyin."); return; }
        if (isDataSeparated && (rawTrainData.isEmpty() || rawTestData.isEmpty())) { showError("Eğitim ve Test verilerini yükleyin."); return; }

        clearError();

        boolean doKnn  = radioKnn.isSelected()  || radioBoth.isSelected();
        boolean doDt   = radioDt.isSelected()   || radioBoth.isSelected();
        int k        = (int) kSlider.getValue();
        int maxDepth = (int) depthSlider.getValue();

        runBtn.setDisable(true);
        progressBar.setVisible(true);
        progressBar.setProgress(-1);
        statusLabel.setText("Modeller Eğitiliyor…");

        Task<Void> task = new Task<>() {
            Evaluator.EvalResult knnRes = null, dtRes = null;

            @Override
            protected Void call() throws Exception {
                ArrayList<UserRecord> train = new ArrayList<>(), test = new ArrayList<>();
                
                // --- Preprocessing & Veri Bölme ---
                PreProcessor pp = new PreProcessor();
                
                if (isDataSeparated) {
                    // Ham listeleri kopyala ve temizle
                    train.addAll(rawTrainData);
                    test.addAll(rawTestData);
                    pp.dataCleaner(train);
                    pp.dataCleaner(test);
                } else {
                    // Tek bir dosya kopyalanıp temizlenir, sonra Evaluator ile %80-%20 split
                    ArrayList<UserRecord> allCleaned = new ArrayList<>(loadedData);
                    pp.dataCleaner(allCleaned);
                    new Evaluator().splitData(allCleaned, train, test);
                }
                
                // Encoder algoritmaları iki listeye de uygulanıyor 
                // (fakat aynı pp nesnesi kullanıldığı için brandCodeID tutarlı olacak)
                pp.cityEncoder(train);
                pp.cityEncoder(test);
                pp.genderEncoder(train);
                pp.genderEncoder(test);
                
                // Min-Max normalizasyon tüm veri için tek aralıkta yapılmalı
                ArrayList<UserRecord> combined = new ArrayList<>();
                combined.addAll(train);
                combined.addAll(test);
                pp.normalizeData(combined);
                
                // Model referansları
                brandCodeMap = new HashMap<>(pp.getBrandCodeMap());
                totalBrandCount = pp.getBrandCount();
                lineNetMin = combined.stream().mapToDouble(UserRecord::getLineNetTotal).min().orElse(0.0);
                lineNetMax = combined.stream().mapToDouble(UserRecord::getLineNetTotal).max().orElse(1.0);

                if (doKnn) {
                    // ── Performans ölçümü: 80/20 split ── //
                    KNNClassifier knnEval = new KNNClassifier(k);
                    knnEval.setBrandCount(totalBrandCount);
                    knnRes = new Evaluator().evaluate(knnEval, "KNN (k=" + k + ")", train, test);

                    // ── Tahmin paneli: tüm veri üzerinde eğit ── //
                    KNNClassifier knnFull = new KNNClassifier(k);
                    knnFull.setBrandCount(totalBrandCount);
                    knnFull.train(combined); // UI tarafındaki "yeni kişi tahmini" için tüm veriyle model beslenir
                    trainedKnn = knnFull;
                }
                if (doDt) {
                    // ── Performans ölçümü: 80/20 split ── //
                    DecisionTreeClassifier dtEval = new DecisionTreeClassifier(maxDepth);
                    dtEval.setBrandCount(totalBrandCount);
                    dtRes = new Evaluator().evaluate(dtEval, "DT (depth=" + maxDepth + ")", train, test);

                    // ── Tahmin paneli: tüm veri üzerinde eğit ── //
                    DecisionTreeClassifier dtFull = new DecisionTreeClassifier(maxDepth);
                    dtFull.setBrandCount(totalBrandCount);
                    dtFull.setDisplayContext(lineNetMin, lineNetMax, brandCodeMap);
                    dtFull.train(combined); // UI tarafı için
                    trainedDt = dtFull;
                }
                return null;
            }

            @Override protected void succeeded() {
                progressBar.setVisible(false);
                runBtn.setDisable(false);
                statusLabel.setText("Eğitim tamamlandı ✓");
                updatePerformanceUI(knnRes, dtRes);
                predictBtn.setDisable(false);
            }

            @Override protected void failed() {
                progressBar.setVisible(false);
                runBtn.setDisable(false);
                showError("Hata: " + getException().getMessage());
            }
        };

        new Thread(task, "model-run").start();
    }

    // ====================================================== //
    //  Yeni Kişi Tahmini  (Şeffaf)
    // ====================================================== //

    @FXML
    private void onPredict() {
        predictErrorLabel.setText("");
        knnPredLabel.setText("–");
        knnConfLabel.setText("–");
        neighborTable.setItems(FXCollections.observableArrayList());
        voteDistLabel.setText("–");
        
        dtPredLabel.setText("–");
        dtConfLabel.setText("–");
        decisionPathList.setItems(FXCollections.observableArrayList());

        // ── 1. Giriş okuma ── //
        String genderRaw = genderCombo.getValue();
        // Belirtilmedi ise 0.5 ile ortalama bir değer atanır (karar ağacı ve KNN'i yansız tutmak için)
        double genderVal = (genderRaw != null && genderRaw.startsWith("E")) ? 1.0 :
                           (genderRaw != null && genderRaw.startsWith("K")) ? 0.0 : 0.5;

        double spending = 0;
        String spendingTxt = spendingField.getText().trim().replace(",", ".");
        boolean isSpendingMissing = spendingTxt.isEmpty();
        
        if (!isSpendingMissing) {
            try {
                spending = Double.parseDouble(spendingTxt);
                if (spending <= 0) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                predictErrorLabel.setText("❌ Harcama tutarına sayı girmeli ya da boş bırakmalısınız.");
                return;
            }
        }

        String brandRaw = brandCodeField.getText().trim();
        // Bilinmeyen marka veya boş ise
        boolean isBrandMissing = brandRaw.isEmpty();
        int unknownBrandId = Math.max(1, totalBrandCount / 2);
        int brandId = isBrandMissing ? unknownBrandId
                : brandCodeMap.getOrDefault(brandRaw, unknownBrandId);

        // ── 2. Normalize ── //
        double normSpending = isSpendingMissing ? -1.0 : 
                ((lineNetMax == lineNetMin) ? 0.0
                : (spending - lineNetMin) / (lineNetMax - lineNetMin));

        // ── 3. Geçici kayıt ── //
        String genderStr = (genderVal == 1.0) ? "E" : (genderVal == 0.0) ? "K" : "Bilinmiyor";
        UserRecord person = new UserRecord("Yeni", genderStr, isSpendingMissing ? 0 : spending, null,
                isBrandMissing ? "Bilinmiyor" : brandRaw);
        
        // setEncodedGender metodu integer alıyor, biz geçici olarak ondalıklı sayı için
        // algoritmalara hile yapabilmek adına UserRecord içine int dökümü yapacağız
        person.setEncodedGender((int)Math.round(genderVal)); 
        person.setEncodedBrandCode(brandId);
        person.setNormalizedLineTotal(normSpending);

        // ── 4. KNN detaylı tahmin ── //
        KNNClassifier.DetailedResult knnDetail = null;
        if (trainedKnn != null) {
            knnDetail = trainedKnn.predictDetailed(person);
            knnPredLabel.setText(knnDetail.predictedCategory != null ? knnDetail.predictedCategory : "–");
            knnConfLabel.setText(String.format("%.0f%%", knnDetail.confidence * 100));
            populateNeighborTable(knnDetail);
        } else {
            knnPredLabel.setText("Model yok");
            knnConfLabel.setText("–");
            neighborTable.setItems(FXCollections.observableArrayList());
            voteDistLabel.setText("–");
        }

        // ── 5. DT detaylı tahmin ── //
        DecisionTreeClassifier.DetailedResult dtDetail = null;
        if (trainedDt != null) {
            dtDetail = trainedDt.predictDetailed(person);
            dtPredLabel.setText(dtDetail.predictedCategory != null ? dtDetail.predictedCategory : "–");
            dtConfLabel.setText(String.format("%.0f%%", dtDetail.confidence * 100));
            decisionPathList.setItems(
                    FXCollections.observableArrayList(dtDetail.pathSteps));
        } else {
            dtPredLabel.setText("Model yok");
            dtConfLabel.setText("–");
            decisionPathList.setItems(FXCollections.observableArrayList());
        }

        // ── 6. Uzlaşı ── //
        String knnPred = knnDetail != null ? knnDetail.predictedCategory : null;
        String dtPred  = dtDetail  != null ? dtDetail.predictedCategory  : null;

        if (knnPred != null && dtPred != null) {
            if (knnPred.equals(dtPred)) {
                consensusLabel.setText(knnPred);
                consensusInfoLabel.setText("✅ Her iki algoritma da aynı kategoriye yöneldi!");
            } else {
                consensusLabel.setText("Ayrışıyor");
                consensusInfoLabel.setText("KNN: " + knnPred + "   |   DT: " + dtPred);
            }
        } else {
            consensusLabel.setText(knnPred != null ? knnPred : dtPred != null ? dtPred : "–");
            consensusInfoLabel.setText("Sadece bir model eğitildi.");
        }
    }

    // ── KNN komşu tablosunu doldur ── //
    private void populateNeighborTable(KNNClassifier.DetailedResult detail) {
        ObservableList<KNNClassifier.NeighborInfo> rows =
                FXCollections.observableArrayList(detail.neighbors);
        neighborTable.setItems(rows);

        // Oy dağılımı etiketi
        StringBuilder sb = new StringBuilder();
        detail.votes.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .forEach(e -> {
                    int pct = (int) Math.round((double) e.getValue() / detail.neighbors.size() * 100);
                    sb.append("\"").append(e.getKey()).append("\"  →  ")
                      .append(e.getValue()).append(" oy  (").append(pct).append("%)    ");
                });
        voteDistLabel.setText(sb.toString());
    }

    // ====================================================== //
    //  Performans UI
    // ====================================================== //

    private void updatePerformanceUI(Evaluator.EvalResult knn, Evaluator.EvalResult dt) {
        if (knn != null) {
            knnAccLabel .setText(String.format("%.1f%%", knn.accuracy  * 100));
            knnTimeLabel.setText("⏱ " + knn.elapsedMs + " ms");
            knnErrLabel .setText("Hata: " + String.format("%.2f%%", knn.errorRate * 100));
        }
        if (dt != null) {
            dtAccLabel .setText(String.format("%.1f%%", dt.accuracy  * 100));
            dtTimeLabel.setText("⏱ " + dt.elapsedMs + " ms");
            dtErrLabel .setText("Hata: " + String.format("%.2f%%", dt.errorRate * 100));
        }

        accuracyChart.getData().clear();
        timeChart    .getData().clear();
        XYChart.Series<String, Number> accS = new XYChart.Series<>(); accS.setName("Doğruluk (%)");
        XYChart.Series<String, Number> tmS  = new XYChart.Series<>(); tmS .setName("Süre (ms)");

        if (knn != null) { accS.getData().add(new XYChart.Data<>(knn.algorithmName, knn.accuracy * 100)); tmS.getData().add(new XYChart.Data<>(knn.algorithmName, knn.elapsedMs)); }
        if (dt  != null) { accS.getData().add(new XYChart.Data<>(dt .algorithmName, dt .accuracy * 100)); tmS.getData().add(new XYChart.Data<>(dt .algorithmName, dt .elapsedMs)); }

        accuracyChart.getData().add(accS);
        timeChart    .getData().add(tmS);

        ObservableList<Evaluator.EvalResult> rows = FXCollections.observableArrayList();
        if (knn != null) rows.add(knn);
        if (dt  != null) rows.add(dt);
        resultTable.setItems(rows);

        // ── Analiz Raporunu Doldur ── //
        StringBuilder report = new StringBuilder();
        report.append("=== METRİK KIYASLAMASI VE HIZ ANALİZİ ===\n\n");
        if (knn != null && dt != null) {
            String faster = (knn.elapsedMs < dt.elapsedMs) ? "KNN" : "Karar Ağacı (DT)";
            long diff = Math.abs(knn.elapsedMs - dt.elapsedMs);
            report.append(String.format("1. Hız Farkı: %s algoritması %d ms daha hızlı çalıştı.\n", faster, diff));
            report.append("   - Neden? KNN, mesafeleri anlık olarak tüm veri setiyle tek tek ölçtüğü için (Tembel Öğrenme - Lazy Learning) tahmin aşamasında daha maliyetlidir.\n");
            report.append("   - Karar Ağacı (DT) ise eğitimi önceden yapıp kuralları (if-else) belirlediği için tahmin aşamasında sadece ağaç düğümlerini inerek sonuca çok hızlı ulaşır.\n\n");
        } else if (knn != null) {
            report.append("Sadece KNN verisi mevcut: Süre = ").append(knn.elapsedMs).append(" ms.\n\n");
        } else if (dt != null) {
            report.append("Sadece Karar Ağacı verisi mevcut: Süre = ").append(dt.elapsedMs).append(" ms.\n\n");
        }
        
        report.append("=== HATA MATRİSİ ANALİZİ ===\n\n");
        if (knn != null) {
            report.append("--- [").append(knn.algorithmName).append("] Karmaşıklık Matrisi ---\n");
            report.append(knn.confusionMatrixStr).append("\n");
        }
        if (dt != null) {
            report.append("--- [").append(dt.algorithmName).append("] Karmaşıklık Matrisi ---\n");
            report.append(dt.confusionMatrixStr).append("\n");
        }
        
        if (analysisReportArea != null) {
            analysisReportArea.setText(report.toString());
        }
    }

    // ====================================================== //
    //  Yardımcı
    // ====================================================== //

    private void showError(String msg) {
        Platform.runLater(() -> errorLabel.setText("⚠ " + msg));
    }

    private void clearError() { errorLabel.setText(""); }

    private int safeParseInt(String s, int def) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return def; }
    }
}
