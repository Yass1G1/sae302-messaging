package rtgre.chat.graphisme;

import javafx.geometry.Pos;
import javafx.scene.control.ListCell;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import java.util.Random;

import rtgre.modeles.Contact;
import rtgre.modeles.Room;

import static rtgre.chat.ChatApplication.LOGGER;

public class RoomListViewCell extends ListCell<Room> {

    /**
     * Callback déclenchée à chaque modification d'un objet d'une liste d'observable.
     *
     * @param salon Le salon à mettre à jour
     * @param empty La liste de cellule doit-elle être complètement remise à zéro ?
     */
    @Override
    protected void updateItem(Room salon, boolean empty) {
        super.updateItem(salon, empty);
        if (empty) {
            setGraphic(null);
        }
        else {
            // Cas d'un salon
            updateRoom(salon);
        }
    }

    /**
     * Mise à jour de la cellule d'un salon.
     *
     * @param salon  Le salon à mettre à jour
     */
    private void updateRoom (Room salon) {
        LOGGER.finest("Mise à jour de " + salon);
        ImageView view = new ImageView();

        Text roomText = new Text(salon.getRoomName());
        Text firstLetter = new Text(salon.getRoomName().substring(1, 2)); // no "#"

        // Create a list of colors
        Color[] colorList = new Color[50];
        double r,g,b;
        Random rand = new Random();
        for (int i = 0; i < 50; i++) {
            r = rand.nextDouble(1);
            g = rand.nextDouble(1);
            b = rand.nextDouble(1);
            colorList[i] = new Color(r, g, b,1);
        }

        // Choose color based on name (as asked)
        Color randomColor = colorList[salon.hashCode() % colorList.length];

        // Créé un rectangle au bord arrondi de couleur aléatoire
        Rectangle rectangle = new Rectangle(15, 15, randomColor);
        rectangle.setArcHeight(8.0d);
        rectangle.setArcWidth(8.0d);
        rectangle.setOpacity(0.5);

        // Superpose le rectangle et un texte dans un même objet stack
        StackPane stack = new StackPane();
        stack.getChildren().addAll(rectangle, new Text(firstLetter.getText()));

        view.setOpacity(0.3);
        view.setFitWidth(15);
        view.setFitHeight(15);

        HBox temp = new HBox(stack, view, roomText);
        temp.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(temp, Priority.ALWAYS);
        //HBox hBox = new HBox(temp);
        temp.setSpacing(0); // set negative spacing if poossible 
        //hBox.setAlignment(Pos.CENTER_LEFT);


        setGraphic(temp);
    }
}
