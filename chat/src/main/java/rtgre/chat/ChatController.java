package rtgre.chat;

import javafx.application.Platform;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.embed.swing.SwingFXUtils;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;
import net.synedra.validatorfx.Check;
import net.synedra.validatorfx.Validator;
import org.json.JSONObject;
import rtgre.chat.graphisme.ContactListViewCell;
import rtgre.chat.graphisme.PostListViewCell;
import rtgre.chat.net.ChatClient;
import rtgre.modeles.*;
import rtgre.server.ChatServer;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.Date;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.UUID;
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
    public ListView<Post> postsListView;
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

    private ChatClient client = null;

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

        //offlineSetup();

        // Callbacks
        avatarMenuItem.setOnAction(this::handleAvatarChange);
        avatarImageView.setOnMouseClicked(this::handleAvatarChange);

        contactsListView.setItems(contactsObservableList);
        postsListView.setItems(postsObservableList);

        initContactListView();

        contactsListView.setCellFactory(contactListView -> new ContactListViewCell());
        postsListView.setCellFactory(postListView -> new PostListViewCell(this));

        // ### TEMPORARY MODIFICATION ###
        ChatApplication.LOGGER.info("Liste contacts : " + getContactsMap());
        loginTextField.setText("riri");
        //connectionButton.fire();
        //getSelectedContactLogin();
        // ### TEMPORARY MODIFICATION ###

        contactsListView.getSelectionModel().selectedItemProperty().addListener(
                (observableValue, previous, selected) -> handleContactSelection((Contact) selected));

        ObservableValue<Boolean> canSendCondition = connectionButton.selectedProperty().not()
                .or(contactsListView.getSelectionModel().selectedItemProperty().isNull());
        sendButton.disableProperty().bind(canSendCondition);
        messageTextField.disableProperty().bind(canSendCondition);
    }

    public void run() throws InterruptedException { // Méthode qui permet d'utiliser start
        datetimeLoop();
    }

    public void initContactListView() {
        Contact riri = new Contact(
                "riri",
                false,
                new File(Objects.requireNonNull(getClass().getResource("banque_avatars.png")).getFile()
                ));
        Contact fifi = new Contact(
                "fifi",
                true,
                new File(Objects.requireNonNull(getClass().getResource("banque_avatars.png")).getFile()
                ));
        contactMap.add(riri);
        contactMap.add(fifi);

        contactsObservableList.add(riri);
        contactsObservableList.add(fifi);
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

    private final Pattern hostPortPattern = Pattern.compile("^([-.a-zA-Z0-9]+)(?::([0-9]{1,5}))?$");

    public void handleConnection(ActionEvent actionEvent) throws IOException {
        // avatar retrieving
        java.awt.Image avt = SwingFXUtils.fromFXImage(this.avatarImageView.getImage(), null);

        if (connectionButton.isSelected()) {
            // ip:port retrieving
            Matcher matcher = hostPortPattern.matcher(hostComboBox.getValue());
            String host = "";
            if (matcher.matches()) { // MOST IMPORTANT THING IN 2025 (otherwise no-sense crash)
                host = matcher.group(1);
            } else {
                ChatApplication.LOGGER.info("No Combo ip:port found :(");
            }
            int port = (matcher.group(2) != null) ? Integer.parseInt(matcher.group(2)) : 2024;

            // verify connection status
            if (initConnection(host, port, this)) { // if connected
                clearLists();

                // create current user contact
                this.contact = new Contact(loginTextField.getText(), avt);

                // duplicate contact verification
                if (!(contactMap.containsKey(this.contact.getLogin()))) {
                    contactMap.add(this.contact);
                    // initContactListView();
                    ChatApplication.LOGGER.info("Contact crée : " + this.contact);
                } else {
                    ChatApplication.LOGGER.info("Contact " + this.contact + " déjà existant !");
                }
                this.contact.setConnected(true);

                Thread receiveLoop = new Thread(client::receiveLoop) ;
                // receiveLoop.setDaemon(true);
                receiveLoop.start();
                client.sendAuthEvent(this.contact);
                client.sendEvent(new Event(Event.LIST_CONTACTS, this.contact.toJsonObject()));

                statusLabel.setText("Connected to " + loginTextField.getText() + "@" + host + ":" + port);

                // handle "no-modification policy" once connected
                loginTextField.setDisable(true);
                avatarImageView.setDisable(true);

                connectionButton.setText("Déconnexion");

            } else { // error : cannot connect
                ChatApplication.LOGGER.info("Cannot connect to remote host");
                alertError();
                offlineSetup();
            }

        } else {
            client.sendQuitEvent(this.contact);
            offlineSetup();
        }
    }

    /*
        Set interface element as should when offline state
     */
    public void offlineSetup() {
        clearLists();
        connectionButton.arm();
        connectionButton.disarm();


        if (this.client.isConnected()) {
            this.contact.setConnected(false);
            this.client.close();
        }

        statusLabel.setText("Not connected");

        loginTextField.setDisable(false);
        avatarImageView.setDisable(false);

        //messageTextField.setDisable(true);
        //sendButton.setDisable(true);

        connectionButton.setText("Connexion");
    }

    public void alertError() {
        // Alert pop-up
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Erreur !");
        alert.setHeaderText(null);
        alert.setContentText("La connnexion n'a pas pu être effectué");
        alert.showAndWait();
    }

    private boolean initConnection(String host, int port, ChatController listener) throws IOException {
        // instance new ChatClient with ip:port
        client = new ChatClient(host, port, listener);
        return client.isConnected();
    }


    private void clearLists() {
        contactsObservableList.clear();
        postsObservableList.clear();
        contactMap.clear();
        postsListView.refresh();
        contactsListView.refresh();
    }

    public void handleAvatarChange(javafx.event.Event mouseEvent) {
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
        contactsListView.refresh();
        // ChatApplication.LOGGER.info("contactsListView" + contactsListView.getItems());
        // ChatApplication.LOGGER.info("contactObservable" + contactsObservableList);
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
            String contactSelected = getSelectedContactLogin();
            if (contactSelected != null && !messageTextField.getText().isEmpty()) {
                Message message = new Message(contactSelected, messageTextField.getText());
                ChatApplication.LOGGER.info("Sending message : " + message);
                sendMessageEvent(message);
                messageTextField.clear();
            } else {
                ChatApplication.LOGGER.info("Cannot send message : No contact selected !");
            }
    }

    public void sendMessageEvent(Message msg) {
        JSONObject msgObj = msg.toJsonObject();
        Event msgEvent = new Event(Event.MESG, msgObj);
        client.sendEvent(msgEvent);
    }

    void handleContactSelection(Contact contactSelected) {
        if (contactSelected != null) {
            postsObservableList.clear();
            ChatApplication.LOGGER.info("Clic sur " + contactSelected);
            Post welcome = new Post("System", contactSelected.getLogin(),
                    "Bienvenu dans la discussion avec " + contactSelected.getLogin());
            postsObservableList.add(welcome);
            client.sendListPostsEvent(0, contactSelected.getLogin());
            postsListView.refresh();
        }
    }

    public void handleEvent(Event event) {
        String messageType = event.getType(); // Get message type (AUTH, QUIT etc...)
        if (messageType.equals(Event.CONT)) {
            handleContEvent(event);
        }
        else if (messageType.equals(Event.POST)) {
            JSONObject msgObj = event.getContent();
            UUID id = UUID.fromString(msgObj.getString("id"));
            long timestamp = msgObj.getLong("timestamp");
            String from = msgObj.getString("from");
            String to = msgObj.getString("to");
            String body = msgObj.getString("body");

            Post postEvent = new Post(id, timestamp, from, to, body);
            handlePostEvent(postEvent);
        }
        else {
            ChatApplication.LOGGER.info("Event type : " + messageType + " -> Closing connection");
            client.close();
        }
    }

    public void handlePostEvent(Post postEvent) {
        try {
            if (postEvent.getTo().equals(getSelectedContactLogin()) && !postsObservableList.contains(postEvent)) {
                postsObservableList.add(postEvent);
                postsListView.refresh();
            }
        } catch (IOException e) {
            ChatApplication.LOGGER.info("Error while retrieving selected contact");
        }

    }

    public void handleContEvent(Event event) {
        String login = event.getContent().getString("login");
        boolean connected = event.getContent().getBoolean("connected");

        if (contactMap.containsKey(login)) { // Contact IS already is database
            contactMap.get(login).setConnected(true);
            ChatApplication.LOGGER.info(contactMap.get(login) + " s\'est connecté !");
            contactsListView.refresh();
        }
        else { // Contact ISN'T in database
            File banque = new File(Objects.requireNonNull(getClass().getResource("banque_avatars.png")).getFile()
            );
            Contact newContact = new Contact(login, connected, banque);
            contactMap.add(newContact);
            contactsObservableList.add(newContact);
            ChatApplication.LOGGER.info("Contact crée: " + newContact + " a été ajouté à la liste  !");
        }
    }

}