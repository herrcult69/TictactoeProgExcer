package tictactoe.socket;

import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/**
 * HTTP-based Tic-Tac-Toe server using com.sun.net.httpserver.HttpServer.
 *
 * Listens on port 36363.
 *   POST /init  body: (ignored) -> returns "status:boardCSV"
 *   POST /move  body: "<pos>:<boardCSV>" -> returns "status:boardCSV"
 *
 * Mirrors the original socket-based Server.java logic exactly.
 */
public class HttpServers {

    private static final char HUMAN_SYMBOL = '1';
    private static final char BOT_SYMBOL   = '2';

    private enum GameStatus {
        ONGOING(0), HUMAN_WIN(1), DRAW(2), BOT_WIN(3), ERROR(-1);
        final int code;
        GameStatus(int code) { this.code = code; }
    }

    // ── /init handler ──────────────────────────────────────────────
    private static class InitHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }

            // Read and discard body (keep for symmetry)
            new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);

            Board board = new Board1D();
            board.reset();

            sendResponse(exchange, buildResponse(board, GameStatus.ONGOING));
        }
    }

    // ── /move handler ──────────────────────────────────────────────
    private static class MoveHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }

            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8).trim();

            int colonIdx = body.indexOf(':');
            if (colonIdx <= 0) {
                sendResponse(exchange, GameStatus.ERROR.code + ":Malformed MOVE request");
                return;
            }

            int pos;
            try {
                pos = Integer.parseInt(body.substring(0, colonIdx).trim());
            } catch (NumberFormatException e) {
                sendResponse(exchange, GameStatus.ERROR.code + ":Invalid position");
                return;
            }
            if (pos < 1 || pos > 9) {
                sendResponse(exchange, GameStatus.ERROR.code + ":Position must be 1-9");
                return;
            }

            String csv = body.substring(colonIdx + 1);
            Board board;
            try {
                board = Board1D.fromSerialized(csv);
            } catch (IllegalArgumentException e) {
                sendResponse(exchange, GameStatus.ERROR.code + ":" + e.getMessage());
                return;
            }

            if (!board.isCellEmpty(pos)) {
                sendResponse(exchange, GameStatus.ERROR.code + ":Cell " + pos + " is already occupied");
                return;
            }

            board.placeSymbol(pos, HUMAN_SYMBOL);
            if (board.checkWinner(HUMAN_SYMBOL)) {
                sendResponse(exchange, buildResponse(board, GameStatus.HUMAN_WIN));
                return;
            }
            if (board.isBoardFull()) {
                sendResponse(exchange, buildResponse(board, GameStatus.DRAW));
                return;
            }

            BotPlayer bot = new BotPlayer(BOT_SYMBOL);
            board.placeSymbol(bot.chooseMove(board), BOT_SYMBOL);

            if (board.checkWinner(BOT_SYMBOL)) {
                sendResponse(exchange, buildResponse(board, GameStatus.BOT_WIN));
                return;
            }
            if (board.isBoardFull()) {
                sendResponse(exchange, buildResponse(board, GameStatus.DRAW));
                return;
            }

            sendResponse(exchange, buildResponse(board, GameStatus.ONGOING));
        }
    }

    private static void sendResponse(HttpExchange exchange, String response) throws IOException {
        byte[] resp = response.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(200, resp.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(resp);
        }
    }

    private static String buildResponse(Board board, GameStatus status) {
        return status.code + ":" + board.toSerialized();
    }

    public static void main(String[] args) throws IOException {
        final int port = 36363;
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/init", new InitHandler());
        server.createContext("/move", new MoveHandler());
        server.setExecutor(null);
        server.start();
        System.out.println("HTTP server started on port " + port);
    }
}