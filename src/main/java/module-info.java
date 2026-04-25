module org.proje2.prolab2proje2 {
    requires javafx.controls;
    requires javafx.fxml;
    requires com.dlsc.formsfx;

    // Apache POI – xlsx okuma
    requires org.apache.poi.ooxml;
    requires org.apache.poi.poi;
    requires org.apache.logging.log4j;
    requires org.apache.logging.log4j.core;

    opens org.proje2.prolab2proje2 to javafx.fxml;
    exports org.proje2.prolab2proje2;

    exports org.proje2.prolab2proje2.controller;
    opens  org.proje2.prolab2proje2.controller to javafx.fxml;

    exports org.proje2.prolab2proje2.data;
    opens  org.proje2.prolab2proje2.data to javafx.fxml;

    exports org.proje2.prolab2proje2.core;
    exports org.proje2.prolab2proje2.alghorithm;
    exports org.proje2.prolab2proje2.eval;
    exports org.proje2.prolab2proje2.model;
}