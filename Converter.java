import java.util.*;

public class Converter {
    private final String fileName;
    private final boolean trace;
    private int pos = 0;
    private int line = 1;
    private final ArrayList<Token> tokens = new ArrayList<>();

    //Constructor
    public Converter(String fileName, boolean trace){
        this.fileName = fileName;
        this.trace = trace;
    }
    
}
