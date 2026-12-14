module com.example.football {
    requires javafx.controls;
    requires javafx.fxml;
    exports com.example.football;
    opens com.example.football to javafx.fxml;
}
