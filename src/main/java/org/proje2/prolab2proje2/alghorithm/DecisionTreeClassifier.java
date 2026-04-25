package org.proje2.prolab2proje2.alghorithm;

import org.proje2.prolab2proje2.core.BaseAlgorithm;
import org.proje2.prolab2proje2.data.UserRecord;

import java.util.*;

/**
 * Karar Ağacı (Decision Tree) Sınıflandırıcı – Gini safsızlığı tabanlı.
 * <p>predictDetailed() ile her tahmin için izlenen karar yolu (decision path) döndürülür.</p>
 */
public class DecisionTreeClassifier extends BaseAlgorithm {

    // ── Ağaç Düğümü ── //
    private static class TreeNode {
        boolean isLeaf;
        String  leafLabel;
        int     leafSampleCount;
        int     totalSamplesAtNode;

        int    featureIndex;
        double threshold;
        TreeNode left, right;

        TreeNode(String label, int leafCount, int total) {
            this.isLeaf            = true;
            this.leafLabel         = label;
            this.leafSampleCount   = leafCount;
            this.totalSamplesAtNode = total;
        }

        TreeNode(int featureIndex, double threshold, int total) {
            this.isLeaf             = false;
            this.featureIndex       = featureIndex;
            this.threshold          = threshold;
            this.totalSamplesAtNode = total;
        }
    }

    // ── Detaylı Tahmin Sonucu ── //

    /** Karar yolundaki tek bir adımı temsil eder — görsel render için yapılandırılmış. */
    public static class PathStep {
        public enum Type { BRANCH_LEFT, BRANCH_RIGHT, LEAF }

        public final Type   type;
        public final int    depth;           // 0'dan başlayan ağaç derinliği
        // Dal için:
        public final String conditionText;   // örn. "Marka [ID:50] (163)"
        public final String operator;        // "≤" veya ">"
        public final String thresholdText;   // örn. "Marka [ID:200] (A25)"
        // Yaprak için:
        public final String leafLabel;
        public final int    leafMajority;
        public final int    leafTotal;

        /** Dal adımı */
        public PathStep(Type type, int depth, String conditionText,
                        String operator, String thresholdText) {
            this.type = type; this.depth = depth;
            this.conditionText = conditionText;
            this.operator = operator;
            this.thresholdText = thresholdText;
            this.leafLabel = null; this.leafMajority = 0; this.leafTotal = 0;
        }

        /** Yaprak adımı */
        public PathStep(int depth, String leafLabel, int majority, int total) {
            this.type = Type.LEAF; this.depth = depth;
            this.conditionText = null; this.operator = null; this.thresholdText = null;
            this.leafLabel = leafLabel;
            this.leafMajority = majority; this.leafTotal = total;
        }
    }

    public static class DetailedResult {
        public final String          predictedCategory;
        public final List<String>    decisionPath;   // eski string format (geriye uyum)
        public final List<PathStep>  pathSteps;      // görsel render için yapılandırılmış
        public final double          confidence;

        public DetailedResult(String cat, List<String> path,
                              List<PathStep> steps, double confidence) {
            this.predictedCategory = cat;
            this.decisionPath      = Collections.unmodifiableList(path);
            this.pathSteps         = Collections.unmodifiableList(steps);
            this.confidence        = confidence;
        }
    }

    // ─────────────────────────────────────────────── //

    private int maxDepth;
    private int minSamplesSplit;
    private TreeNode root;
    /** Kaç benzersiz marka var — brandCode normalize için kullanılır */
    private int brandCount = 1;

    // ── Karar yolu için ham-değer dönüşüm bağlamı ── //
    private double lineNetMin = 0.0;
    private double lineNetMax = 1.0;
    private java.util.Map<Integer, String> reverseBrandMap = new java.util.HashMap<>();

    /**
     * Karar yolunu ham değerlerle (₺, marka kodu, K/E) göstermek için
     * gerekli bağlam bilgilerini set eder.
     * @param lineNetMin   eğitim verisindeki minimum satış tutarı
     * @param lineNetMax   eğitim verisindeki maksimum satış tutarı
     * @param brandCodeMap brandCode → encodedID haritası (ters çevrilecek)
     */
    public void setDisplayContext(double lineNetMin, double lineNetMax,
                                  java.util.Map<String, Integer> brandCodeMap) {
        this.lineNetMin = lineNetMin;
        this.lineNetMax = lineNetMax;
        this.reverseBrandMap = new java.util.HashMap<>();
        for (java.util.Map.Entry<String, Integer> e : brandCodeMap.entrySet()) {
            reverseBrandMap.put(e.getValue(), e.getKey());
        }
    }

    public DecisionTreeClassifier(int maxDepth) {
        this.maxDepth        = maxDepth;
        this.minSamplesSplit = 2;
    }

    /**
     * Toplam benzersiz marka sayısını set et (PreProcessor.getBrandCount() ile).
     * Bu değer brandCode'u [0,1] aralığına normalize etmek için kullanılır.
     */
    public void setBrandCount(int brandCount) {
        this.brandCount = Math.max(1, brandCount);
    }

    public DecisionTreeClassifier(int maxDepth, int minSamplesSplit) {
        this.maxDepth        = maxDepth;
        this.minSamplesSplit = minSamplesSplit;
    }

    public int getMaxDepth() { return maxDepth; }

    // ── IClassifier ── //

    @Override
    public void train(ArrayList<UserRecord> data) {
        root = buildTree(data, 0);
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
     * Tahmin yapar ve ağaçta izlenen karar yolunu adım adım döndürür.
     */
    public DetailedResult predictDetailed(UserRecord record) {
        if (root == null)
            return new DetailedResult(null, new ArrayList<>(), new ArrayList<>(), 0.0);
        List<String>   path  = new ArrayList<>();
        List<PathStep> steps = new ArrayList<>();
        return traverse(root, record, path, steps, 0);
    }

    // ── Ağaç İnşası ── //

    private TreeNode buildTree(ArrayList<UserRecord> data, int depth) {
        if (data.isEmpty()) return new TreeNode("Bilinmiyor", 0, 0);
        if (depth >= maxDepth || data.size() < minSamplesSplit || isPure(data)) {
            String majority = majorityClass(data);
            int majorityCount = countClass(data, majority);
            return new TreeNode(majority, majorityCount, data.size());
        }

        int[]    bestFeature   = {-1};
        double[] bestThreshold = {Double.NaN};
        double[] bestGini      = {Double.MAX_VALUE};

        for (int f : new int[]{0, 1, 2}) {
            for (double threshold : getUniqueValues(data, f)) {
                ArrayList<UserRecord> left = new ArrayList<>(), right = new ArrayList<>();
                split(data, f, threshold, left, right);
                if (left.isEmpty() || right.isEmpty()) continue;
                double gini = weightedGini(left, right, data.size());
                if (gini < bestGini[0]) {
                    bestGini[0] = gini; bestFeature[0] = f; bestThreshold[0] = threshold;
                }
            }
        }

        if (bestFeature[0] == -1) {
            String majority = majorityClass(data);
            return new TreeNode(majority, countClass(data, majority), data.size());
        }

        ArrayList<UserRecord> leftData = new ArrayList<>(), rightData = new ArrayList<>();
        split(data, bestFeature[0], bestThreshold[0], leftData, rightData);

        TreeNode node = new TreeNode(bestFeature[0], bestThreshold[0], data.size());
        node.left  = buildTree(leftData,  depth + 1);
        node.right = buildTree(rightData, depth + 1);
        return node;
    }

    // ── Ağaç Geçişi (karar yolu toplayarak) ── //

    private DetailedResult traverse(TreeNode node, UserRecord record,
                                     List<String> path, List<PathStep> steps, int depth) {
        if (node.isLeaf) {
            path.add("✅ Yaprak → \"" + node.leafLabel + "\""
                    + "  (" + node.leafSampleCount + "/" + node.totalSamplesAtNode + " örnek)");
            steps.add(new PathStep(depth, node.leafLabel,
                                   node.leafSampleCount, node.totalSamplesAtNode));
            double confidence = node.totalSamplesAtNode == 0 ? 0.0
                    : (double) node.leafSampleCount / node.totalSamplesAtNode;
            return new DetailedResult(node.leafLabel, path, steps, confidence);
        }

        // Özelliğin kullanıcı tarafından boş bırakılıp bırakılmadığını kontrol et
        boolean isMissing = false;
        if (node.featureIndex == 0 && record.getNormalizedLineTotal() < 0) isMissing = true;
        if (node.featureIndex == 1 && record.getGender().equals("Bilinmiyor")) isMissing = true;
        if (node.featureIndex == 2 && record.getBrandCode().equals("Bilinmiyor")) isMissing = true;

        if (isMissing) {
            // Eğer özellik boşsa (kullanıcı girmedise), daha yoğun olan alt dala git! (Majority Branching)
            boolean goLeft = node.left.totalSamplesAtNode >= node.right.totalSamplesAtNode;
            String featureName = node.featureIndex == 0 ? "Harcama" : node.featureIndex == 1 ? "Cinsiyet" : "Marka";
            String dir = goLeft ? "⬅ SOL" : "SAĞ ➡";
            
            path.add("❓ " + featureName + " boş bırakıldı. Yoğunluğa göre " + dir + " DAL seçildi.");
            steps.add(new PathStep(goLeft ? PathStep.Type.BRANCH_LEFT : PathStep.Type.BRANCH_RIGHT, 
                                   depth, "❓ " + featureName + " boş (İhmal edildi)", goLeft ? "→" : "→", "Yoğun Dal (" + dir + ")"));
            return traverse(goLeft ? node.left : node.right, record, path, steps, depth + 1);
        }

        double value     = getFeatureValue(record, node.featureIndex);
        String rawValue  = toRawLabel(node.featureIndex, value);
        String rawThresh = toRawLabel(node.featureIndex, node.threshold);

        if (value <= node.threshold) {
            path.add("🔵 " + rawValue + " ≤ " + rawThresh + "  → SOL DAL");
            steps.add(new PathStep(PathStep.Type.BRANCH_LEFT, depth, rawValue, "≤", rawThresh));
            return traverse(node.left, record, path, steps, depth + 1);
        } else {
            path.add("🔴 " + rawValue + " > " + rawThresh + "  → SAĞ DAL");
            steps.add(new PathStep(PathStep.Type.BRANCH_RIGHT, depth, rawValue, ">", rawThresh));
            return traverse(node.right, record, path, steps, depth + 1);
        }
    }

    /**
     * Normalize edilmiş feature değerini insan okunabilir ham etikete dönüştürür.
     * Örn: feature=0, value=0.0023 → "Harcama: 8.00 ₺"
     */
    private String toRawLabel(int featureIndex, double normalizedValue) {
        return switch (featureIndex) {
            case 0 -> {
                double raw = normalizedValue * (lineNetMax - lineNetMin) + lineNetMin;
                yield String.format("Harcama: %.2f ₺", raw);
            }
            case 1 -> {
                String gender = normalizedValue <= 0.5 ? "K (Kadın)" : "E (Erkek)";
                yield "Cinsiyet: " + gender;
            }
            case 2 -> {
                // Gerçek karşılaştırma encoded integer ID üzerinden yapılır.
                // Marka kodu stringleri sadece referans — ID sıralaması rastgele.
                int brandId = (int) Math.round(normalizedValue * brandCount);
                String code = reverseBrandMap.getOrDefault(brandId, "?");
                yield "Marka [ID:" + brandId + "] (" + code + ")";
            }
            default -> String.format("%.4f", normalizedValue);
        };
    }

    // ── Yardımcı metodlar ── //

    private double getFeatureValue(UserRecord r, int f) {
        return switch (f) {
            case 0  -> r.getNormalizedLineTotal();                      // [0,1]
            case 1  -> r.getEncodedGender();                           // 0 veya 1
            case 2  -> (double) r.getEncodedBrandCode() / brandCount;  // [0,1] dinamik
            default -> 0.0;
        };
    }

    private void split(ArrayList<UserRecord> data, int f, double threshold,
                       ArrayList<UserRecord> left, ArrayList<UserRecord> right) {
        for (UserRecord r : data) {
            if (getFeatureValue(r, f) <= threshold) left.add(r); else right.add(r);
        }
    }

    private boolean isPure(ArrayList<UserRecord> data) {
        if (data.isEmpty()) return true;
        String first = data.get(0).getCategory();
        for (UserRecord r : data) if (!r.getCategory().equals(first)) return false;
        return true;
    }

    private String majorityClass(ArrayList<UserRecord> data) {
        Map<String, Integer> count = new HashMap<>();
        for (UserRecord r : data) count.merge(r.getCategory(), 1, Integer::sum);
        return count.entrySet().stream().max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey).orElse("Bilinmiyor");
    }

    private int countClass(ArrayList<UserRecord> data, String cls) {
        return (int) data.stream().filter(r -> cls.equals(r.getCategory())).count();
    }

    private List<Double> getUniqueValues(ArrayList<UserRecord> data, int f) {
        Set<Double> set = new TreeSet<>();
        for (UserRecord r : data) set.add(getFeatureValue(r, f));
        return new ArrayList<>(set);
    }

    private double weightedGini(ArrayList<UserRecord> l, ArrayList<UserRecord> r, int total) {
        return ((double) l.size() / total) * gini(l)
             + ((double) r.size() / total) * gini(r);
    }

    private double gini(ArrayList<UserRecord> data) {
        if (data.isEmpty()) return 0.0;
        Map<String, Integer> count = new HashMap<>();
        for (UserRecord r : data) count.merge(r.getCategory(), 1, Integer::sum);
        double impurity = 1.0;
        int n = data.size();
        for (int c : count.values()) { double p = (double) c / n; impurity -= p * p; }
        return impurity;
    }
}
