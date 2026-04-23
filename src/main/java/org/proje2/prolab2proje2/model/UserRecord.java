package org.proje2.prolab2proje2.model;

public class UserRecord {
    private String clientCode;
    private String gender;
    private double lineNetTotal;
    private String brand;
    private String brandCode;
    private String category;

    // Encoding sonrası sayısal değerler (PreProcessor tarafından doldurulur)
    private double genderEncoded;
    private double brandCodeEncoded;
    private double lineNetTotalNormalized;

    // Constructor
    public UserRecord(String clientCode, String gender, double lineNetTotal,
                      String brand, String brandCode, String category) {
        this.clientCode = clientCode;
        this.gender = gender;
        this.lineNetTotal = lineNetTotal;
        this.brand = brand;
        this.brandCode = brandCode;
        this.category = category;
    }

    // Getters
    public String getClientCode()       { return clientCode; }
    public String getGender()           { return gender; }
    public double getLineNetTotal()     { return lineNetTotal; }
    public String getBrand()            { return brand; }
    public String getBrandCode()        { return brandCode; }
    public String getCategory()         { return category; }
    public double getGenderEncoded()    { return genderEncoded; }
    public double getBrandCodeEncoded() { return brandCodeEncoded; }
    public double getLineNetTotalNormalized() { return lineNetTotalNormalized; }

    // Setters (sadece encoded alanlar için)
    public void setGenderEncoded(double genderEncoded) {
        this.genderEncoded = genderEncoded;
    }
    public void setBrandCodeEncoded(double brandCodeEncoded) {
        this.brandCodeEncoded = brandCodeEncoded;
    }
    public void setLineNetTotalNormalized(double lineNetTotalNormalized) {
        this.lineNetTotalNormalized = lineNetTotalNormalized;
    }

    @Override
    public String toString() {
        return "UserRecord{" +
                "clientCode='" + clientCode + '\'' +
                ", gender='" + gender + '\'' +
                ", lineNetTotal=" + lineNetTotal +
                ", brand='" + brand + '\'' +
                ", brandCode='" + brandCode + '\'' +
                ", category='" + category + '\'' +
                '}';
    }
}
