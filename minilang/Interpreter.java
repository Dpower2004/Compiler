package minilang;

import java.util.ArrayList;
import java.util.HashMap;

// STEP 3: walks the tree and runs it.
// Every value is a Double (numbers), String (text) or Boolean (true/false).
public class Interpreter {
    private final boolean trace;
    private final HashMap<String, Object> variables = new HashMap<>();

    public Interpreter(boolean trace) {
        this.trace = trace;
    }

    public void run(ArrayList<Node> program) {
        for (Node statement : program) {
            try{
                eval(statement);
            } catch (MiniLangException e) {
                throw new MiniLangException(e.getMessage() + " (line " + statement.line + ")");
            }
        }
    }

    // Evaluate one node and return its value.
    private Object eval(Node n) {
        switch (n.kind) {
            case NUMBER:
                return Double.parseDouble(n.text);
            case STRING:
                return n.text;
            case BOOL:
                return n.text.equals("true");
            case VARIABLE:
                if (!variables.containsKey(n.text)) {
                    throw new MiniLangException("Variable '" + n.text + "' has not been declared.");
                }
                return variables.get(n.text);
            case LET: {
                if (variables.containsKey(n.text)) {
                    throw new MiniLangException("Variable '" + n.text + "' is already declared.");
                }
                Object value = eval(n.children.get(0));
                variables.put(n.text, value);
                if (trace) System.out.println("[VAR] let " + n.text + " = " + format(value));
                return value;
            }
            case ASSIGN: {
                if (!variables.containsKey(n.text)) {
                    throw new MiniLangException("Variable '" + n.text + "' has not been declared.");
                }
                Object value = eval(n.children.get(0));
                variables.put(n.text, value);
                if (trace) System.out.println("[VAR] " + n.text + " = " + format(value));
                return value;
            }
            case DISPLAY: {
                Object value = eval(n.children.get(0));
                System.out.println("Result: " + format(value));
                return value;
            }
            case IF:
                return evalIf(n);
            case UNARY:
                return evalUnary(n);
            case BINARY:
                return evalBinary(n);
            case CALL:
                return evalCall(n);
            default:
                throw new MiniLangException("Unknown node: " + n.kind);
        }
    }

    // Only the chosen branch is evaluated (so "else" never runs a division by zero, etc.)
    private Object evalIf(Node n) {
        boolean cond = bool(eval(n.children.get(0)), "if");
        if (trace) System.out.println("[EVAL] if condition is " + cond + ", taking " + (cond ? "then" : "else") + " branch");
        return eval(n.children.get(cond ? 1 : 2));
    }

    private Object evalUnary(Node n) {
        Object v = eval(n.children.get(0));
        Object result;
        if (n.text.equals("!")) result = !bool(v, "!");
        else if (n.text.equals("-")) result = -number(v, "-");
        else result = number(v, "+");
        if (trace) System.out.println("[EVAL] " + n.text + format(v) + " = " + format(result));
        return result;
    }

    private Object evalBinary(Node n) {
        String op = n.text;

        // && and || stop early: the right side only runs if needed
        if (op.equals("&&") || op.equals("||")) {
            boolean left = bool(eval(n.children.get(0)), op);
            boolean result;
            if (op.equals("&&")) result = left && bool(eval(n.children.get(1)), op);
            else result = left || bool(eval(n.children.get(1)), op);
            if (trace) System.out.println("[EVAL] " + n + " = " + result);
            return result;
        }

        Object l = eval(n.children.get(0));
        Object r = eval(n.children.get(1));
        Object result;

        switch (op) {
            case "+":
                if (l instanceof Double && r instanceof Double) result = (Double) l + (Double) r;
                else if (l instanceof String || r instanceof String) result = format(l) + format(r); // text joining
                else throw new MiniLangException("Operator '+' needs two numbers or a string.");
                break;
            case "-": result = number(l, op) - number(r, op); break;
            case "*": result = number(l, op) * number(r, op); break;
            case "/":
                if (number(r, op) == 0) throw new MiniLangException("Division by zero.");
                result = number(l, op) / number(r, op);
                break;
            case "%":
                if (number(r, op) == 0) throw new MiniLangException("Modulus by zero.");
                result = number(l, op) % number(r, op);
                break;
            case "^": result = Math.pow(number(l, op), number(r, op)); break;
            case "<":  result = number(l, op) <  number(r, op); break;
            case "<=": result = number(l, op) <= number(r, op); break;
            case ">":  result = number(l, op) >  number(r, op); break;
            case ">=": result = number(l, op) >= number(r, op); break;
            case "==": result = isEqual(l, r); break;
            case "!=": result = !isEqual(l, r); break;
            default: throw new MiniLangException("Unknown operator '" + op + "'.");
        }
        if (trace) System.out.println("[EVAL] " + format(l) + " " + op + " " + format(r) + " = " + format(result));
        return result;
    }

    private Object evalCall(Node n) {
        ArrayList<Double> a = new ArrayList<>();
        for (Node arg : n.children) a.add(number(eval(arg), n.text));

        double result;
        switch (n.text) {
            case "abs": result = Math.abs(a.get(0)); break;
            case "sqrt":
                if (a.get(0) < 0) throw new MiniLangException("Cannot take sqrt of a negative number.");
                result = Math.sqrt(a.get(0));
                break;
            case "min": result = Math.min(a.get(0), a.get(1)); break;
            case "max": result = Math.max(a.get(0), a.get(1)); break;
            case "pow": result = Math.pow(a.get(0), a.get(1)); break;
            case "factorial": { // our custom function
                double x = a.get(0);
                if (x < 0 || x != Math.floor(x) || x > 170) {
                    throw new MiniLangException("factorial needs a whole number between 0 and 170.");
                }
                result = 1;
                for (int i = 2; i <= (int) x; i++) result *= i;
                break;
            }
            default: throw new MiniLangException("Unknown function '" + n.text + "'.");
        }
        if (trace) System.out.println("[EVAL] " + n.text + "(" + joinArgs(a) + ") = " + format(result));
        return result;
    }

    // ---------- helpers ----------
    private double number(Object v, String op) {
        if (v instanceof Double) return (Double) v;
        throw new MiniLangException("'" + op + "' needs a number but got " + format(v) + ".");
    }

    private boolean bool(Object v, String op) {
        if (v instanceof Boolean) return (Boolean) v;
        throw new MiniLangException("'" + op + "' needs true/false but got " + format(v) + ".");
    }

    private boolean isEqual(Object a, Object b) {
        if (a instanceof Double && b instanceof Double) return ((Double) a).doubleValue() == ((Double) b).doubleValue();
        return a.equals(b);
    }

    private String joinArgs(ArrayList<Double> a) {
        String s = "";
        for (int i = 0; i < a.size(); i++) {
            if (i > 0) s += ", ";
            s += format(a.get(i));
        }
        return s;
    }

    // 8.0 prints as 8, everything else prints normally
    private String format(Object v) {
        if (v instanceof Double) {
            double d = (Double) v;
            if (d == Math.floor(d) && !Double.isInfinite(d) && Math.abs(d) < 1e15) return String.valueOf((long) d);
            return String.valueOf(d);
        }
        return String.valueOf(v);
    }
}