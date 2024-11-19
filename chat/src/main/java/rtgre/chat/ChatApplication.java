package rtgre.chat;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.InputStream;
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
        Scene scene = new Scene(fxmlLoader.load(), 400, 300);
        stage.setTitle("Chat @chouitiyassine (B1G2)");
        stage.setScene(scene);
        stage.show();
    }


    static {
        try {
            InputStream is = ChatApplication.class.getClassLoader()
                    .getResource("logging.properties").openStream();
            LogManager.getLogManager().readConfiguration(is);
        } catch (Exception e) {
            LOGGER.log(Level.INFO, "Cannot read configuration file", e);
        }
    }
}