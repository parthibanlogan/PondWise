package app.data;

/**
 * Thrown when input data or settings are missing, malformed or outside their valid range.
 * It is a checked exception, so every caller must decide how to report the problem
 * (the web page shows it in red, the console program prints it, the Android app shows a toast).
 */
public class InvalidInputException extends Exception {

    private static final long serialVersionUID = 1L;

    public InvalidInputException(String message) {
        super(message);
    }
}
