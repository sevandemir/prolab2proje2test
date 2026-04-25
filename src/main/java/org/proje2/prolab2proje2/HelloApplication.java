package org.proje2.prolab2proje2;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class HelloApplication extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(
                HelloApplication.class.getResource("main-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 1100, 700);

        // Karanlık tema CSS (inline)
        scene.getRoot().setStyle("-fx-font-family: 'Segoe UI', 'Arial', sans-serif;");

        stage.setTitle("ML Sınıflandırıcı – KNN & Karar Ağacı");
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.setScene(scene);
        stage.show();
    }
}
