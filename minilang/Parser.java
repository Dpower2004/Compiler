package minilang;

import java.util.ArrayList;

// Step 2: turns the tokens into a tree of Nodes, following the grammar rules.
public class Parser {
    private final ArrayList<Token> tokens;
    private final boolean trace;
    private int pos = 0;

    public Parser(ArrayList<Token> tokens, boolean trace) {
        this.tokens = tokens;
        this.trace = trace;
    }

    // Helper Methods for Parser

    // Looks at the current token without moving forward
    private Token peek()     { return tokens.get(pos); }

    // Returns the token we just passed
    private Token previous() { return tokens.get(pos - 1); }

    // True if the current token is the given type
    private boolean check(Token.TokenType type) {
        return peek().getType() == type;
    }

    // Moves forward one token and returns the token we passed
    // Stays on EOF so we never run past the end
    private Token advance() {
        Token t = tokens.get(pos);
        if (t.getType() != Token.TokenType.EOF) pos++;
        return t;
    }

    // Moves forward if the current token is any of the given types
    private boolean match(Token.TokenType... types) {
        for (Token.TokenType type : types) {
            if (check(type)) {
                advance();
                return true;
            }
        }
        return false;
    }

    // Like match, but the token is required and throws an error with the message if it's missing
    private Token expect(Token.TokenType type, String message) {
        if (check(type)) return advance();
        throw new MiniLangException(message);
    }

    // Prints a parsing step when trace mode is on
    private void traceParse(String what) {
        if (trace) System.out.println("[PARSE] " + what);
    }

    // Parses the whole program, one statement at a time
    public ArrayList<Node> parse() {
        ArrayList<Node> program = new ArrayList<>();
        while (!check(Token.TokenType.EOF)) {
            Node stmt = statement();
            program.add(stmt);
            if (trace) System.out.println("[TREE] " + stmt);
        }
        return program;
    }

    //statements

    // A statement is a let or an expression, and it must end with ';' (unless it's the last one)
    private Node statement() {
        traceParse("Statement");
        Node node;
        if (check(Token.TokenType.LET)) node = letStatement();
        else node = expression();

        if (check(Token.TokenType.SEMICOLON)) advance();
        else if (!check(Token.TokenType.EOF)) throw new MiniLangException("Expected ';' at end of statement.");
        return node;
    }

    // let name = value
    private Node letStatement() {
        traceParse("Let");
        advance(); // 'let'
        Token name = expect(Token.TokenType.IDENTIFIER, "Expected variable name after 'let'.");
        expect(Token.TokenType.ASSIGN, "Expected '=' after variable name '" + name.getText() + "'.");
        Node value = expression();
        return new Node(Node.Kind.LET, name.getText(), name.getLineNum(), value);
    }

    //expressions (one method per precedence level)
    private Node expression() {
        traceParse("Expression");
        return assignment();
    }

    // name = value (for variables that already exist)
    private Node assignment() {
        // IDENTIFIER followed by '=' is an assignment (tokens always end with EOF, so pos+1 is safe)
        if (check(Token.TokenType.IDENTIFIER) && tokens.get(pos + 1).getType() == Token.TokenType.ASSIGN) {
            Token name = advance();
            advance(); // '='
            traceParse("Assignment " + name.getText());
            Node value = assignment();
            return new Node(Node.Kind.ASSIGN, name.getText(), name.getLineNum(), value);
        }
        return or();
    }

    // ||
    private Node or() {
        Node left = and();
        while (match(Token.TokenType.OR)) {
            Token op = previous();
            left = new Node(Node.Kind.BINARY, op.getText(), op.getLineNum(), left, and());
        }
        return left;
    }

    // &&
    private Node and() {
        Node left = equality();
        while (match(Token.TokenType.AND)) {
            Token op = previous();
            left = new Node(Node.Kind.BINARY, op.getText(), op.getLineNum(), left, equality());
        }
        return left;
    }

    // == and !=
    private Node equality() {
        Node left = comparison();
        while (match(Token.TokenType.EQUAL_EQUAL, Token.TokenType.NOT_EQUAL)) {
            Token op = previous();
            left = new Node(Node.Kind.BINARY, op.getText(), op.getLineNum(), left, comparison());
        }
        return left;
    }

    // <, <=, >, >=
    private Node comparison() {
        Node left = term();
        while (match(Token.TokenType.LESS, Token.TokenType.LESS_EQUAL,
                Token.TokenType.GREATER, Token.TokenType.GREATER_EQUAL)) {
            Token op = previous();
            left = new Node(Node.Kind.BINARY, op.getText(), op.getLineNum(), left, term());
        }
        return left;
    }

    // + and -
    private Node term() {
        Node left = factor();
        while (match(Token.TokenType.PLUS, Token.TokenType.MINUS)) {
            Token op = previous();
            traceParse("Binary " + op.getText());
            left = new Node(Node.Kind.BINARY, op.getText(), op.getLineNum(), left, factor());
        }
        return left;
    }

    // *, /, and %
    private Node factor() {
        Node left = unary();
        while (match(Token.TokenType.MULTIPLY, Token.TokenType.DIVIDE, Token.TokenType.MODULUS)) {
            Token op = previous();
            traceParse("Binary " + op.getText());
            left = new Node(Node.Kind.BINARY, op.getText(), op.getLineNum(), left, unary());
        }
        return left;
    }

    // Prefix operators: -x, +x, !x
    private Node unary() {
        if (match(Token.TokenType.PLUS, Token.TokenType.MINUS, Token.TokenType.NOT)) {
            Token op = previous();
            traceParse("Unary " + op.getText());
            return new Node(Node.Kind.UNARY, op.getText(), op.getLineNum(), unary());
        }
        return power();
    }

    // ^ exponent, grouped right to left
    private Node power() {
        Node base = primary();
        if (match(Token.TokenType.POWER)) {
            Token op = previous();
            traceParse("Binary ^");
            return new Node(Node.Kind.BINARY, "^", op.getLineNum(), base, unary()); // unary() -> right associative
        }
        return base;
    }

    // The simplest pieces: numbers, text, true/false, variables, display, if, and functions
    private Node primary() {
        Token t = peek();
        switch (t.getType()) {
            case NUMBER:
                advance();
                return new Node(Node.Kind.NUMBER, t.getText(), t.getLineNum());
            case STRING:
                advance();
                return new Node(Node.Kind.STRING, t.getText(), t.getLineNum());
            case TRUE:
            case FALSE:
                advance();
                return new Node(Node.Kind.BOOL, t.getText(), t.getLineNum());
            case IDENTIFIER:
                advance();
                return new Node(Node.Kind.VARIABLE, t.getText(), t.getLineNum());
            case LEFT_PAREN: {
                advance();
                Node inner = expression();
                expect(Token.TokenType.RIGHT_PAREN, "Expected ')' to close '('.");
                return inner;
            }
            case DISPLAY: {
                advance();
                traceParse("Display");
                expect(Token.TokenType.LEFT_PAREN, "Expected '(' after 'display'.");
                Node value = expression();
                expect(Token.TokenType.RIGHT_PAREN, "Expected ')' after display value.");
                return new Node(Node.Kind.DISPLAY, "display", t.getLineNum(), value);
            }
            case IF:
                return ifExpression();
            case ABS: case SQRT: case MIN: case MAX: case POW: case FACTORIAL:
                return functionCall();
            default:
                // Nice message: "Expected expression after '+'."
                if (pos > 0 && previous().getType() != Token.TokenType.SEMICOLON) {
                    throw new MiniLangException("Expected expression after '" + previous().getText() + "'.");
                }
                throw new MiniLangException("Expected expression.");
        }
    }

    // if <condition> [then] <value> else <value>
    private Node ifExpression() {
        Token ifToken = advance();
        traceParse("If");
        Node condition = expression();
        match(Token.TokenType.THEN); // 'then' is optional (the spec uses both styles)
        Node thenPart = expression();
        expect(Token.TokenType.ELSE, "Expected 'else' in if expression.");
        Node elsePart = expression();
        return new Node(Node.Kind.IF, "if", ifToken.getLineNum(), condition, thenPart, elsePart);
    }

    // abs(x)  sqrt(x)  min(x,y)  max(x,y)  pow(x,y)  factorial(x)
    private Node functionCall() {
        Token name = advance();
        traceParse("Function call " + name.getText());
        expect(Token.TokenType.LEFT_PAREN, "Expected '(' after function '" + name.getText() + "'.");
        Node call = new Node(Node.Kind.CALL, name.getText(), name.getLineNum());
        if (!check(Token.TokenType.RIGHT_PAREN)) {
            do {
                call.children.add(expression());
            } while (match(Token.TokenType.COMMA));
        }
        expect(Token.TokenType.RIGHT_PAREN, "Expected ')' after arguments of '" + name.getText() + "'.");

        // min, max, and pow take 2 arguments. The others take 1.
        int needed = (name.getType() == Token.TokenType.MIN || name.getType() == Token.TokenType.MAX
                || name.getType() == Token.TokenType.POW) ? 2 : 1;
        if (call.children.size() != needed) {
            throw new MiniLangException("Function '" + name.getText() + "' expects " + needed
                    + " argument(s) but got " + call.children.size() + ".");
        }
        return call;
    }
}
