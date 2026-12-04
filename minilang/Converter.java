package minilang;



import java.util.ArrayList;

//Step 1: Textfile data is converted into tokens.
public class Converter {
    private final String src; // Stores source file text
    private final boolean trace; // Trace mode (on/off)
    private int pos = 0;    // position of next character to be read
    private int line = 1;   // line of text character is on
    private final ArrayList<Token> tokens = new ArrayList<>(); // List to store tokens

    //Constructor
    public Converter(String src, boolean trace){
        this.src = src;
        this.trace = trace;
    }

    //Turns characters into tokens
    public ArrayList<Token> tokenize(){
        while(pos < src.length()){
            char c = lookAhead(0);
            if (c == '\n') {
                line++;
                pos++;
            } else if (c == ' ' || c == '\t') {
                pos++;                                   // skip whitespace
            } else if (c == '/' && lookAhead(1) == '/') {
                skipComment();
            } else if (isDigit(c)) {
                readNumber();
            } else if (isLetter(c)) {
                readWord();
            } else if (c == '"' || c == '“') {
                readString();
            } else {
                readSymbol(c);
            }
        }
        add(Token.TokenType.EOF, ""); //TEST
        return tokens;
    }

    private boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private boolean isLetter(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c == '_';
    }

    //Helper Methods for Converter
    private char lookAhead(int offset){
        int i = pos + offset;
        return i < src.length() ? src.charAt(i) : '\0';
    }

    // add a token, then move pos past its text
    private void addAndMove(Token.TokenType type, String text) {
        add(type, text);
        pos += text.length();
    }

    private void add(Token.TokenType type, String text){
        tokens.add(new Token(type, text, line));
        if (trace) {
            if (type == Token.TokenType.NUMBER || type == Token.TokenType.STRING || type == Token.TokenType.IDENTIFIER) {
                System.out.println("[TOKEN] " + type + " " + text);
            } else {
                System.out.println("[TOKEN] " + type);
            }
        }
    }

    //comments
    private void skipComment() {
        while (pos < src.length() && lookAhead(0) != '\n') pos++;
    }

    // ---------- numbers (DFA) ----------
    // State 0: read digits (stay here while digit)
    // State 1: saw '.', must be followed by a digit
    // State 2: read digits after the '.'   -> accept
    private void readNumber() {
        int start = pos;
        while (isDigit(lookAhead(0))) pos++;
        if (lookAhead(0) == '.' && isDigit(lookAhead(1))) {
            pos++;                                       // the '.'
            while (isDigit(lookAhead(0))) pos++;
        }
        add(Token.TokenType.NUMBER, src.substring(start, pos));
    }

    //  identifiers / keywords
    // State 0: first char is letter or '_'
    // State 1: keep reading letters, digits, '_'   -> accept
    // Afterward we check if the word is a reserved keyword.
    private void readWord() {
        int start = pos;
        while (isLetter(lookAhead(0)) || isDigit(lookAhead(0))) pos++;
        String word = src.substring(start, pos);
        add(keywordType(word), word);
    }

    private Token.TokenType keywordType(String word) {
        switch (word) {
            case "let":       return Token.TokenType.LET;
            case "display":   return Token.TokenType.DISPLAY;
            case "if":        return Token.TokenType.IF;
            case "then":      return Token.TokenType.THEN;
            case "else":      return Token.TokenType.ELSE;
            case "true":      return Token.TokenType.TRUE;
            case "false":     return Token.TokenType.FALSE;
            case "abs":       return Token.TokenType.ABS;
            case "sqrt":      return Token.TokenType.SQRT;
            case "min":       return Token.TokenType.MIN;
            case "max":       return Token.TokenType.MAX;
            case "pow":       return Token.TokenType.POW;
            case "factorial": return Token.TokenType.FACTORIAL;
            default:          return Token.TokenType.IDENTIFIER;
        }
    }

    // ---------- strings ----------
    private void readString() {
        pos++;                                           // skip opening quote
        int start = pos;
        while (pos < src.length() && lookAhead(0) != '"' && lookAhead(0) != '”' && lookAhead(0) != '\n') {
            pos++;
        }
        if (pos >= src.length() || lookAhead(0) == '\n') {
            throw new MiniLangException("Unterminated string on line " + line + ".");
        }
        String text = src.substring(start, pos);
        pos++;                                           // skip closing quote
        add(Token.TokenType.STRING, text);
    }

    // ---------- operators and punctuation ----------
    // Multi-character operators (==, !=, <=, >=, &&, ||) peek at the NEXT character.
    // State 0: saw '='  -> next is '=' ? EQUAL_EQUAL (accept) : ASSIGN (accept)
    private void readSymbol(char c) {
        switch (c) {
            case '+': addAndMove(Token.TokenType.PLUS, "+"); break;
            case '-': addAndMove(Token.TokenType.MINUS, "-"); break;
            case '*': addAndMove(Token.TokenType.MULTIPLY, "*"); break;
            case '/': addAndMove(Token.TokenType.DIVIDE, "/"); break;
            case '%': addAndMove(Token.TokenType.MODULUS, "%"); break;
            case '^': addAndMove(Token.TokenType.POWER, "^"); break;
            case '(': addAndMove(Token.TokenType.LEFT_PAREN, "("); break;
            case ')': addAndMove(Token.TokenType.RIGHT_PAREN, ")"); break;
            case ',': addAndMove(Token.TokenType.COMMA, ","); break;
            case ';': addAndMove(Token.TokenType.SEMICOLON, ";"); break;
            case '=':
                if (lookAhead(1) == '=') addAndMove(Token.TokenType.EQUAL_EQUAL, "==");
                else addAndMove(Token.TokenType.ASSIGN, "=");
                break;
            case '!':
                if (lookAhead(1) == '=') addAndMove(Token.TokenType.NOT_EQUAL, "!=");
                else addAndMove(Token.TokenType.NOT, "!");
                break;
            case '<':
                if (lookAhead(1) == '=') addAndMove(Token.TokenType.LESS_EQUAL, "<=");
                else addAndMove(Token.TokenType.LESS, "<");
                break;
            case '>':
                if (lookAhead(1) == '=') addAndMove(Token.TokenType.GREATER_EQUAL, ">=");
                else addAndMove(Token.TokenType.GREATER, ">");
                break;
            case '&':
                if (lookAhead(1) == '&') addAndMove(Token.TokenType.AND, "&&");
                else throw invalidChar(c);
                break;
            case '|':
                if (lookAhead(1) == '|') addAndMove(Token.TokenType.OR, "||");
                else throw invalidChar(c);
                break;
            default:
                throw invalidChar(c);
        }
    }

    private MiniLangException invalidChar(char c) {
        return new MiniLangException("Invalid character '" + c + "' on line " + line + ".");
    }
}
