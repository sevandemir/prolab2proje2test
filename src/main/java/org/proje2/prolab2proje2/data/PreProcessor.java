package org.proje2.prolab2proje2.data;

import java.util.*;

/**
 * Ham veri üzerinde üç temel ön işlem adımını uygular:
 * <ol>
 *   <li>Veri temizleme  : null/geçersiz kayıtları siler</li>
 *   <li>Encoding        : Cinsiyet → 0/1, BrandCode → int</li>
 *   <li>Normalizasyon   : lineNetTotal → [0,1] (Min-Max)</li>
 * </ol>
 */
public class PreProcessor {

    // brandCode → int eşlemesi (dinamik olarak doldurulur)
    private Map<String, Integer> brandCodeMap;
    private int nextBrandId = 1;

    public PreProcessor() {
        brandCodeMap = new HashMap<>();
    }

    // ------------------------------------------------------------------ //
    //  1. Veri Temizleme
    // ------------------------------------------------------------------ //

    /**
     * Eksik/geçersiz alanı olan kayıtları listeden çıkarır.
     * Geçersiz sayılan kayıtlar:
     * - category null
     * - gender null veya "E"/"K" dışında bir değer
     * - lineNetTotal <= 0
     * - brandCode null/boş
     */
    public void dataCleaner(ArrayList<UserRecord> list) {
        if (list.isEmpty()) return;
        Iterator<UserRecord> it = list.iterator();
        while (it.hasNext()) {
            UserRecord r = it.next();
            boolean valid =
                    r.getCategory()  != null && !r.getCategory().isBlank()  &&
                    r.getGender()    != null &&
                   (r.getGender().equalsIgnoreCase("E") || r.getGender().equalsIgnoreCase("K")) &&
                    r.getLineNetTotal() > 0  &&
                    r.getBrandCode() != null && !r.getBrandCode().isBlank();
            if (!valid) it.remove();
        }
    }

    // ------------------------------------------------------------------ //
    //  2a. Cinsiyet Encoding  (K→0, E→1)
    // ------------------------------------------------------------------ //

    public void genderEncoder(ArrayList<UserRecord> list) {
        for (UserRecord r : list) {
            if (r.getGender() == null) continue;
            if (r.getGender().equalsIgnoreCase("K")) {
                r.setEncodedGender(0);
            } else if (r.getGender().equalsIgnoreCase("E")) {
                r.setEncodedGender(1);
            }
        }
    }

    // ------------------------------------------------------------------ //
    //  2b. BrandCode Encoding  (string → int ID)
    // ------------------------------------------------------------------ //

    /**
     * Her benzersiz brandCode'a artan bir tam sayı ID'si atar.
     * Aynı brandCode her zaman aynı ID'yi alır (harita üzerinden).
     */
    public void brandCodeEncoder(ArrayList<UserRecord> list) {
        for (UserRecord r : list) {
            String bc = r.getBrandCode();
            if (bc == null || bc.isBlank()) continue;
            brandCodeMap.computeIfAbsent(bc, k -> nextBrandId++);
            r.setEncodedBrandCode(brandCodeMap.get(bc));
        }
    }

    /**
     * Alias – eski kod cityEncoder adını kullanıyordu.
     * Geriye dönük uyumluluk için burada tutulur.
     */
    public void cityEncoder(ArrayList<UserRecord> list) {
        brandCodeEncoder(list);
    }

    // ------------------------------------------------------------------ //
    //  3. Min-Max Normalizasyon  (lineNetTotal → [0,1])
    // ------------------------------------------------------------------ //

    public void normalizeData(ArrayList<UserRecord> list) {
        if (list.isEmpty()) return;

        double max = Double.MIN_VALUE;
        double min = Double.MAX_VALUE;

        for (UserRecord r : list) {
            double v = r.getLineNetTotal();
            if (v > max) max = v;
            if (v < min) min = v;
        }

        for (UserRecord r : list) {
            if (max == min) {
                r.setNormalizedLineTotal(0.0);
            } else {
                r.setNormalizedLineTotal((r.getLineNetTotal() - min) / (max - min));
            }
        }
    }

    // ------------------------------------------------------------------ //
    //  Ek bilgi
    // ------------------------------------------------------------------ //

    /** Kaç benzersiz marka kodu encode edildi? */
    public int getBrandCount() { return brandCodeMap.size(); }

    /** BrandCode haritasına erişim (UI'da bilgilendirme için) */
    public Map<String, Integer> getBrandCodeMap() {
        return Collections.unmodifiableMap(brandCodeMap);
    }
}
