package tictactoe.socket;

import java.io.PrintStream;

public class Game implements Runnable {
    private final Board board;
    private final Player player1;
    private final Player player2;
    private Player current;
    private final PrintStream out;

    // Outcome of a single turn
    private enum GameOutcome {
        CONTINUE, WIN, DRAW
    }

    public Game(Board board, Player player1, Player player2, Player current, PrintStream out) {
        this.board = board;
        this.player1 = player1;
        this.player2 = player2;
        this.current = current;
        this.out = out;
    }

    public Game(Board board, Player player1, Player player2, Player current) {
        this.board = board;
        this.player1 = player1;
        this.player2 = player2;
        this.current = current;
        this.out = System.out;
    }

    public void initialize() {
        out.println("Hello!");
        board.printBoard();
    }

    public void play() {
        boolean gameOver = false;
        initialize();

        while (!gameOver && !board.isBoardFull()) {
            try {
                boolean validMove = false;
                while (!validMove) { // ← intent is now explicit
                    validMove = executeTurn(current);
                }
            } catch (QuitGameException e) {
                gameOver = true;
                continue;
            }

            GameOutcome outcome = evaluateOutcome(current);
            if (outcome == GameOutcome.CONTINUE) {
                current = (current == player1) ? player2 : player1;
            } else {
                gameOver = true;
            }
        }
    }

    // Returns true on valid move, false on invalid (prints message itself)
    private boolean executeTurn(Player player) throws QuitGameException {
        out.println("Player#" + player.getSymbol() + "'s turn");
        try {
            int move = player.chooseMove(board);
            board.placeSymbol(move, player.getSymbol());
            return true;
        } catch (IllegalArgumentException | IllegalStateException e) {
            out.println(e.getMessage());
            return false;
        }
    }

    /**
     * Checks the board after a move and returns the outcome.
     * It also prints the board and a message for win or draw.
     */
    private GameOutcome evaluateOutcome(Player player) {
        board.printBoard();
        if (board.checkWinner(player.getSymbol())) {
            out.println("Player#" + player.getSymbol() + " won!");
            return GameOutcome.WIN;
        } else if (board.isBoardFull()) {
            out.println("It is a draw!");
            return GameOutcome.DRAW;
        }
        return GameOutcome.CONTINUE;
    }

    public void run() {
        initialize();
        play();
    }

}
