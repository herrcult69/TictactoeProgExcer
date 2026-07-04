package tictactoe.socket;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;

public class Client {
    private static final String HOST = "127.0.0.1";
    private static final int PORT = 36363;

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        // 1. Show menu locally
        System.out.println("My Game:\n OoO Tic Tac Toe OoO ");
        System.out.println("Choose mode:");
        System.out.println("  1 — You go first");
        System.out.println("  2 — Bot goes first");

        int mode = -1;
        while (mode != 1 && mode != 2) {
            System.out.print("> ");
            try {
                mode = Integer.parseInt(scanner.nextLine().trim());
                if (mode != 1 && mode != 2) {
                    System.out.println("Invalid option. Enter 1 or 2.");
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Enter 1 or 2.");
            }
        }

        // 2. Send INIT to server
        String response = sendAndReceive("INIT:" + mode);
        if (response == null) {
            System.err.println("Could not connect to server.");
            return;
        }

        // 3. Game loop
        HumanPlayer human = new HumanPlayer('1', scanner);

        // Track security fields for the next MOVE request
        String lastHmac = "";
        String lastNonce = "";
        String lastDeadline = "";

        while (true) {
            // Parse response: "<status>:<boardCSV>:<hmac>:<nonce>:<deadline>"
            String[] parts = response.split(":", 5);
            if (parts.length < 2) {
                System.out.println("Malformed response from server: " + response);
                return;
            }

            int status;
            try {
                status = Integer.parseInt(parts[0]);
            } catch (NumberFormatException e) {
                System.out.println("Invalid status from server: " + response);
                return;
            }

            String boardCsv = parts[1];

            // Extract security fields if present
            if (parts.length >= 5) {
                lastHmac = parts[2];
                lastNonce = parts[3];
                lastDeadline = parts[4];
            }

            // Handle error
            if (status == -1) {
                System.out.println("Server error: " + boardCsv);
                return;
            }

            // Print board
            printBoard(boardCsv);

            // Check if game is over
            if (!printGameEndMessage(status)) {
                return; // game ended
            }

            // Get human move via HumanPlayer
            Board board;
            try {
                board = Board1D.fromSerialized(boardCsv);
            } catch (IllegalArgumentException e) {
                System.out.println("Invalid board from server: " + e.getMessage());
                return;
            }

            int pos;
            while (true) {
                try {
                    System.out.print("Your turn. Enter cell [1-9] or 'q' to quit: ");
                    pos = human.chooseMove(board);
                    break;
                } catch (QuitGameException e) {
                    System.out.println("Ending game.");
                    return;
                } catch (IllegalArgumentException e) {
                    System.out.println(e.getMessage());
                } catch (IllegalStateException e) {
                    System.out.println(e.getMessage());
                }
            }

            // Send MOVE to server with security fields echoed back
            response = sendAndReceive("MOVE:" + pos + ":" + boardCsv + ":" + lastHmac + ":" + lastNonce + ":" + lastDeadline);
            if (response == null) {
                System.err.println("Server disconnected.");
                return;
            }
        }
    }

    /** Open a connection, send a message, read one response line, close, return response. */
    private static String sendAndReceive(String message) {
        try (
            Socket socket = new Socket(HOST, PORT);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true)
        ) {
            out.println(message);
            return in.readLine();
        } catch (IOException e) {
            return null;
        }
    }

    // Prints the board from a comma-separated board string
    private static void printBoard(String boardState) {
        String[] cells = boardState.split(",");
        System.out.println();
        for (int row = 0; row < 3; row++) {
            int base = row * 3;
            System.out.println("| " + cells[base].trim()     + " | "
                            + cells[base + 1].trim() + " | "
                            + cells[base + 2].trim() + " |");
            System.out.println();
        }
    }

    // Interprets the status code and prints the end-of-game message.
    // Returns true if the game is still ongoing, false if the game has ended.
    private static boolean printGameEndMessage(int status) {
        switch (status) {
            case 0: // ongoing — no message needed
                return true;
            case 1: // human won
                System.out.println("You won!");
                return false;
            case 2: // draw
                System.out.println("It's a draw!");
                return false;
            case 3: // bot won
                System.out.println("You lost! The bot won.");
                return false;
            default:
                System.out.println("Unknown status: " + status);
                return false;
        }
    }
}
