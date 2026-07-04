package tictactoe.socket;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/**
 * HTTP-based Tic-Tac-Toe client using java.net.http.HttpClient.
 *
 * Connects to HttpServers at http://127.0.0.1:36363
 * Sends:
 *   POST /init  body: "INIT"
 *   POST /move  body: "<pos>:<boardCSV>"
 *
 * Mirrors the original socket-based Client.java logic exactly.
 */
public class HttpClients {

    private static final String BASE_URL = "http://127.0.0.1:36363";
    private static final HttpClient client = HttpClient.newHttpClient();

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("My Game:\n OoO Tic Tac Toe OoO ");

        // 1. Send INIT to server
        String response = sendPost("/init", "INIT");
        if (response == null) {
            System.err.println("Could not connect to server.");
            return;
        }

        // 2. Game loop
        HumanPlayer human = new HumanPlayer('1', scanner);

        while (true) {
            int colonIdx = response.indexOf(':');
            if (colonIdx <= 0) {
                System.out.println("Malformed response from server: " + response);
                return;
            }

            int status;
            try {
                status = Integer.parseInt(response.substring(0, colonIdx));
            } catch (NumberFormatException e) {
                System.out.println("Invalid status from server: " + response);
                return;
            }

            String boardCsv = response.substring(colonIdx + 1);

            if (status == -1) {
                System.out.println("Server error: " + boardCsv);
                return;
            }

            // Print board
            printBoard(boardCsv);

            // Check if game is over
            if (!printGameEndMessage(status)) {
                return;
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

            // Send MOVE to server
            response = sendPost("/move", pos + ":" + boardCsv);
            if (response == null) {
                System.err.println("Server disconnected.");
                return;
            }
        }
    }

    /** Send an HTTP POST, return response body string or null on failure. */
    private static String sendPost(String path, String body) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(BASE_URL + path))
                    .header("Content-Type", "text/plain; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = client.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.statusCode() != 200) return null;
            return response.body();
        } catch (Exception e) {
            return null;
        }
    }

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

    private static boolean printGameEndMessage(int status) {
        switch (status) {
            case 0:  return true;
            case 1:  System.out.println("You won!");      return false;
            case 2:  System.out.println("It's a draw!");  return false;
            case 3:  System.out.println("You lost! The bot won."); return false;
            default: System.out.println("Unknown status: " + status); return false;
        }
    }
}