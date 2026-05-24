package codegen;

public class CodeGenerator {

    public void generate(String var, String value) {

        System.out.println("----- INTERMEDIATE CODE -----");
        System.out.println("LOAD " + value);
        System.out.println("STORE " + var);
        System.out.println("-----------------------------\n");
    }
}