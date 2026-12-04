package minilang;

public class Token {

    public enum TokenType{
        NUMBER, STRING, IDENTIFIER,

        LET, DISPLAY, IF, THEN, ELSE,
        TRUE, FALSE,

        PLUS, MINUS, MULTIPLY, DIVIDE,
        MODULUS, POWER,

        ABS, SQRT, MIN, MAX, POW,FACTORIAL,

        ASSIGN, EQUAL_EQUAL, NOT_EQUAL,
        LESS, LESS_EQUAL,
        GREATER, GREATER_EQUAL,

        AND, OR, NOT,

        LEFT_PAREN, RIGHT_PAREN,
        COMMA, SEMICOLON,

        EOF
    }

    //Attributes
    private TokenType type;
    private String text;
    private int lineNum;

    //Constructor
    public Token(TokenType type, String text, int lineNum){
        this.type = type;
        this.text = text;
        this.lineNum = lineNum;
    }

    //Getters
    public TokenType getType(){
        return type;
    }

    public String getText(){
        return text;
    }

    public int getLineNum(){
        return lineNum;
    }

    //toString()
    @Override
    public String toString(){
        return ("[" + type + "]" + text);
    }

}
