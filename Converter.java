import minilang.Token;

import java.nio.file.Files;
import java.util.*;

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

    public ArrayList<Token> tokenize(){
        while(pos < src.length()){

        }
    }

    
}
