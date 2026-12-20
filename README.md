# Battleship (Batalla Naval)

JavaFX game: a human player against the machine on two 10x10 boards.

## How to run
Run the `Launcher` class from IntelliJ (or `mvnw javafx:run`).

## How to play
1. Enter a nickname.
2. Drag your ships from the fleet panel to your position board (use the orientation button to rotate).
3. Press **Start game** and click cells on the machine board to shoot.
   Water ends your turn; hit or sunk lets you shoot again.
4. The game is saved after every move. On start you can continue the last game or begin a new one.

The checkbox *Show machine ships (verification)* is only available before the game starts.

## Project structure (MVC)
- Model: `model/Ship`, `model/Board`, `model/InvalidPlacementException`
- View: `hello-view.fxml` and the 2D shapes drawn by the controller (`shipPart`: triangle bow, rectangle body and a different detail for each ship type; X, bomb and flame marks)
- Controller: `HelloController`

## Design patterns
- Creational: Factory Method (`Ship.create`, `Ship.createFleet`)
- Structural: Facade (`GameStorage`)
- Behavioral: Strategy (`ShootingStrategy`, `RandomStrategy`)

## Files
- `saves/player.txt` (plain text): nickname, ships sunk, whose turn
- `saves/boards.ser` (serialized): human and machine boards

## Exceptions
- Custom checked: `InvalidPlacementException`
- Unchecked: `IllegalArgumentException` in `Board.shoot`
- Java checked: `IOException`, `ClassNotFoundException` in `GameStorage`
