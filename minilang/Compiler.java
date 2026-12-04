package minilang;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.Scanner;

public class Compiler {
    public static void main(String[] args) throws FileNotFoundException {
        Scanner in = new Scanner(System.in);
        Scanner scanFile = null;
        boolean fileFound = false;
        String fileText = "";
        //Checking for file validity
        while (!fileFound) {
            System.out.print("Enter a file name to be read: ");
            String fileName = in.nextLine().trim();
            try {
                scanFile = new Scanner(new File(fileName));
                fileFound = true;
            } catch (FileNotFoundException e) {
                System.out.println("File not found");
                fileName = null;
            }
        }


        // Trace mode enabled
        boolean trace = false;
        boolean validAnswer = false;
        while (!validAnswer) {
            System.out.println("Trace mode: Y/N");
            String input = in.nextLine().trim();
            if (input.equalsIgnoreCase("Y")) {
                trace = true;
                validAnswer = true;
            } else if (input.equalsIgnoreCase("N")) {
                trace = false;
                validAnswer = true;
            } else
                System.out.println("Invalid input");
        }


        while(scanFile.hasNextLine()){
            fileText += scanFile.nextLine().trim() + "\n";
        }
        Converter c = new Converter(fileText,trace);

        try {
            Converter converter = new Converter(fileText, trace);      // 1. text -> tokens
            ArrayList<Token> tokens = converter.tokenize();
            Parser parser = new Parser(tokens, trace);                 // 2. tokens -> tree
            ArrayList<Node> program = parser.parse();
            Interpreter interpreter = new Interpreter(trace);          // 3. run the tree
            interpreter.run(program);
        } catch(MiniLangException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }


}