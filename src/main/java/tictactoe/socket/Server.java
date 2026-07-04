package tictactoe.socket;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.security.SecureRandom;
import java.sql.SQLException;

public class Server {
    private final int port;
    private final NonceManager nonceManager;
    private final SecureRandom rng;

    // Symbol constants – keep them in sync with HumanPlayer/BotPlayer expectations
    private static final char HUMAN_SYMBOL = '1';
    private static final char BOT_SYMBOL = '2';

    // Challenge validity window (milliseconds)
    private static final long DEADLINE_MS = 30_000;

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
        this.nonceManager = new NonceManager();
        this.rng = new SecureRandom();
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

    /** Process (INIT:)<mode> — create board, optionally run bot, respond with signed board (no nonce). */
    private void handleInit(String modeStr, PrintWriter out) throws IOException {
        int mode;
        try {
            mode = Integer.parseInt(modeStr.trim());
        } catch (NumberFormatException e) {
            out.println(buildError("Invalid mode"));
            return;
        }
        if (mode != 1 && mode != 2) {
            out.println(buildError("Mode must be 1 (Human first) or 2 (Bot first)"));
            return;
        }

        Board board = new Board1D();
        board.reset();

        if (mode == 2) {
            BotPlayer bot = new BotPlayer(BOT_SYMBOL);
            int move = bot.chooseMove(board);
            board.placeSymbol(move, BOT_SYMBOL);
        }

        // Sign board with HMAC but no nonce yet — first exchange has no replay value
        String csv = board.toSerialized();
        String hmac = HmacUtils.sign(csv, "", 0);
        out.println(GameStatus.ONGOING.code + ":" + csv + ":" + hmac + "::");
    }

    /** Process (MOVE:)<pos>:<boardCSV>:<hmac>:<nonce>:<deadline> — validate, verify integrity, run bot, respond. */
    private void handleMove(String body, PrintWriter out) throws IOException {
        // body = "<pos>:<boardCSV>:<hmac>:<nonce>:<deadline>"
        int firstColon = body.indexOf(':');
        if (firstColon <= 0) {
            out.println(buildError("Malformed MOVE request"));
            return;
        }

        // Parse position
        int pos;
        try {
            pos = Integer.parseInt(body.substring(0, firstColon).trim());
        } catch (NumberFormatException e) {
            out.println(buildError("Invalid position"));
            return;
        }
        if (pos < 1 || pos > 9) {
            out.println(buildError("Position must be 1-9"));
            return;
        }

        // Split the rest: <boardCSV>:<hmac>:<nonce>:<deadline>
        String rest = body.substring(firstColon + 1);
        String[] fields = rest.split(":", 4);
        if (fields.length < 4) {
            out.println(buildError("Missing security fields"));
            return;
        }

        String csv = fields[0];
        String receivedHmac = fields[1];
        String nonce = fields[2];
        String deadlineStr = fields[3];

        // Parse deadline (may be empty for first move)
        long deadline = 0;
        if (!deadlineStr.isBlank()) {
            try {
                deadline = Long.parseLong(deadlineStr);
            } catch (NumberFormatException e) {
                out.println(buildError("Invalid deadline"));
                return;
            }
        }

        // ── Integrity verification ──
        // Clean expired nonces before verification (keeps DB lean)
        try {
            nonceManager.cleanExpired();
        } catch (SQLException e) {
            // non-fatal
        }

        // Verify HMAC — proves board (and nonce/deadline if present) wasn't tampered with
        if (!HmacUtils.verify(csv, nonce, deadline, receivedHmac)) {
            out.println(buildError("Board integrity check failed"));
            return;
        }

        // If a nonce was provided, check for replay
        if (!nonce.isBlank() && deadline > 0) {
            // Check deadline
            if (System.currentTimeMillis() > deadline) {
                out.println(buildError("Challenge expired"));
                return;
            }

            // Check if this nonce was already used (replay detection)
            try {
                if (nonceManager.isUsed(nonce)) {
                    out.println(buildError("Replayed challenge detected"));
                    return;
                }
            } catch (SQLException e) {
                out.println(buildError("Server error"));
                e.printStackTrace();
                return;
            }
        }

        // ── Game logic ──
        Board board;
        try {
            board = Board1D.fromSerialized(csv);
        } catch (IllegalArgumentException e) {
            out.println(buildError(e.getMessage()));
            return;
        }

        // Check target cell is empty
        if (!board.isCellEmpty(pos)) {
            out.println(buildError("Cell " + pos + " is already occupied"));
            return;
        }

        // Place human move
        board.placeSymbol(pos, HUMAN_SYMBOL);

        // Store nonce AFTER successful move — replay detection for future attempts
        if (!nonce.isBlank() && deadline > 0) {
            try {
                nonceManager.store(nonce, deadline);
            } catch (SQLException e) {
                out.println(buildError("Server error"));
                e.printStackTrace();
                return;
            }
        }

        // Check human win
        if (board.checkWinner(HUMAN_SYMBOL)) {
            out.println(buildSignedResponse(board, GameStatus.HUMAN_WIN));
            return;
        }
        if (board.isBoardFull()) {
            out.println(buildSignedResponse(board, GameStatus.DRAW));
            return;
        }

        // Bot move
        BotPlayer bot = new BotPlayer(BOT_SYMBOL);
        int botMove = bot.chooseMove(board);
        board.placeSymbol(botMove, BOT_SYMBOL);

        // Check bot win
        if (board.checkWinner(BOT_SYMBOL)) {
            out.println(buildSignedResponse(board, GameStatus.BOT_WIN));
            return;
        }
        if (board.isBoardFull()) {
            out.println(buildSignedResponse(board, GameStatus.DRAW));
            return;
        }

        // Game continues — respond with signed challenge (nonce + deadline)
        out.println(buildSignedResponse(board, GameStatus.ONGOING));
    }

    private String buildError(String msg) {
        return GameStatus.ERROR.code + ":" + msg;
    }

    /** Build a signed response with a fresh nonce+deadline challenge.
     *  The nonce is NOT stored here — it will be stored when the client
     *  echoes it back with a valid move (store-on-receive). */
    private String buildSignedResponse(Board board, GameStatus status) {
        String csv = board.toSerialized();

        // Generate fresh challenge
        byte[] nonceBytes = new byte[8];
        rng.nextBytes(nonceBytes);
        String nonce = bytesToHex(nonceBytes);
        long deadline = System.currentTimeMillis() + DEADLINE_MS;

        String hmac = HmacUtils.sign(csv, nonce, deadline);
        String deadlineStr = String.valueOf(deadline);

        return status.code + ":" + csv + ":" + hmac + ":" + nonce + ":" + deadlineStr;
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
