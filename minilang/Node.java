    package minilang;
    import java.util.ArrayList;

    // One class for every kind of tree node. "kind" says what it is, "text" holds
    // the name/operator/literal, "children" holds the sub-nodes.
    //
    //   NUMBER / STRING / BOOL / VARIABLE : text = the value or name, no children
    //   LET / ASSIGN : text = variable name, children = [value]
    //   UNARY        : text = operator,      children = [operand]
    //   BINARY       : text = operator,      children = [left, right]
    //   CALL         : text = function name, children = arguments
    //   DISPLAY      : children = [value]
    //   IF           : children = [condition, thenPart, elsePart]
    public class Node {
        public enum Kind { NUMBER, STRING, BOOL, VARIABLE, LET, ASSIGN, UNARY, BINARY, CALL, DISPLAY, IF }

        public final Kind kind;
        public final String text;
        public final int line;
        public final ArrayList<Node> children = new ArrayList<>();

        // Creates a node. Any extra arguments after line become its children.
        public Node(Kind kind, String text, int line, Node... kids) {
            this.kind = kind;
            this.text = text;
            this.line = line;
            for (Node k : kids) children.add(k);
        }

        // Readable form of the tree which used by trace mode.
        @Override
        public String toString() {
            switch (kind) {
                case NUMBER:
                case BOOL:
                case VARIABLE: return text;
                case STRING:   return "\"" + text + "\"";
                case LET:      return "let " + text + " = " + children.get(0);
                case ASSIGN:   return text + " = " + children.get(0);
                case UNARY:    return text + wrap(children.get(0));
                case BINARY:   return wrap(children.get(0)) + " " + text + " " + wrap(children.get(1));
                case DISPLAY:  return "display(" + children.get(0) + ")";
                case IF:       return "if " + children.get(0) + " then " + children.get(1) + " else " + children.get(2);
                case CALL:
                    String s = text + "(";
                    for (int i = 0; i < children.size(); i++) {
                        if (i > 0) s += ", ";
                        s += children.get(i);
                    }
                    return s + ")";
                default:       return text;
            }
        }

        // Adds brackets around operators so nested expressions are clear, like (1 + 2) * 3
        private String wrap(Node child) {
            if (child.kind == Kind.BINARY || child.kind == Kind.UNARY) return "(" + child + ")";
            return child.toString();
        }
    }