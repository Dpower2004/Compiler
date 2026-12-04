package minilang;



import java.util.ArrayList;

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
            char c = src.charAt(pos); //grabs character at position
            pos++; //skips to next character
        }
        add(Token.TokenType.EOF, ""); //TEST
        return tokens;
    }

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

    
}
