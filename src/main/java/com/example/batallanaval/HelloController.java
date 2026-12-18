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
        PauseTransition pause = new PauseTransition(Duration.millis(600));
        pause.setOnFinished(e -> {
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
        pause.play();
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
            Rectangle hull = new Rectangle(CELL - 6, CELL - 6, Color.DARKGRAY);
            hull.setArcWidth(8);
            hull.setArcHeight(8);
            hull.setStroke(Color.DIMGRAY);
            cell.getChildren().add(hull);
        }
        if (board.isShot(r, c)) {
            cell.getChildren().add(markFor(board, ship));
        }
        return cell;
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
            Pane box = horizontal ? new HBox(2) : new VBox(2);
            for (int k = 0; k < ship.getSize(); k++) {
                Rectangle part = new Rectangle(24, 24, Color.DARKGRAY);
                part.setArcWidth(6);
                part.setArcHeight(6);
                part.setStroke(Color.DIMGRAY);
                box.getChildren().add(part);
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
