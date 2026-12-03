import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;

public class Compiler {
    public static void main(String[] args) throws FileNotFoundException {
        Scanner in = new Scanner(System.in);

        boolean fileFound = false;
        while (!fileFound) {
            System.out.print("Enter a file name to be read: ");
            String fileName = in.nextLine().trim();
            try {
                Scanner scanFile = new Scanner(new File(fileName));
                fileFound = true;
            } catch (FileNotFoundException e) {
                System.out.println("File not found");
            }
        }


        // Trace mode enabled
        boolean traceValue = false;

        while (!traceValue) {
            System.out.println("Trace mode: Y/N");
            if (in.nextLine().equalsIgnoreCase("Y")) {
                boolean trace = true;
                traceValue = true;
            } else if (in.nextLine().equalsIgnoreCase("N")) {
                boolean trace = false;
                traceValue = true;
            } else
                System.out.println("Invalid input");
        }

        //Checking for file validity
    }


    public Compiler(){
        
    }
}