package tictactoe.socket;

public class QuitGameException extends RuntimeException{
    public QuitGameException(String message) {
        super(message);
    }
}
