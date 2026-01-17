package io.github.fracturedjson.core;

/**
 * Exception indicating something went wrong while processing JSON data.
 */
public class FracturedJsonException extends Exception {
    /**
     * Location in the input at which the error occurred.
     */
    private final InputPosition inputPosition;

    /**
     * Default constructor.
     */
    public FracturedJsonException() {
        super();
        this.inputPosition = null;
    }

    /**
     * Constructor that takes a description.
     *
     * @param message the detail message
     */
    public FracturedJsonException(String message) {
        super(message);
        this.inputPosition = null;
    }

    /**
     * Constructor that takes a description and a position.
     *
     * @param message the detail message
     * @param inputPosition the location in the input at which the error occurred
     */
    public FracturedJsonException(String message, InputPosition inputPosition) {
        super(message);
        this.inputPosition = inputPosition;
    }

    /**
     * Constructor that takes a description, exception, and position.
     *
     * @param message the detail message
     * @param cause the cause
     * @param inputPosition the location in the input at which the error occurred
     */
    public FracturedJsonException(String message, Throwable cause, InputPosition inputPosition) {
        super(message, cause);
        this.inputPosition = inputPosition;
    }

    /**
     * Gets the location in the input at which the error occurred.
     *
     * @return the input position, or null if not available
     */
    public InputPosition getInputPosition() {
        return inputPosition;
    }

    /**
     * Generates a FracturedJsonException, appending a description of the position to the text.
     *
     * @param message the base message
     * @param inputPosition the location in the input
     * @return a new FracturedJsonException with the position appended to the message
     */
    public static FracturedJsonException create(String message, InputPosition inputPosition) {
        String newMessage = message + " at " + inputPosition;
        return new FracturedJsonException(newMessage, inputPosition);
    }
}
