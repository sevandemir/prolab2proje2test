package org.proje2.prolab2proje2.eval;

import org.proje2.prolab2proje2.core.BaseAlgorithm;
import org.proje2.prolab2proje2.core.IClassifier;
import org.proje2.prolab2proje2.data.UserRecord;

import java.util.ArrayList;
import java.util.Collections;

/**
 * İki algoritmanın sonuçlarını karşılaştırıp Doğruluk/Hız raporu hazırlar.
 */
public class Evaluator {

    /** Sonuç veri sınıfı */
    public static class EvalResult {
        public final String  algorithmName;
        public final double  accuracy;       // [0.0 – 1.0]
        public final double  errorRate;      // [0.0 – 1.0]
        public final long    elapsedMs;      // milisaniye
        public final int     testSize;
        public final String  confusionMatrixStr;

        public EvalResult(String name, double accuracy, double errorRate, long elapsedMs, int testSize, String confusionMatrixStr) {
            this.algorithmName      = name;
            this.accuracy           = accuracy;
            this.errorRate          = errorRate;
            this.elapsedMs          = elapsedMs;
            this.testSize           = testSize;
            this.confusionMatrixStr = confusionMatrixStr;
        }

        @Override
        public String toString() {
            return String.format(
                "[%s]  Doğruluk: %.2f%%  |  Hata: %.2f%%  |  Süre: %d ms  |  Test boyutu: %d",
                algorithmName, accuracy * 100, errorRate * 100, elapsedMs, testSize
            );
        }
    }

    // ------------------------------------------------------------------ //
    //  Eğitim / Test Bölmesi
    // ------------------------------------------------------------------ //

    /**
     * Veri setini rastgele karıştırıp %80 eğitim / %20 test olarak böler.
     * @param allData   tüm veri seti
     * @param trainOut  eğitim verisi (çıkış parametresi)
     * @param testOut   test verisi (çıkış parametresi)
     */
    public void splitData(ArrayList<UserRecord> allData,
                          ArrayList<UserRecord> trainOut,
                          ArrayList<UserRecord> testOut) {
        ArrayList<UserRecord> shuffled = new ArrayList<>(allData);
        Collections.shuffle(shuffled, new java.util.Random(42)); // tekrar üretilebilir karıştırma

        int trainSize = (int) (shuffled.size() * 0.8);
        trainOut.addAll(shuffled.subList(0, trainSize));
        testOut .addAll(shuffled.subList(trainSize, shuffled.size()));
    }

    // ------------------------------------------------------------------ //
    //  Değerlendirme
    // ------------------------------------------------------------------ //

    /**
     * Algoritmayı eğitip test eder, EvalResult döndürür.
     * @param algorithm     değerlendirilecek sınıflandırıcı
     * @param algorithmName raporda görünecek isim
     * @param trainData     eğitim verisi
     * @param testData      test verisi
     */
    public EvalResult evaluate(IClassifier algorithm, String algorithmName,
                               ArrayList<UserRecord> trainData,
                               ArrayList<UserRecord> testData) {

        // --- Eğitim ---
        algorithm.train(trainData);

        // --- Test (süre ölçümüyle) ---
        long startMs = System.currentTimeMillis();
        ArrayList<String> predictions = algorithm.predictBatch(testData);
        long elapsedMs = System.currentTimeMillis() - startMs;

        // --- Metrikler ---
        double accuracy  = 0.0;
        double errorRate = 0.0;
        String matrix    = "";

        if (algorithm instanceof BaseAlgorithm ba) {
            accuracy  = ba.calculateAccuracy(predictions, testData);
            errorRate = ba.calculateErrorRate(predictions, testData);
            matrix    = ba.calculateConfusionMatrix(predictions, testData);
        }

        return new EvalResult(algorithmName, accuracy, errorRate, elapsedMs, testData.size(), matrix);
    }
}
