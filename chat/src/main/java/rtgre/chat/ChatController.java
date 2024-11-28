package rtgre.chat;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;

import java.net.URL;
import java.util.Date;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.regex.Pattern;

public class ChatController implements Initializable {
    public MenuItem hostAddMenuItem;
    public MenuItem avatarMenuItem;
    public GridPane aboutMenuItem;
    public ComboBox<String> hostComboBox;
    public TextField loginTextField;
    public ToggleButton connectionButton;
    public ImageView avatarImageView;
    public SplitPane exchangeSplitPane;
    public ListView postListView;
    public ListView roomsListView;
    public ListView contactListView;
    public TextField messageTextField;
    public Button sendButton;
    public Label statusLabel;
    public Label dateTimeLabel;
    private static final Pattern LOGIN_PATTERN = Pattern.compile("^([a-z][a-z0-9]{2,7})$");
    private static final Pattern SPECIAL_PATTERN = Pattern.compile("[!@#$%&*()_+=|<>?{}\\[\\]/\\\\~-]");
    @FXML
    private Label welcomeText;

    @FXML
    protected void onHelloButtonClick() {
        welcomeText.setText("Welcome to JavaFX Application!");
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        ChatApplication.LOGGER.info("Initialisation de l'interface graphique");
        Image image = new Image(Objects.requireNonNull(ChatController.class.getResourceAsStream("anonymous.png")));
        this.avatarImageView.setImage(image); // Icone de login

        Thread dateThread = new Thread(() -> { // Affichage date
            try {
                datetimeLoop();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        });
        dateThread.setDaemon(true);
        dateThread.start();

        // Liste des serveurs
        this.hostComboBox.getItems().addAll("localhost:2024");
        hostComboBox.setValue("localhost:2024");

        // Adaptation du status au serveur
        this.statusLabel.setText(this.statusLabel.getText() + " to " + this.hostComboBox.getValue());
    }
    public void run() throws InterruptedException { // Méthode qui permet d'utiliser start
        datetimeLoop();
    }
    public void datetimeLoop() throws InterruptedException {
        while (true) {
            String datetime = "%1$ta %1$te %1$tb %1$tY - %1$tR".formatted(new Date());
            // ChatApplication.LOGGER.info(datetime); debug only
            Platform.runLater(() -> dateTimeLabel.setText(datetime));
            try {
                Thread.sleep(60000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

    }
}