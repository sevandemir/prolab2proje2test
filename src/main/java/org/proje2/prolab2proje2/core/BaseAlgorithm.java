package org.proje2.prolab2proje2.core;

import org.proje2.prolab2proje2.data.UserRecord;

import java.util.ArrayList;

/**
 * Her iki algoritmanın (KNN ve DecisionTree) ortak metotlarını barındıran soyut sınıf.
 * Kalıtım (Inheritance) prensibini uygular.
 */
public abstract class BaseAlgorithm implements IClassifier {

    /**
     * Tahmin listesiyle gerçek etiketleri karşılaştırıp doğruluk oranı hesaplar.
     * @param predictions  algoritmadan gelen tahminler
     * @param testData     gerçek etiketleri bulunan test veri seti
     * @return doğruluk oranı [0.0 – 1.0]
     */
    public double calculateAccuracy(ArrayList<String> predictions, ArrayList<UserRecord> testData) {
        if (predictions == null || testData == null || predictions.size() != testData.size() || testData.isEmpty()) {
            return 0.0;
        }
        int correct = 0;
        for (int i = 0; i < predictions.size(); i++) {
            String predicted = predictions.get(i);
            String actual    = testData.get(i).getCategory();
            if (predicted != null && predicted.equals(actual)) {
                correct++;
            }
        }
        return (double) correct / testData.size();
    }

    /**
     * Hata oranını hesaplar (1 - accuracy).
     */
    public double calculateErrorRate(ArrayList<String> predictions, ArrayList<UserRecord> testData) {
        return 1.0 - calculateAccuracy(predictions, testData);
    }
    
    /**
     * Karmaşıklık Matrisini (Confusion Matrix) metin olarak oluşturur.
     */
    public String calculateConfusionMatrix(ArrayList<String> predictions, ArrayList<UserRecord> testData) {
        if (predictions == null || testData == null || predictions.isEmpty()) return "Veri yok.";
        
        java.util.Map<String, java.util.Map<String, Integer>> matrix = new java.util.HashMap<>();
        
        for (int i = 0; i < testData.size(); i++) {
            String actual = testData.get(i).getCategory();
            String predicted = predictions.get(i);
            if (predicted == null) predicted = "Bilinmiyor";
            if (actual == null) actual = "Bilinmiyor";
            
            matrix.putIfAbsent(actual, new java.util.HashMap<>());
            java.util.Map<String, Integer> row = matrix.get(actual);
            row.put(predicted, row.getOrDefault(predicted, 0) + 1);
        }
        
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-15s | %-15s | %s\n", "Gerçek Label", "Tahmin Edilen", "Adet"));
        sb.append("-".repeat(50)).append("\n");
        
        for (String actual : matrix.keySet()) {
            java.util.Map<String, Integer> row = matrix.get(actual);
            for (String predicted : row.keySet()) {
                if (!actual.equals(predicted)) {
                    sb.append(String.format("🚨 %-13s -> %-15s : %d hata\n", actual, predicted, row.get(predicted)));
                } else {
                    // Doğru olanları da istersen ekleyebilirsin ama hataları vurgulamak daha iyi
                    sb.append(String.format("✅ %-13s -> %-15s : %d doğru\n", actual, predicted, row.get(predicted)));
                }
            }
            sb.append("-".repeat(50)).append("\n");
        }
        return sb.toString();
    }
}
