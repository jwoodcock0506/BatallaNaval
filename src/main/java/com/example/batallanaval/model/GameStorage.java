package com.example.batallanaval.model;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Structural pattern (Facade): one simple entry point to the two kinds of files.
 * <ul>
 *   <li>Plain text file {@code player.txt}: nickname, ships sunk and whose turn it is.</li>
 *   <li>Serialized file {@code boards.ser}: the human board and the machine board.</li>
 * </ul>
 */
public class GameStorage {

    private static final Path DIR = Path.of("saves");
    private static final Path PLAYER_FILE = DIR.resolve("player.txt");
    private static final Path BOARD_FILE = DIR.resolve("boards.ser");

    private GameStorage() {
    }

    /** @return true if there is a saved game */
    public static boolean exists() {
        return Files.exists(PLAYER_FILE) && Files.exists(BOARD_FILE);
    }

    /**
     * Saves the game.
     *
     * @throws IOException if a file cannot be written
     */
    public static void save(String nickname, int shipsSunk, boolean humanTurn,
                            Board human, Board machine) throws IOException {
        Files.createDirectories(DIR);
        Files.write(PLAYER_FILE, List.of(nickname, String.valueOf(shipsSunk), String.valueOf(humanTurn)));
        try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(BOARD_FILE))) {
            out.writeObject(human);
            out.writeObject(machine);
        }
    }

    /**
     * @return the lines of the plain file: nickname, ships sunk, human turn
     * @throws IOException if the file cannot be read
     */
    public static List<String> loadPlayer() throws IOException {
        return Files.readAllLines(PLAYER_FILE);
    }

    /**
     * @return {humanBoard, machineBoard}
     * @throws IOException if the file cannot be read
     * @throws ClassNotFoundException if the file content is not a board
     */
    public static Board[] loadBoards() throws IOException, ClassNotFoundException {
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(BOARD_FILE))) {
            Board human = (Board) in.readObject();
            Board machine = (Board) in.readObject();
            return new Board[]{human, machine};
        }
    }
}
