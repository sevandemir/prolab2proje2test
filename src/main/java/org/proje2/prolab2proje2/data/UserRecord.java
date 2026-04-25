package org.proje2.prolab2proje2.data;

/**
 * Bir satış kaydını temsil eden veri modeli.
 *
 * <p>Ham veri (xlsx'ten direkt okunan) ve ön işleme sonrası
 * encode edilmiş/normalize edilmiş değerleri birlikte taşır.
 *
 * <p>Özellikler (features):
 * <ul>
 *   <li>gender      → encodedGender (K=0, E=1)</li>
 *   <li>lineNetTotal → normalizedLineTotal ([0,1])</li>
 *   <li>brandCode   → encodedBrandCode (brand ID'si)</li>
 * </ul>
 * Hedef etiket (label): category (CATEGORY_NAME1)
 */
public class UserRecord {

    // ── Ham Veri ──────────────────────────────────────────────────────── //
    private String clientCode;   // CLIENTCODE (müşteri kodu)
    private String gender;       // GENDER: "E" (Erkek) veya "K" (Kadın)
    private double lineNetTotal; // LINENETTOTAL: satış tutarı
    private String category;     // CATEGORY_NAME1: hedef etiket
    private String brandCode;    // BRANDCODE: marka kodu (ham string)

    // ── Encode / Normalize Edilmiş Veri ───────────────────────────────── //
    private int    encodedGender;         // K→0, E→1
    private int    encodedBrandCode;      // brandCode → int
    private double normalizedLineTotal;   // Min-Max [0,1]

    // ── Kurucu ────────────────────────────────────────────────────────── //
    public UserRecord(String clientCode, String gender, double lineNetTotal,
                      String category, String brandCode) {
        this.clientCode   = clientCode;
        this.gender       = gender;
        this.lineNetTotal = lineNetTotal;
        this.category     = category;
        this.brandCode    = brandCode;
    }

    // ── Ham Veri Getter'ları ───────────────────────────────────────────── //
    public String getClientCode()   { return clientCode; }
    public String getGender()       { return gender; }
    public double getLineNetTotal() { return lineNetTotal; }
    public String getCategory()     { return category; }
    public String getBrandCode()    { return brandCode; }

    // ── Encode/Normalize Getter'ları ──────────────────────────────────── //
    public int    getEncodedGender()        { return encodedGender; }
    public int    getEncodedBrandCode()     { return encodedBrandCode; }
    public double getNormalizedLineTotal()  { return normalizedLineTotal; }

    // ** KNNClassifier ve DecisionTreeClassifier bu alias'ı kullanıyor **
    public int    getCityID()               { return encodedBrandCode; } // brandCode alias

    // ── Setter'lar (PreProcessor tarafından doldurulur) ────────────────── //
    public void setEncodedGender(int encodedGender)           { this.encodedGender = encodedGender; }
    public void setEncodedBrandCode(int encodedBrandCode)     { this.encodedBrandCode = encodedBrandCode; }
    public void setNormalizedLineTotal(double val)            { this.normalizedLineTotal = val; }

    @Override
    public String toString() {
        return "UserRecord{client=" + clientCode
                + ", gender=" + gender
                + ", total=" + lineNetTotal
                + ", brand=" + brandCode
                + ", category=" + category + "}";
    }
}
