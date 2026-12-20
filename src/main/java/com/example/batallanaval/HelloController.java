package com.example.batallanaval;

import com.example.batallanaval.model.Board;
import com.example.batallanaval.model.Board.Result;
import com.example.batallanaval.model.GameStorage;
import com.example.batallanaval.model.InvalidPlacementException;
import com.example.batallanaval.model.RandomStrategy;
import com.example.batallanaval.model.Ship;
import com.example.batallanaval.model.ShootingStrategy;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Shape;
import javafx.util.Duration;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Controller of the Battleship game (the "C" of MVC).
 * <p>
 * The model lives in the {@code model} package, the view is
 * {@code hello-view.fxml} plus the 2D shapes drawn here.
 */
public class HelloController {

    private static final int CELL = 32;
    private static final String COLS = "ABCDEFGHIJ";

    @FXML private TextField nicknameField;
    @FXML private Button rotateButton;
    @FXML private Button startButton;
    @FXML private CheckBox teacherCheck;
    @FXML private GridPane positionGrid;
    @FXML private GridPane mainGrid;
    @FXML private FlowPane fleetBox;
    @FXML private Label statusLabel;
    @FXML private Label countLabel;

    private Board humanBoard;
    private Board machineBoard;
    private List<Ship> pending = new ArrayList<>();
    private boolean horizontal = true;
    private boolean started;
    private boolean humanTurn;
    private final ShootingStrategy strategy = new RandomStrategy();
    private PauseTransition machinePause;

    // ------------------------------------------------------------------
    // Start up
    // ------------------------------------------------------------------

    /**
     * Called once the window is visible. Asks the user whether to continue
     * the last saved game or to start a new one.
     */
    public void onShown() {
        if (GameStorage.exists()) {
            try {
                Board[] boards = GameStorage.loadBoards();
                List<String> player = GameStorage.loadPlayer();
                boolean finished = boards[0].allSunk() || boards[1].allSunk();
                if (!finished && askContinue()) {
                    restore(boards[0], boards[1], player.get(0), Boolean.parseBoolean(player.get(2)));
                    return;
                }
            } catch (IOException | ClassNotFoundException e) {
                statusLabel.setText("Could not read the saved game: " + e.getMessage());
            }
        }
        newGame();
    }

    private boolean askContinue() {
        ButtonType continueBtn = new ButtonType("Continue");
        ButtonType newBtn = new ButtonType("New game");
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "A saved game was found. Do you want to continue it?", continueBtn, newBtn);
        alert.setHeaderText("Welcome back");
        return alert.showAndWait().orElse(newBtn) == continueBtn;
    }

    /** Restores a saved game exactly as it was. */
    private void restore(Board human, Board machine, String nickname, boolean turn) {
        humanBoard = human;
        machineBoard = machine;
        started = true;
        humanTurn = turn;
        pending = new ArrayList<>();
        nicknameField.setText(nickname);
        teacherCheck.setSelected(false);
        lockSetup(true);
        refreshAll();
        if (humanTurn) {
            statusLabel.setText("Game restored. Your turn.");
        } else {
            statusLabel.setText("Game restored. Machine's turn...");
            machineTurn();
        }
    }

    /** Resets everything and prepares a new game (ship placement phase). */
    private void newGame() {
        if (machinePause != null) {
            machinePause.stop(); // cancel a pending machine shot from the previous game
        }
        humanBoard = new Board();
        machineBoard = new Board();
        machineBoard.placeRandomly(Ship.createFleet());
        pending = Ship.createFleet();
        started = false;
        humanTurn = true;
        horizontal = true;
        rotateButton.setText("Orientation: Horizontal");
        teacherCheck.setSelected(false);
        lockSetup(false);
        refreshAll();
        statusLabel.setText("Place your ships: drag them from the fleet panel to your board.");
    }

    /** Enables or disables the controls used only before the game starts. */
    private void lockSetup(boolean locked) {
        nicknameField.setDisable(locked);
        rotateButton.setDisable(locked);
        startButton.setDisable(locked);
        teacherCheck.setDisable(locked);
    }

    // ------------------------------------------------------------------
    // Button handlers
    // ------------------------------------------------------------------

    @FXML
    private void onRotate() {
        horizontal = !horizontal;
        rotateButton.setText("Orientation: " + (horizontal ? "Horizontal" : "Vertical"));
        refreshFleet();
    }

    @FXML
    private void onStart() {
        if (nicknameField.getText().trim().isEmpty()) {
            statusLabel.setText("Please enter a nickname first.");
            return;
        }
        if (!pending.isEmpty()) {
            statusLabel.setText("Place all your ships before starting.");
            return;
        }
        started = true;
        humanTurn = true;
        teacherCheck.setSelected(false);
        lockSetup(true);
        refreshAll();
        save();
        statusLabel.setText("Game started. Your turn: click a cell on the machine board.");
    }

    @FXML
    private void onNewGame() {
        newGame();
    }

    /** Shows or hides the machine ships (only enabled before the game starts). */
    @FXML
    private void onTeacherToggle() {
        refreshAll();
    }

    // ------------------------------------------------------------------
    // Game flow
    // ------------------------------------------------------------------

    /** Human shot on the machine board. */
    private void onCellClicked(int row, int col) {
        if (!started || !humanTurn || gameOver()) {
            return;
        }
        try {
            Result result = machineBoard.shoot(row, col);
            refreshAll();
            if (machineBoard.allSunk()) {
                finish("You win!");
            } else if (result == Result.WATER) {
                humanTurn = false;
                save();
                statusLabel.setText("Water at " + name(row, col) + ". Machine's turn...");
                machineTurn();
            } else {
                save();
                statusLabel.setText((result == Result.SUNK ? "Sunk" : "Hit") + " at "
                        + name(row, col) + ". Shoot again.");
            }
        } catch (IllegalArgumentException e) {
            statusLabel.setText(e.getMessage());
        }
    }

    /** Machine plays shot by shot (with a short pause) until it hits water. */
    private void machineTurn() {
        machinePause = new PauseTransition(Duration.millis(600));
        machinePause.setOnFinished(e -> {
            int[] shot = strategy.nextShot(humanBoard);
            Result result = humanBoard.shoot(shot[0], shot[1]);
            refreshAll();
            if (humanBoard.allSunk()) {
                finish("The machine wins.");
            } else if (result == Result.WATER) {
                humanTurn = true;
                save();
                statusLabel.setText("The machine shot water at " + name(shot[0], shot[1]) + ". Your turn.");
            } else {
                save();
                statusLabel.setText("The machine " + (result == Result.SUNK ? "sunk" : "hit")
                        + " your ship at " + name(shot[0], shot[1]) + ".");
                machineTurn();
            }
        });
        machinePause.play();
    }

    private void finish(String message) {
        humanTurn = false;
        save();
        statusLabel.setText(message + " Press 'New game' to play again.");
        Platform.runLater(() -> new Alert(Alert.AlertType.INFORMATION, message).showAndWait());
    }

    private boolean gameOver() {
        return humanBoard.allSunk() || machineBoard.allSunk();
    }

    /** Auto-save after every move (flat file + serialized boards). */
    private void save() {
        try {
            GameStorage.save(nicknameField.getText().trim(), machineBoard.sunkCount(),
                    humanTurn, humanBoard, machineBoard);
        } catch (IOException e) {
            statusLabel.setText("Could not save the game: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Ship placement (drag and drop)
    // ------------------------------------------------------------------

    private boolean dropShip(int index, int row, int col) {
        if (index < 0 || index >= pending.size()) {
            return false;
        }
        try {
            humanBoard.place(pending.get(index), row, col, horizontal);
            pending.remove(index);
            statusLabel.setText(pending.isEmpty()
                    ? "All ships placed. Enter your nickname and press Start."
                    : "Ship placed. " + pending.size() + " left.");
            Platform.runLater(this::refreshAll);
            return true;
        } catch (InvalidPlacementException e) {
            statusLabel.setText(e.getMessage());
            return false;
        }
    }

    private void setupDrop(StackPane cell, int row, int col) {
        cell.setOnDragOver(e -> {
            if (!started && e.getDragboard().hasString()) {
                e.acceptTransferModes(TransferMode.MOVE);
            }
            e.consume();
        });
        cell.setOnDragDropped(e -> {
            boolean done = false;
            if (!started && e.getDragboard().hasString()) {
                done = dropShip(Integer.parseInt(e.getDragboard().getString()), row, col);
            }
            e.setDropCompleted(done);
            e.consume();
        });
    }

    // ------------------------------------------------------------------
    // Drawing (2D shapes)
    // ------------------------------------------------------------------

    private void refreshAll() {
        drawBoard(positionGrid, humanBoard, true, false);
        drawBoard(mainGrid, machineBoard, teacherCheck.isSelected() && !started, true);
        refreshFleet();
        countLabel.setText("Ships sunk - you: " + machineBoard.sunkCount()
                + "/10 | machine: " + humanBoard.sunkCount() + "/10");
    }

    private void drawBoard(GridPane grid, Board board, boolean showShips, boolean isMain) {
        grid.getChildren().clear();
        for (int i = 0; i < Board.SIZE; i++) {
            grid.add(headerLabel(String.valueOf(COLS.charAt(i))), i + 1, 0);
            grid.add(headerLabel(String.valueOf(i + 1)), 0, i + 1);
        }
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                final int row = r;
                final int col = c;
                StackPane cell = createCell(board, r, c, showShips);
                if (isMain) {
                    cell.setOnMouseClicked(e -> onCellClicked(row, col));
                } else {
                    setupDrop(cell, row, col);
                }
                grid.add(cell, c + 1, r + 1);
            }
        }
    }

    private Label headerLabel(String text) {
        Label label = new Label(text);
        label.setPrefSize(CELL, CELL);
        label.setAlignment(Pos.CENTER);
        label.setStyle("-fx-font-weight: bold;");
        return label;
    }

    private StackPane createCell(Board board, int r, int c, boolean showShips) {
        StackPane cell = new StackPane();
        cell.setPrefSize(CELL, CELL);
        Rectangle water = new Rectangle(CELL, CELL, Color.CYAN);
        water.setStroke(Color.DARKCYAN);
        cell.getChildren().add(water);

        Ship ship = board.shipAt(r, c);
        if (ship != null && (showShips || board.isSunk(ship))) {
            cell.getChildren().add(shipPart(ship, partIndex(ship, r, c), ship.isHorizontal()));
        }
        if (board.isShot(r, c)) {
            cell.getChildren().add(markFor(board, ship));
        }
        return cell;
    }

    /** @return a filled rectangle at (x, y) */
    private Rectangle box(double x, double y, double w, double h, Color color) {
        Rectangle rect = new Rectangle(x, y, w, h);
        rect.setFill(color);
        return rect;
    }

    /** @return position (0 = bow) of the cell (r, c) inside the ship */
    private int partIndex(Ship ship, int r, int c) {
        for (int i = 0; i < ship.getSize(); i++) {
            if (ship.rowAt(i) == r && ship.colAt(i) == c) {
                return i;
            }
        }
        return 0;
    }

    /**
     * Draws one cell of a ship with 2D shapes. The first cell is the bow (a triangle),
     * the other cells are rectangles, and small details make each ship type different:
     * carrier = deck line + tower, submarine = conning tower, destroyer = cabin,
     * frigate = small boat with a round cabin.
     * The part is drawn horizontally and rotated 90 degrees for vertical ships.
     *
     * @param index position of the cell inside the ship (0 = bow)
     */
    private Node shipPart(Ship ship, int index, boolean horizontal) {
        int size = ship.getSize();
        Color color;
        if (size == 4) {
            color = Color.DIMGRAY;
        } else if (size == 3) {
            color = Color.DARKSLATEGRAY;
        } else if (size == 2) {
            color = Color.SLATEGRAY;
        } else {
            color = Color.SADDLEBROWN;
        }

        Shape hull;
        if (size == 1) {
            hull = new Polygon(2.0, 16.0, 9.0, 6.0, 30.0, 6.0, 30.0, 26.0, 9.0, 26.0);
        } else if (index == 0) {
            hull = new Polygon(32.0, 6.0, 32.0, 26.0, 4.0, 16.0); // bow: triangle
        } else {
            hull = box(0, 6, CELL, 20, color);                    // body
        }
        hull.setFill(color);

        Rectangle frame = new Rectangle(CELL, CELL, Color.TRANSPARENT); // keeps the part size fixed
        Group part = new Group(frame, hull);

        if (size == 4 && index > 0) {
            Line deck = new Line(3, 16, 29, 16);
            deck.setStroke(Color.WHITE);
            deck.getStrokeDashArray().addAll(5.0, 4.0);
            part.getChildren().add(deck);
        }
        if (size == 4 && index == 2) {
            part.getChildren().add(box(11, 9, 10, 7, Color.web("#222222")));
        }
        if (size == 3 && index == 1) {
            part.getChildren().add(box(11, 2, 10, 6, color));
        }
        if (size == 2 && index == 1) {
            part.getChildren().add(box(9, 10, 12, 8, Color.LIGHTGRAY));
        }
        if (size == 1) {
            part.getChildren().add(new Circle(18, 16, 4, Color.LIGHTGRAY));
        }

        if (!horizontal) {
            part.setRotate(90);
        }
        return part;
    }

    /** Water = red X, hit = bomb, sunk = flame. */
    private Node markFor(Board board, Ship ship) {
        if (ship == null) {
            Line a = new Line(0, 0, 16, 16);
            Line b = new Line(0, 16, 16, 0);
            a.setStroke(Color.RED);
            b.setStroke(Color.RED);
            a.setStrokeWidth(3);
            b.setStrokeWidth(3);
            return new Group(a, b);
        }
        if (board.isSunk(ship)) {
            Polygon flame = new Polygon(10.0, 0.0, 17.0, 9.0, 20.0, 17.0, 14.0, 24.0, 6.0, 24.0, 0.0, 17.0, 3.0, 9.0);
            flame.setFill(Color.ORANGERED);
            Polygon core = new Polygon(10.0, 8.0, 14.0, 14.0, 15.0, 19.0, 10.0, 23.0, 5.0, 19.0, 6.0, 14.0);
            core.setFill(Color.GOLD);
            return new Group(flame, core);
        }
        Circle bomb = new Circle(8, Color.BLACK);
        Circle spark = new Circle(7, -7, 3, Color.ORANGE);
        return new Group(bomb, spark);
    }

    /** Draws the ships that are still waiting to be placed. */
    private void refreshFleet() {
        fleetBox.getChildren().clear();
        for (int i = 0; i < pending.size(); i++) {
            final int index = i;
            Ship ship = pending.get(i);
            Pane box = horizontal ? new HBox() : new VBox();
            for (int k = 0; k < ship.getSize(); k++) {
                box.getChildren().add(shipPart(ship, k, horizontal));
            }
            Tooltip.install(box, new Tooltip(ship.getName() + " (" + ship.getSize() + ")"));
            box.setOnDragDetected(e -> {
                Dragboard db = box.startDragAndDrop(TransferMode.MOVE);
                ClipboardContent content = new ClipboardContent();
                content.putString(String.valueOf(index));
                db.setContent(content);
                e.consume();
            });
            fleetBox.getChildren().add(box);
        }
    }

    private String name(int row, int col) {
        return COLS.charAt(col) + String.valueOf(row + 1);
    }
}
