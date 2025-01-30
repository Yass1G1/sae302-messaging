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
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;
import net.synedra.validatorfx.Check;
import net.synedra.validatorfx.Validator;
import org.json.JSONObject;
import rtgre.chat.graphisme.ContactListViewCell;
import rtgre.chat.graphisme.PostListViewCell;
import rtgre.chat.graphisme.RoomListViewCell;
import rtgre.chat.net.ChatClient;
import rtgre.modeles.*;
import rtgre.modeles.UnreadCount;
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
    public ListView<Room> roomsListView;
    public ListView<Contact> contactsListView;
    public TextField messageTextField;
    public Button sendButton;
    public Label statusLabel;
    public Label dateTimeLabel;

    private ObservableList<Contact> contactsObservableList = FXCollections.observableArrayList();
    private ObservableList<Post> postsObservableList = FXCollections.observableArrayList();
    private ObservableList<Room> roomsObservableList = FXCollections.observableArrayList();
    private static final Pattern LOGIN_PATTERN = Pattern.compile("^([a-z][a-z0-9]{2,7})$");
    private static final Pattern SPECIAL_PATTERN = Pattern.compile("[!@#$%&*()_+=|<>?{}\\[\\]/\\\\~-]");
    @FXML
    private Label welcomeText;

    private Validator validatorLogin = new Validator();

    private Contact contact;
    public Contact getContact() { return contact; }

    private ContactMap contactMap = new ContactMap();
    public ContactMap getContactsMap() {return this.contactMap; }

    private Room currentRoom;
    public Room getCurrentRoom() { return this.currentRoom; }

    private Contact selectedContact;
    public Contact selectedContact() { return this.selectedContact; }

    private ChatClient client = null;

    @FXML
    protected void onHelloButtonClick() {
        welcomeText.setText("Welcome to JavaFX Application!");
    }

    /**
     * Méthode d'initialisation appelé lors du démarre de l'application.
     * Défini les variables nécéssaire à son fonctionnement et démarre les différents threads
     * @param url
     * @param resourceBundle
     */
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
        roomsListView.setItems(roomsObservableList);

        initContactListView();

        // Liaison des vues graphiques des listes aux classes modélisant leur cellule respectives
        contactsListView.setCellFactory(contactListView -> new ContactListViewCell());
        postsListView.setCellFactory(postListView -> new PostListViewCell(this));
        roomsListView.setCellFactory(roomListView -> new RoomListViewCell());

        // ### TEMPORARY MODIFICATION ###
        //ChatApplication.LOGGER.info("Liste contacts : " + getContactsMap());
        //loginTextField.setText("riri");
        //connectionButton.fire();
        //getSelectedContactLogin();
        // ### TEMPORARY MODIFICATION ###

        contactsListView.getSelectionModel().selectedItemProperty().addListener(
                (observableValue, previous, selected) -> handleContactSelection((Contact) selected));
        roomsListView.getSelectionModel().selectedItemProperty().addListener(
                (observableValue, previous, selected) -> handleRoomSelection((Room) selected));

        ObservableValue<Boolean> canSendCondition = connectionButton.selectedProperty().not()
                .or(contactsListView.getSelectionModel().selectedItemProperty().isNull())
                .and(roomsListView.getSelectionModel().selectedItemProperty().isNull());

        sendButton.disableProperty().bind(canSendCondition);
        messageTextField.disableProperty().bind(canSendCondition);

    }

    public void run() throws InterruptedException { // Méthode qui permet d'utiliser start
        datetimeLoop();
    }

    /**
     * Instancie 2 contacts (fifi et riri) et les ajoutes à l'annuaire ContactMap ainsi qu'à la liste "observable"
     */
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

    /**
     * Méthode qui permet d'afficher la date et de la mettre à jour automatiquement toutes les minutes
     * @throws InterruptedException si un problème survient lors de l'attente
     */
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

    /**
     * Méthode qui vérfiie si le nom d'utilisateur respecte bien les normes orthographiques imposées.
     * @param context ?
     */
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

    private final Pattern hostPortPattern = Pattern.compile("^([-.a-zA-Z0-9]+)(?::([0-9]{1,5}))?$");

    /**
     * Méthode invoqué lors du clic sur le bouton "Connexion"
     * Appelle toutes les autres méthodes (authentification, liste des contacts...)
     * @param actionEvent Action de l'utilisateur (ici : un clic)
     * @throws IOException ?
     */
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

                client.sendAuthEvent(this.contact); // Authentication
                client.sendEvent(new Event(Event.LIST_CONTACTS, this.contact.toJsonObject())); // List Contact
                client.sendEvent(new Event(Event.LIST_ROOMS, this.contact.toJsonObject())); // List Room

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

        } else if (this.contact != null) {
            client.sendQuitEvent(this.contact);
            offlineSetup();
        } else {
            offlineSetup();
        }
    }

    /**
     * Remet l'interface "par défaut"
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

    /**
     * Génère un message d'alerte et ouvre une fenêtre "pop-up"
     */
    public void alertError() {
        // Alert pop-up
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Erreur !");
        alert.setHeaderText(null);
        alert.setContentText("La connnexion n'a pas pu être effectué");
        alert.showAndWait();
    }

    /**
     * Ouvre la connection et instance un nouvel objet ChatClient
     * @param host l'hôte distante
     * @param port le port distant
     * @param listener l'objet ChatController qui "écoutera" les évènement
     * @return True ou False si le client est bien connecté
     * @throws IOException ?
     */
    private boolean initConnection(String host, int port, ChatController listener) throws IOException {
        // instance new ChatClient with ip:port
        client = new ChatClient(host, port, listener);
        return client.isConnected();
    }

    /**
     * Méthode qui remet à zero toutes les listes et rafraichi l'interface graphique
     */
    private void clearLists() {
        contactsObservableList.clear();
        postsObservableList.clear();
        contactMap.clear();
        roomsObservableList.clear();
        postsListView.refresh();
        contactsListView.refresh();
    }

    /**
     * Gère le changement d'avatar en ouvrant une fenêtre pour choisir une image
     * @param mouseEvent Evènement de souris
     */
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

    /**
     * Récupère et retourne le client sélectionné dans la liste graphique des clients
     * @return le contact sélectionné
     * @throws IOException
     */
    public String getSelectedContactLogin() throws IOException {
        //roomsListView.getSelectionModel().clearSelection();
        //roomsListView.refresh();
        contactsListView.refresh();
        Contact selectedItem = contactsListView.getSelectionModel().getSelectedItem();
        this.selectedContact = selectedItem;
        this.currentRoom = null;
        if (selectedItem != null) {
            ChatApplication.LOGGER.info("Selected contact : " + this.selectedContact);
            //this.selectedContact.getUnreadCount().setUnreadCount(0);
            contactsListView.refresh();
            return selectedItem.toString().substring(1); // to remove "@"
        } else {
            ChatApplication.LOGGER.info("No selected Contact");
            return null;
        }
    }

    /**
     * Récupère et retourne le salon sélectionné depuis la liste graphique des salons
     * @return
     * @throws IOException
     */
    public String getSelectedRoomName() throws IOException {
        //contactsListView.getSelectionModel().clearSelection();
        //contactsListView.refresh();
        roomsListView.refresh();
        this.currentRoom = roomsListView.getSelectionModel().getSelectedItem();
        Object selectedItem = roomsListView.getSelectionModel().getSelectedItem();
        if (selectedItem != null) {
            ChatApplication.LOGGER.info("Selected room : " + selectedItem);
            //this.currentRoom.getUnreadCount().setUnreadCount(0);
            roomsListView.refresh();
            return selectedItem.toString();
        } else {
            ChatApplication.LOGGER.info("No selected Room");
            return null;
        }
    }

    /**
     * Méthode qui gère l'envoi des messages à un contact/salon
     * @param actionEvent Evènement "clic" sur le bouton (envoyer)
     * @throws IOException
     */
    public void onActionSend(ActionEvent actionEvent) throws IOException {
        String contactSelected = getSelectedContactLogin();
        String roomSelected  = getSelectedRoomName();

            if (contactSelected != null && !messageTextField.getText().isEmpty()) { // Contact selection
                Message message = new Message(contactSelected, messageTextField.getText());
                ChatApplication.LOGGER.info("Sending message : " + message);
                sendMessageEvent(message);
                messageTextField.clear();
            }
            else if (roomSelected != null && !messageTextField.getText().isEmpty()) { // Room selection
                Message message = new Message(roomSelected, messageTextField.getText());
                ChatApplication.LOGGER.info("Sending message : " + message);
                sendMessageEvent(message);
                messageTextField.clear();
            } else {
                ChatApplication.LOGGER.info("Cannot send message : No contact or room selected !");
            }
    }

    /**
     * Envoi un évènement depuis un message
     * @param msg un message sous la forme "Message"
     */
    public void sendMessageEvent(Message msg) {
        JSONObject msgObj = msg.toJsonObject();
        Event msgEvent = new Event(Event.MESG, msgObj);
        client.sendEvent(msgEvent);
    }

    /**
     * Gère le changement de la liste des posts et l'envoi de message vers un contact
     * @param contactSelected un contact sous la forme "Contact"
     */
    void handleContactSelection(Contact contactSelected) {
        if (contactSelected != null) {
            postsObservableList.clear();
            ChatApplication.LOGGER.info("Clic sur " + contactSelected);
            Post welcome = new Post("System", contactSelected.getLogin(),
                    "Bienvenu dans la discussion avec " + contactSelected.getLogin());
            postsObservableList.add(welcome);
            if (this.client != null) {
                client.sendListPostsEvent(0, contactSelected.getLogin());
                postsListView.refresh();
            }
        }
    }

    /**
     * Gère l'affichage de la liste des posts lié au salon sélectionné
     * @param roomSelected le salon sélectionné
     */
    void handleRoomSelection(Room roomSelected) {
        if (roomSelected != null) {
            postsObservableList.clear();
            ChatApplication.LOGGER.finest("Clic sur " + roomSelected);
            this.currentRoom = roomSelected;
            this.selectedContact = null;
            Post welcome = new Post("System", this.currentRoom.toString(),
                    "Bienvenu dans le salon " + this.currentRoom.toString());
            postsObservableList.add(welcome);
            if (this.client != null) {
                client.sendListPostsEvent(0, this.currentRoom.toString());
                postsListView.refresh();
            }
        }
    }

    /**
     * Gère les évènements reçus et les traites en fonction de leur type
     * @param event l'évènement reçu
     */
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
        else if (messageType.equals(Event.ROOM)) {
            Room roomEvent = new Room(event.getContent().getString("roomName"));
            handleRoomEvent(roomEvent);
        }
        else {
            ChatApplication.LOGGER.info("Event type : " + messageType + " -> Closing connection");
            client.close();
        }
    }

    /**
     * Gère les évènements liés aux salons
     * @param roomSelected Salon sélectionné
     */
    public void handleRoomEvent(Room roomSelected) {
        try {
            roomsObservableList.add(roomSelected);
            roomsListView.refresh();
        } catch (Exception e) {
            ChatApplication.LOGGER.severe("Error while retreiving rooms list");
        }
    }

    /**
     * Gère les évènements liés aux posts
     * @param postEvent le post à traiter
     */
    public void handlePostEvent(Post postEvent) {
        try {
                // Room
            if (postEvent.getTo().startsWith("#")) {
                if ((postEvent.getTo().equals(getCurrentRoom().getRoomName()) && !postsObservableList.contains(postEvent))) {
                    ChatApplication.LOGGER.info("Adding message to postlist : " + postEvent);
                    postsObservableList.add(postEvent);
                    //this.currentRoom.getUnreadCount().incrementUnreadCount();
                    postsListView.refresh();
                }
                // Contact
            } else if ((postEvent.getTo().equals(getSelectedContactLogin()) && !postsObservableList.contains(postEvent))) {
                ChatApplication.LOGGER.info("Adding message to postlist : " + postEvent);
                postsObservableList.add(postEvent);
                //this.selectedContact.getUnreadCount().incrementUnreadCount();
                postsListView.refresh();
            }
        } catch (IOException e) {
            ChatApplication.LOGGER.info("Error while retrieving selected contact/room posts");
        }
    }

    /**
     * Gère les évènements de type "CONT" : (dé)connexions des contacts
     * @param event l'évènement
     */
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