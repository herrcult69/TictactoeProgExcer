package tictactoe.socket;
import java.io.PrintStream;

public class Board1D extends Board {
    private final PrintStream out;
    private char[] gameBoard;

    public Board1D() {
        this.out = System.out;
        gameBoard = new char[SIZE * SIZE];
        for (int i = 0; i < (SIZE * SIZE); i ++) {
            gameBoard[i] = '0';
        }
    }
    

    public Board1D(PrintStream out) {
        if (out == null) {
            throw new IllegalArgumentException("PrintStream cannt be null");
        }
        this.out = out;
        gameBoard = new char[SIZE * SIZE];
        for (int i = 0; i < (SIZE * SIZE); i ++) {
            gameBoard[i] = '0';
        }
    }
    
    public Board1D(char[] array) {
        if (array == null) {
            throw new IllegalArgumentException("Array cant be null");
        }
        if (array.length != SIZE * SIZE) {
            throw new IllegalArgumentException("Array length must " + (SIZE * SIZE));
        }
        
        this.out = System.out;
        gameBoard = new char[SIZE * SIZE];
        for (int i = 0; i < SIZE * SIZE; i++) {
            gameBoard[i] = array[i];
        }
    }
    
    public Board1D(char[] array, PrintStream out) {
        if (array == null) {
            throw new IllegalArgumentException("Array cannt be null");
        }
        if (array.length != SIZE * SIZE) {
            throw new IllegalArgumentException("Array length must be " + (SIZE * SIZE));
        }
        if (out == null) {
            throw new IllegalArgumentException("PrintStream cant be null");
        }

        this.out = out;
        gameBoard = new char[SIZE * SIZE];
        for (int i = 0; i < SIZE * SIZE; i++) {
            gameBoard[i] = array[i];
        }
    }

    
    public void printBoard() {
        for (int i = 0; i < (SIZE * SIZE); i ++) {
            if ((i + 1) % 3 == 0) {
                out.println(gameBoard[i]);
            } else {
                out.print(gameBoard[i]);
                out.print(" | ");
            }
        }
    }
    public boolean placeSymbol(int position, char symbol) {
        if ((position- 1) >= (SIZE * SIZE) || (position - 1) < 0) {
            System.err.println("Error Occord Worng Postion");
            return false;
        } 
        gameBoard[position-1] = symbol;
        return true;
    }
    
    public char getCell(int position) {
        if ((position - 1) >= (SIZE * SIZE) || (position - 1) < 0) {
            throw new IllegalArgumentException("Position must be between 1 and 9");
        }
        return gameBoard[position - 1];
    }
    
    public boolean isCellEmpty(int position) {
        return gameBoard[position - 1] == '0';
    }
    
    @Override
    public String toSerialized() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < SIZE * SIZE; i++) {
            if (i > 0) sb.append(",");
            sb.append(gameBoard[i]);
        }
        return sb.toString();
    }
    /**
     * Deserialize a "c1,c2,...,c9" string into a Board1D.
     * Validates cell count and character values (0, 1, 2).
     */
    public static Board1D fromSerialized(String csv) {
        String[] parts = csv.split(",");
        if (parts.length != SIZE * SIZE) {
            throw new IllegalArgumentException(
                "Board must have " + (SIZE * SIZE) + " cells, got " + parts.length);
        }
        char[] cells = new char[SIZE * SIZE];
        for (int i = 0; i < SIZE * SIZE; i++) {
            String trimmed = parts[i].trim();
            if (trimmed.isEmpty()) {
                throw new IllegalArgumentException("Empty cell at position " + (i + 1));
            }
            char c = trimmed.charAt(0);
            if (c != '0' && c != '1' && c != '2') {
                throw new IllegalArgumentException("Invalid cell character '" + c + "' at position " + (i + 1));
            }
            cells[i] = c;
        }
        return new Board1D(cells);
    }

    public boolean isBoardFull() {
        for (int i = 0; i < (SIZE * SIZE); i ++) {
            if (gameBoard[i] == '0') return false;
        }
        return true;
    }
    
//igptthis
    public boolean checkWinner(char symbol) {
        int[][] winningCombos = {
            {0, 1, 2}, 
            {3, 4, 5}, 
            {6, 7, 8}, 
            {0, 3, 6}, 
            {1, 4, 7}, 
            {2, 5, 8}, 
            {0, 4, 8}, 
            {2, 4, 6}  
        };

        for (int[] combo : winningCombos) {
            if (gameBoard[combo[0]] == symbol &&
            gameBoard[combo[1]] == symbol &&
            gameBoard[combo[2]] == symbol) {
            return true;
            }
        }
        return false;
    }
    @Override
    public void reset() {
        for (int i = 0; i < 9; i++) {
            placeSymbol(i + 1, '0');
        }
    }
}
