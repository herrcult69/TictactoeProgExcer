package tictactoe.socket;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;

public class Server {
    private final int port;

    // Symbol constants – keep them in sync with HumanPlayer/BotPlayer expectations
    private static final char HUMAN_SYMBOL = '1';
    private static final char BOT_SYMBOL = '2';

    // Unified status codes for client responses
    private enum GameStatus {
        ONGOING(0),
        HUMAN_WIN(1),
        DRAW(2),
        BOT_WIN(3),
        ERROR(-1);

        final int code;

        GameStatus(int code) {
            this.code = code;
        }
    }

    public Server(int port) {
        this.port = port;
    }

    public static void main(String[] args) {
        final int port = 36363;
        Server server = new Server(port); 
        server.run();
    }

    public void run() {
        try (ServerSocket ss = new ServerSocket(port)) {
            System.out.println("Server started on port " + port);

            while (true) {
                Socket connection = ss.accept();
                try (
                    Socket conn = connection;
                    BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    PrintWriter out = new PrintWriter(conn.getOutputStream(), true)) {
                    handleConnection(in, out);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void handleConnection(BufferedReader in, PrintWriter out) throws IOException {
        String request = in.readLine();
        if (request == null) return;

        if (request.startsWith("INIT:")) {
            handleInit(request.substring(5), out);
        } else if (request.startsWith("MOVE:")) {
            handleMove(request.substring(5), out);
        } else {
            out.println(GameStatus.ERROR.code + ":Unknown request type");
        }
    }

    /** Process (INIT:)<mode> — create board, optionally run bot, respond. */
    private void handleInit(String modeStr, PrintWriter out) throws IOException {
        int mode;
        try {
            mode = Integer.parseInt(modeStr.trim());
        } catch (NumberFormatException e) {
            out.println(GameStatus.ERROR.code + ":Invalid mode");
            return;
        }
        if (mode != 1 && mode != 2) {
            out.println(GameStatus.ERROR.code + ":Mode must be 1 (Human first) or 2 (Bot first)");
            return;
        }

        Board board = new Board1D();
        board.reset();

        if (mode == 2) {
            BotPlayer bot = new BotPlayer(BOT_SYMBOL);
            int move = bot.chooseMove(board);
            board.placeSymbol(move, BOT_SYMBOL);
        }

        out.println(buildResponse(board, GameStatus.ONGOING));
    }

    /** Process (MOVE:)<pos>:<boardCSV> — validate, apply human move, run bot, respond. */
    private void handleMove(String body, PrintWriter out) throws IOException {
        // body = "<pos>:<boardCSV>"
        int colonIdx = body.indexOf(':');
        if (colonIdx <= 0) {
            out.println(GameStatus.ERROR.code + ":Malformed MOVE request");
            return;
        }

        // Parse position
        int pos;
        try {
            pos = Integer.parseInt(body.substring(0, colonIdx).trim());
        } catch (NumberFormatException e) {
            out.println(GameStatus.ERROR.code + ":Invalid position");
            return;
        }
        if (pos < 1 || pos > 9) {
            out.println(GameStatus.ERROR.code + ":Position must be 1-9");
            return;
        }

        // Deserialize board from client
        String csv = body.substring(colonIdx + 1);
        Board board;
        try {
            board = Board1D.fromSerialized(csv);
        } catch (IllegalArgumentException e) {
            out.println(GameStatus.ERROR.code + ":" + e.getMessage());
            return;
        }

        // Check that the target cell is empty
        if (!board.isCellEmpty(pos)) {
            out.println(GameStatus.ERROR.code + ":Cell " + pos + " is already occupied");
            return;
        }


        // Place human move
        board.placeSymbol(pos, HUMAN_SYMBOL);

        // Check human win
        if (board.checkWinner(HUMAN_SYMBOL)) {
            out.println(buildResponse(board, GameStatus.HUMAN_WIN));
            return;
        }
        if (board.isBoardFull()) {
            out.println(buildResponse(board, GameStatus.DRAW));
            return;
        }

        // Bot move
        BotPlayer bot = new BotPlayer(BOT_SYMBOL);
        int botMove = bot.chooseMove(board);
        board.placeSymbol(botMove, BOT_SYMBOL);

        // Check bot win
        if (board.checkWinner(BOT_SYMBOL)) {
            out.println(buildResponse(board, GameStatus.BOT_WIN));
            return;
        }
        if (board.isBoardFull()) {
            out.println(buildResponse(board, GameStatus.DRAW));
            return;
        }

        // Game continues
        out.println(buildResponse(board, GameStatus.ONGOING));
    }

    // Builds "status:boardString" response using the supplied GameStatus
    private String buildResponse(Board board, GameStatus status) {
        return status.code + ":" + board.toSerialized();
    }
}
