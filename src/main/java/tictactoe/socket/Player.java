package tictactoe.socket;
public abstract class Player {
    protected final char symbol; // char 1 or 2

    protected Player(char symbol) {
        this.symbol = symbol;
    }

    public char getSymbol() {
        return symbol;
    }

    public abstract int chooseMove(Board board);
    public abstract String printClassName();
}
