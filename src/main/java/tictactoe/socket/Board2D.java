package tictactoe.socket;
import java.io.PrintStream;

public class Board2D extends Board {
    private final PrintStream out;
    private char[][] gameBoard;

    public Board2D() {
        this.out = System.out;
        gameBoard = new char[SIZE][SIZE];
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++){
                gameBoard[i][j] = '0';
            }
        }
    }

    public Board2D(PrintStream out) {
        if (out == null) {
            throw new IllegalArgumentException("PrintStream cannot be null");
        }
        this.out = out;
        gameBoard = new char[SIZE][SIZE];
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++){
                gameBoard[i][j] = '0';
            }
        }
    }

    public Board2D(char[][] array2d) {
        if (array2d == null || array2d.length != SIZE) {
            throw new IllegalArgumentException("array2d must be non-null and have row length " + SIZE);
        }
        for (int i = 0; i < SIZE; i++) {
            if (array2d[i] == null || array2d[i].length != SIZE) {
            throw new IllegalArgumentException("array2d must be a " + SIZE + "x" + SIZE + " array");
            }
        }

        this.out = System.out;
        gameBoard = new char[SIZE][SIZE];
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++){
                gameBoard[i][j] = array2d[i][j];
            }
        }
    }

    public Board2D(char[][] array2d, PrintStream out) {
        if (array2d == null || array2d.length != SIZE) {
            throw new IllegalArgumentException("array2d must be non-null and have row length " + SIZE);
        }
        for (int i = 0; i < SIZE; i++) {
            if (array2d[i] == null || array2d[i].length != SIZE) {
            throw new IllegalArgumentException("array2d must be a " + SIZE + "x" + SIZE + " array");
            }
        }
        if (out == null) {
            throw new IllegalArgumentException("PrintStream cannot be null");
        }
        this.out = out;
        gameBoard = new char[SIZE][SIZE];
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++){
                gameBoard[i][j] = array2d[i][j];
            }
        }
    }

    /**
     * Deserialize a "c1,c2,...,c9" string into a Board2D.
     * Validates cell count and character values (0, 1, 2).
     */
    public static Board2D fromSerialized(String csv) {
        String[] parts = csv.split(",");
        if (parts.length != SIZE * SIZE) {
            throw new IllegalArgumentException(
                "Board must have " + (SIZE * SIZE) + " cells, got " + parts.length);
        }
        char[][] cells = new char[SIZE][SIZE];
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                String trimmed = parts[i * SIZE + j].trim();
                if (trimmed.isEmpty()) {
                    throw new IllegalArgumentException("Empty cell at position " + (i * SIZE + j + 1));
                }
                char c = trimmed.charAt(0);
                if (c != '0' && c != '1' && c != '2') {
                    throw new IllegalArgumentException("Invalid cell character '" + c + "' at position " + (i * SIZE + j + 1));
                }
                cells[i][j] = c;
            }
        }
        return new Board2D(cells);
    }

    public void printBoard() {
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++){
                if (j < SIZE - 1) {
                    out.print(gameBoard[i][j]);
                    out.print(" | ");
                }
                else {
                    out.print(gameBoard[i][j]);
                }
            }
            out.println();
        }
    }
    public boolean placeSymbol(int position, char symbol) {
        int row = (position - 1) / SIZE;
        int col = (position - 1) % SIZE; 
        if (row >= SIZE || row < 0 || col >= SIZE || col < 0 || gameBoard[row][col] != '0'){
            System.out.println("Error Checked!");
            return false;
        }
        gameBoard[row][col] = symbol;
        return true;
    }

    public char getCell(int position) {
        int row = (position - 1) / SIZE;
        int col = (position - 1) % SIZE;
        if (row >= SIZE || row < 0 || col >= SIZE || col < 0) {
            throw new IllegalArgumentException("Position must be between 1 and 9");
        }
        return gameBoard[row][col];
    }

    public boolean isCellEmpty(int position) {
        int row = (position - 1) / SIZE;
        int col = (position - 1) % SIZE; 
        return gameBoard[row][col] == '0';
    }

    @Override
    public String toSerialized() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                if (i > 0 || j > 0) sb.append(",");
                sb.append(gameBoard[i][j]);
            }
        }
        return sb.toString();
    }

    public boolean isBoardFull() {
        for (int i = 0; i < SIZE; i++){
            for (int j = 0; j < SIZE; j++){
                if (gameBoard[i][j] == '0') return false;
            }
        }
        return true;
    }
    public boolean checkWinner(char checkSymbol) {
        // Check Row n Columns
        for (int i = 0; i < SIZE; i++) {
            if ((gameBoard[0][i] == checkSymbol && gameBoard[1][i] == checkSymbol && gameBoard[2][i] == checkSymbol) 
                || (gameBoard[i][0] == checkSymbol && gameBoard[i][1] == checkSymbol && gameBoard[i][2] == checkSymbol))
            return true;
        }
        return (gameBoard[0][0] == checkSymbol &&gameBoard[1][1] == checkSymbol &&gameBoard[2][2] == checkSymbol) ||
               (gameBoard[0][2] == checkSymbol &&gameBoard[1][1] == checkSymbol &&gameBoard[2][0] == checkSymbol);
    }
    @Override
    public void reset() {
        for (int row = 0; row < SIZE; row++) {
            for (int col = 0; col < SIZE; col++) {
                gameBoard[row][col] = '0';
            }
        }
    }
}
