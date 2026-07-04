package tictactoe.socket;
public class BotPlayer extends Player {
    public BotPlayer(char symbol) {
        super(symbol);
    }

    @Override
    public int chooseMove(Board board) {
        for (int i = 1; i <= 9; i ++) {
            if (board.isCellEmpty(i))
                return i;
        }
        throw new IllegalStateException("No moves available");
    }
    @Override
    public String printClassName() {
        return "Bot Player";
    }
}

