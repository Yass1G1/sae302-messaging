module rtgre.chat {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.logging;
    requires java.desktop;
    requires net.synedra.validatorfx;
    requires javafx.swing;
    requires org.json;


    opens rtgre.chat to javafx.fxml;
    exports rtgre.chat;
    exports rtgre.modeles;
}