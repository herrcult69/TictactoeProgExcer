package tictactoe.socket;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

@WebServlet(urlPatterns = {"/init", "/move"})
public class GameServlet extends HttpServlet {

    private static final char HUMAN_SYMBOL = '1';
    private static final char BOT_SYMBOL   = '2';

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {    
        String body = new String(req.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        String path = req.getServletPath();
        String result;

        if (path.equals("/init")) {
            result = handleInit(body);
        } else if (path.equals("/move")) {
            result = handleMove(body);
        } else {
            resp.setStatus(404);
            return;
        }

        resp.getWriter().write(result);
    }

    private String handleInit(String modeStr) {
        Board board = new Board1D();
        board.reset();
        return "0:" + board.toSerialized();
    }

    private String handleMove(String body) {
        int colon = body.indexOf(':');
        if (colon <= 0) return "-1:Malformed request";

        int pos;
        try { pos = Integer.parseInt(body.substring(0, colon).trim()); }
        catch (NumberFormatException e) { return "-1:Invalid position"; }
        if (pos < 1 || pos > 9) return "-1:Position must be 1-9";

        Board board;
        try { board = Board1D.fromSerialized(body.substring(colon + 1)); }
        catch (IllegalArgumentException e) { return "-1:" + e.getMessage(); }

        if (!board.isCellEmpty(pos)) return "-1:Cell " + pos + " is already occupied";

        board.placeSymbol(pos, HUMAN_SYMBOL);
        if (board.checkWinner(HUMAN_SYMBOL)) return "1:" + board.toSerialized();
        if (board.isBoardFull())             return "2:" + board.toSerialized();

        BotPlayer bot = new BotPlayer(BOT_SYMBOL);
        board.placeSymbol(bot.chooseMove(board), BOT_SYMBOL);
        if (board.checkWinner(BOT_SYMBOL))   return "3:" + board.toSerialized();
        if (board.isBoardFull())             return "2:" + board.toSerialized();

        return "0:" + board.toSerialized();
    }
}