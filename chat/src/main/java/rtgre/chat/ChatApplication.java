package rtgre.chat;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;
import java.util.logging.*;

public class ChatApplication extends Application {
    public static void main(String[] args) {
        launch();
    }

    // LOGGER
    public static final Logger LOGGER = Logger.getLogger(ChatApplication.class.getCanonicalName());


    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(ChatApplication.class.getResource("chat-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load());
        stage.setTitle("Chat @chouitiyassine (B2G1)");
        stage.getIcons().add(new Image(Objects.requireNonNull(ChatApplication.class.getResourceAsStream("rt.png"))));
        stage.setScene(scene);
        stage.show();

    }

    /**
     * Permet de lire le fichier de configuration de la journalisation et de l'invoquer
     */
    static {
        try {
            InputStream is = ChatApplication.class.getResource("logging.properties").openStream();
            LogManager.getLogManager().readConfiguration(is);
        } catch (Exception e) {
            LOGGER.log(Level.INFO, "Cannot read configuration file", e);
        }
    }
}