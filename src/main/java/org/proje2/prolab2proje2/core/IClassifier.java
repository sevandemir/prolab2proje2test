package org.proje2.prolab2proje2.core;

import org.proje2.prolab2proje2.data.UserRecord;

import java.util.ArrayList;

/**
 * Tüm sınıflandırma algoritmalarının uygulaması gereken arayüz.
 * Polimorfizm sayesinde KNN ve Decision Tree aynı tipte tutulabilir.
 */
public interface IClassifier {

    /**
     * Algoritmayı eğitim verisiyle eğitir.
     * @param trainingData eğitim kayıtları listesi
     */
    void train(ArrayList<UserRecord> trainingData);

    /**
     * Tek bir kayıt için kategori tahmini yapar.
     * @param record tahmin yapılacak kayıt
     * @return tahmin edilen kategori adı
     */
    String predict(UserRecord record);

    /**
     * Bir toplu kayıt listesi için toplu tahmin yapar.
     * @param testData test kayıtları listesi
     * @return her kayıt için tahmin edilen kategori listesi
     */
    ArrayList<String> predictBatch(ArrayList<UserRecord> testData);
}
