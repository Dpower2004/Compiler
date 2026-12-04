package minilang;

// One exception type for every MiniLang error (lexer, parser, and runtime).
// Compiler.java catches it and prints "Error: " + the message.
public class MiniLangException extends RuntimeException {

    public MiniLangException(String message) {
        super(message);
    }
}