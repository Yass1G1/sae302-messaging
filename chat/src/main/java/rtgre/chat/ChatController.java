package rtgre.chat;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.embed.swing.SwingFXUtils;
import javafx.event.ActionEvent;
import javafx.event.Event;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;
import net.synedra.validatorfx.Check;
import net.synedra.validatorfx.Validator;
import rtgre.chat.graphisme.ContactListViewCell;
import rtgre.chat.graphisme.PostListViewCell;
import rtgre.modeles.Contact;
import rtgre.modeles.ContactMap;
import rtgre.modeles.Message;
import rtgre.modeles.Post;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.Date;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.regex.Matcher;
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
    public ListView contactsListView;
    public TextField messageTextField;
    public Button sendButton;
    public Label statusLabel;
    public Label dateTimeLabel;

    private ObservableList<Contact> contactsObservableList = FXCollections.observableArrayList();
    private ObservableList<Post> postsObservableList = FXCollections.observableArrayList();
    private static final Pattern LOGIN_PATTERN = Pattern.compile("^([a-z][a-z0-9]{2,7})$");
    private static final Pattern SPECIAL_PATTERN = Pattern.compile("[!@#$%&*()_+=|<>?{}\\[\\]/\\\\~-]");
    @FXML
    private Label welcomeText;

    private Validator validatorLogin = new Validator();
    private Contact contact;
    private ContactMap contactMap = new ContactMap();

    public ContactMap getContactsMap() {
        return contactMap;
    }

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

        validatorLogin.createCheck()
                .dependsOn("login", loginTextField.textProperty())
                .withMethod(this::checkLogin)
                .decorates(loginTextField)
                .immediate();

        messageTextField.setDisable(true);
        sendButton.setDisable(true);

        // Callbacks
        avatarMenuItem.setOnAction(this::handleAvatarChange);
        avatarImageView.setOnMouseClicked(this::handleAvatarChange);

        contactsListView.setItems(contactsObservableList);
        postListView.setItems(postsObservableList);

        Contact riri = new Contact(
                "riri",
                false,
                new File(Objects.requireNonNull(getClass().getResource("banque_avatars.png")).getFile()
                ));
        Contact fifi = new Contact(
                "fifi",
                false,
                new File(Objects.requireNonNull(getClass().getResource("banque_avatars.png")).getFile()
                ));

        contactsObservableList.add(riri);
        contactsObservableList.add(fifi);

        contactsListView.setCellFactory(contactListView -> new ContactListViewCell());
        postListView.setCellFactory(postListView -> new PostListViewCell(this));

        contactMap.add(riri);
        contactMap.add(fifi);

        // ### TEMPORARY MODIFICATION ###
        ChatApplication.LOGGER.info("Liste contacts : " + getContactsMap());
        loginTextField.setText("riri");
        connectionButton.fire();
        //getSelectedContactLogin();
        // ### TEMPORARY MODIFICATION ###

        contactsListView.getSelectionModel().selectedItemProperty().addListener(
                (observableValue, previous, selected) -> handleContactSelection((Contact) selected));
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

    private void checkLogin(Check.Context context) {
        Matcher loginMatcher = LOGIN_PATTERN.matcher(loginTextField.getText());
        if (!loginMatcher.matches()) {
            if (loginTextField.getText().equals("")) {
                context.error("Login cannot be empty");
            }
            else {
                context.error("Invalid login");
            }
        }
        if ("system".equalsIgnoreCase(loginTextField.getText())) {
            context.error("Login 'system' not allowed");
        }

        // Deactivate button if login pattern not respected
        connectionButton.disableProperty().bind(validatorLogin.containsErrorsProperty());
    }

    public Contact getContact() {
        return contact;
    }

    public void handleConnection(ActionEvent actionEvent) {
        java.awt.Image avt = SwingFXUtils.fromFXImage(this.avatarImageView.getImage(), null);
        this.contact = new Contact(loginTextField.getText(), avt);
        if (!(contactMap.containsKey(this.contact.getLogin()))) {
            contactMap.add(this.contact);
            ChatApplication.LOGGER.info("Contact crée : " + this.contact);
        } else {
            ChatApplication.LOGGER.info("Contact " + this.contact + " déjà existant !");
        }

        // handle no-modification policy once connected
        loginTextField.setDisable(true);
        avatarImageView.setDisable(true);

        messageTextField.setDisable(false);
        sendButton.setDisable(false);

        connectionButton.setText("Déconnexion");


    }

    public void handleAvatarChange(Event event) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Choisir un avatar");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg")
        );
        File selectedFile = fileChooser.showOpenDialog(avatarImageView.getScene().getWindow()); // for clean integration
        if (selectedFile != null) {
            // get "selectedFile" file path
            Image img = new Image(selectedFile.toURI().toString()); // toURI cuz TP5 2.3 file chooser
            avatarImageView.setImage(img);
        }
    }

    public String getSelectedContactLogin() throws IOException {
        Object selectedItem = contactsListView.getSelectionModel().getSelectedItem();
        if (selectedItem != null) {
            ChatApplication.LOGGER.info("Selected contact : " + selectedItem);
            return selectedItem.toString().substring(1); // to remove "@"
        } else {
            ChatApplication.LOGGER.info("No selected Contact");
            return null;
        }
    }

    public void onActionSend(ActionEvent actionEvent) throws IOException {
            String selectedContact = getSelectedContactLogin();
            if (selectedContact != null) {
                Message message = new Message(selectedContact ,messageTextField.getText());
                ChatApplication.LOGGER.info("Sending message : " + message);
            } else {
                ChatApplication.LOGGER.info("Cannot send message : No contact selected !");
            }
    }

    void handleContactSelection(Contact contactSelected) {
        if (contactSelected != null) {
            ChatApplication.LOGGER.info("Clic sur " + contactSelected);
            Post welcome = new Post("System", contactSelected.getLogin(),
                    "Bienvenu dans la discussion avec " + contactSelected.getLogin());
            postsObservableList.add(welcome);
            postListView.refresh();

        }
    }


}