package tictactoe.socket;
import java.util.Scanner;

public class HumanPlayer extends Player {
    private final Scanner scanner;

    public HumanPlayer(char symbol, Scanner scanner) {
        super(symbol);
        this.scanner = scanner;
    }

    @Override
    public int chooseMove(Board board) {

        String input = scanner.nextLine();
        if (input.equalsIgnoreCase("q")) {
            throw new QuitGameException("End of the Game");
        }

        int cell;
        try {
            cell = Integer.parseInt(input);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Please, input a valid number [1-9]");
        }

        if (cell < 1 || cell > 9) {
            throw new IllegalArgumentException("Out of Scope number");
        }

        if (!board.isCellEmpty(cell)) {
            throw new IllegalStateException("Cell Ocupied");
        }

        return cell;
        
        }
    @Override
    public String printClassName() {
        return "Human Player";
    }
}
