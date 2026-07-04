package tictactoe.socket;
public abstract class Board {
    protected static final int SIZE = 3;
    public abstract void printBoard();
    public abstract boolean placeSymbol(int position, char symbol);
    public abstract char getCell(int position);

    public abstract boolean isCellEmpty(int position);

    public abstract boolean isBoardFull();
    public abstract boolean checkWinner(char checkSymbol);
    public abstract void reset();

    /** Serialize the board to "c1,c2,...,c9" format. */
    public abstract String toSerialized();
}