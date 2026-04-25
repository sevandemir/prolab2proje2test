package org.proje2.prolab2proje2.alghorithm;

import org.proje2.prolab2proje2.core.BaseAlgorithm;
import org.proje2.prolab2proje2.data.UserRecord;

import java.util.*;

/**
 * K-En Yakın Komşu (KNN) Sınıflandırıcı.
 * <p>Öklid mesafesi kullanarak en yakın K komşuyu bulur,
 * çoğunluk oylamasıyla (majority voting) kategori tahmin eder.</p>
 * <p>predict() yanında predictDetailed() ile tam şeffaflık sağlanır:
 * komşuların listesi, mesafeleri, oy dağılımı ve güven skoru.</p>
 */
public class KNNClassifier extends BaseAlgorithm {

    // ── İç veri sınıfı: tek komşunun bilgileri ── //
    public static class NeighborInfo {
        public final int    rank;
        public final double distance;
        public final String gender;
        public final double lineNetTotal;
        public final String brandCode;
        public final String category;

        public NeighborInfo(int rank, double distance, UserRecord r) {
            this.rank        = rank;
            this.distance    = distance;
            this.gender      = r.getGender();
            this.lineNetTotal = r.getLineNetTotal();
            this.brandCode   = r.getBrandCode();
            this.category    = r.getCategory();
        }
    }

    // ── Detaylı tahmin sonucu ── //
    public static class DetailedResult {
        public final String              predictedCategory;
        public final List<NeighborInfo>  neighbors;        // en yakın k komşu
        public final Map<String,Integer> votes;            // kategori → oy sayısı
        public final double              confidence;       // kazanan oy / k

        public DetailedResult(String predicted, List<NeighborInfo> neighbors,
                              Map<String,Integer> votes, int k) {
            this.predictedCategory = predicted;
            this.neighbors         = Collections.unmodifiableList(neighbors);
            this.votes             = Collections.unmodifiableMap(votes);
            this.confidence        = (predicted != null)
                    ? (double) votes.getOrDefault(predicted, 0) / k
                    : 0.0;
        }
    }

    // ─────────────────────────────────────────── //

    private int k;
    private ArrayList<UserRecord> trainingData;
    /** Kaç benzersiz marka var — brandCode normalize için kullanılır */
    private int brandCount = 1;

    public KNNClassifier(int k) { this.k = k; }

    /**
     * Toplam benzersiz marka sayısını set et (PreProcessor.getBrandCount() ile).
     * Bu sayı brandCode farkını [0,1] aralığına çekmek için kullanılır.
     */
    public void setBrandCount(int brandCount) {
        this.brandCount = Math.max(1, brandCount);
    }

    public int getK()          { return k; }
    public void setK(int k)    { this.k = k; }

    // ── IClassifier ── //

    @Override
    public void train(ArrayList<UserRecord> trainingData) {
        this.trainingData = new ArrayList<>(trainingData);
    }

    @Override
    public String predict(UserRecord record) {
        return predictDetailed(record).predictedCategory;
    }

    @Override
    public ArrayList<String> predictBatch(ArrayList<UserRecord> testData) {
        ArrayList<String> results = new ArrayList<>();
        for (UserRecord r : testData) results.add(predict(r));
        return results;
    }

    /**
     * Tahmin yapar ve tam şeffaflık bilgisini (komşular, oylar, güven) döndürür.
     */
    public DetailedResult predictDetailed(UserRecord record) {
        if (trainingData == null || trainingData.isEmpty()) {
            return new DetailedResult(null, new ArrayList<>(), new HashMap<>(), k);
        }

        // (mesafe, indeks) çiftlerini min-heap'e ekle
        PriorityQueue<double[]> pq = new PriorityQueue<>(
                Comparator.comparingDouble(a -> a[0]));

        for (int i = 0; i < trainingData.size(); i++) {
            double dist = euclideanDistance(record, trainingData.get(i));
            pq.offer(new double[]{dist, i});
        }

        // En yakın k komşuyu çek
        List<NeighborInfo>   neighbors = new ArrayList<>();
        Map<String, Integer> votes     = new LinkedHashMap<>();

        for (int rank = 1; rank <= k && !pq.isEmpty(); rank++) {
            double[] entry = pq.poll();
            int      idx   = (int) entry[1];
            double   dist  = entry[0];
            UserRecord neighbor = trainingData.get(idx);

            neighbors.add(new NeighborInfo(rank, dist, neighbor));
            String cat = neighbor.getCategory();
            votes.put(cat, votes.getOrDefault(cat, 0) + 1);
        }

        // En çok oy alan kategori
        String predicted = votes.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);

        return new DetailedResult(predicted, neighbors, votes, k);
    }

    // ── Öklid Mesafesi ── //

    private double euclideanDistance(UserRecord a, UserRecord b) {
        // Eğer kullanıcı bir alanı boş bıraktıysa o alanın mesafeye etkisini kapat (d=0)
        double dTotal = a.getNormalizedLineTotal() < 0 ? 0.0 :
                        (a.getNormalizedLineTotal() - b.getNormalizedLineTotal());

        double dGender = a.getGender().equals("Bilinmiyor") ? 0.0 :
                         (a.getEncodedGender() - b.getEncodedGender());

        double dBrand = a.getBrandCode().equals("Bilinmiyor") ? 0.0 :
                        (double)(a.getEncodedBrandCode() - b.getEncodedBrandCode()) / brandCount;

        return Math.sqrt(dTotal * dTotal + dGender * dGender + dBrand * dBrand);
    }
}
