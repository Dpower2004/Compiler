package minilang;

import java.util.ArrayList;

public class Parser {
    private final ArrayList<Token> tokens;
    private final boolean trace;
    private int pos = 0;

    public Parser(ArrayList<Token> tokens, boolean trace) {
        this.tokens = tokens;
        this.trace = trace;
    }

    // Helper Methods for Parser
    private Token peek()     { return tokens.get(pos); }
    private Token previous() { return tokens.get(pos - 1); }

    private boolean check(Token.TokenType type) {
        return peek().getType() == type;
    }

    private Token advance() {
        Token t = tokens.get(pos);
        if (t.getType() != Token.TokenType.EOF) pos++;
        return t;
    }

    // consume the token if it is one of the given types
    private boolean match(Token.TokenType... types) {
        for (Token.TokenType type : types) {
            if (check(type)) {
                advance();
                return true;
            }
        }
        return false;
    }

    private Token expect(Token.TokenType type, String message) {
        if (check(type)) return advance();
        throw new MiniLangException(message);
    }

    private void traceParse(String what) {
        if (trace) System.out.println("[PARSE] " + what);
    }
    public ArrayList<Node> parse() {
        ArrayList<Node> program = new ArrayList<>();
        while (!check(Token.TokenType.EOF)) {
            Node stmt = statement();
            program.add(stmt);
            if (trace) System.out.println("[TREE] " + stmt);
        }
        return program;
    }

    // ---------- statements ----------
    private Node statement() {
        traceParse("Statement");
        Node node;
        if (check(Token.TokenType.LET)) node = letStatement();
        else node = expression();

        if (check(Token.TokenType.SEMICOLON)) advance();
        else if (!check(Token.TokenType.EOF)) throw new MiniLangException("Expected ';' at end of statement.");
        return node;
    }

    private Node letStatement() {
        traceParse("Let");
        advance(); // 'let'
        Token name = expect(Token.TokenType.IDENTIFIER, "Expected variable name after 'let'.");
        expect(Token.TokenType.ASSIGN, "Expected '=' after variable name '" + name.getText() + "'.");
        Node value = expression();
        return new Node(Node.Kind.LET, name.getText(), name.getLineNum(), value);
    }

    // ---------- expressions (one method per precedence level) ----------
    private Node expression() {
        traceParse("Expression");
        return assignment();
    }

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

    private Node or() {
        Node left = and();
        while (match(Token.TokenType.OR)) {
            Token op = previous();
            left = new Node(Node.Kind.BINARY, op.getText(), op.getLineNum(), left, and());
        }
        return left;
    }

    private Node and() {
        Node left = equality();
        while (match(Token.TokenType.AND)) {
            Token op = previous();
            left = new Node(Node.Kind.BINARY, op.getText(), op.getLineNum(), left, equality());
        }
        return left;
    }

    private Node equality() {
        Node left = comparison();
        while (match(Token.TokenType.EQUAL_EQUAL, Token.TokenType.NOT_EQUAL)) {
            Token op = previous();
            left = new Node(Node.Kind.BINARY, op.getText(), op.getLineNum(), left, comparison());
        }
        return left;
    }

    private Node comparison() {
        Node left = term();
        while (match(Token.TokenType.LESS, Token.TokenType.LESS_EQUAL,
                Token.TokenType.GREATER, Token.TokenType.GREATER_EQUAL)) {
            Token op = previous();
            left = new Node(Node.Kind.BINARY, op.getText(), op.getLineNum(), left, term());
        }
        return left;
    }

    private Node term() {
        Node left = factor();
        while (match(Token.TokenType.PLUS, Token.TokenType.MINUS)) {
            Token op = previous();
            traceParse("Binary " + op.getText());
            left = new Node(Node.Kind.BINARY, op.getText(), op.getLineNum(), left, factor());
        }
        return left;
    }

    private Node factor() {
        Node left = unary();
        while (match(Token.TokenType.MULTIPLY, Token.TokenType.DIVIDE, Token.TokenType.MODULUS)) {
            Token op = previous();
            traceParse("Binary " + op.getText());
            left = new Node(Node.Kind.BINARY, op.getText(), op.getLineNum(), left, unary());
        }
        return left;
    }

    private Node unary() {
        if (match(Token.TokenType.PLUS, Token.TokenType.MINUS, Token.TokenType.NOT)) {
            Token op = previous();
            traceParse("Unary " + op.getText());
            return new Node(Node.Kind.UNARY, op.getText(), op.getLineNum(), unary());
        }
        return power();
    }

    private Node power() {
        Node base = primary();
        if (match(Token.TokenType.POWER)) {
            Token op = previous();
            traceParse("Binary ^");
            return new Node(Node.Kind.BINARY, "^", op.getLineNum(), base, unary()); // unary() -> right associative
        }
        return base;
    }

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

    // if <cond> [then] <value1> else <value2>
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

        int needed = (name.getType() == Token.TokenType.MIN || name.getType() == Token.TokenType.MAX
                || name.getType() == Token.TokenType.POW) ? 2 : 1;
        if (call.children.size() != needed) {
            throw new MiniLangException("Function '" + name.getText() + "' expects " + needed
                    + " argument(s) but got " + call.children.size() + ".");
        }
        return call;
    }
}
