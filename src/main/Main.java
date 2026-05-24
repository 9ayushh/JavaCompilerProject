package main;

import lexer.Lexer;
import parser.Parser;
import semantic.SemanticAnalyzer;
import codegen.CodeGenerator;
import model.Token;

import java.util.*;

import javax.swing.JTextArea;

public class Main {

    public static int evaluate(int a, String op, int b) {
        switch (op) {
            case "+": return a + b;
            case "-": return a - b;
            case "*": return a * b;
            case "/": return a / b;
        }
        return 0;
    }
    
    public static int precedence(String op) {
        if (op.equals("+") || op.equals("-")) return 1;
        if (op.equals("*") || op.equals("/")) return 2;
        return 0;
    }
    
    public static void process(Stack<Integer> valStack, Stack<String> opStack) {

    	if (valStack.size() < 2) {
    	    throw new RuntimeException("Invalid Expression");
    	}

    	int b = valStack.pop();
    	int a = valStack.pop();
        String op = opStack.pop();

        int res = 0;

        switch (op) {
            case "+": res = a + b; break;
            case "-": res = a - b; break;
            case "*": res = a * b; break;
            case "/": res = a / b; break;
        }

        valStack.push(res);
    }
    
    public static int evaluateExpressionTokens(List<Token> tokens, int start, int end, SemanticAnalyzer semantic) {

        Stack<Integer> values = new Stack<>();
        Stack<String> ops = new Stack<>();

        for (int i = start; i < end; i++) {

            Token t = tokens.get(i);

            // 🔹 NUMBER
            if (t.type.equals("NUMBER")) {
                values.push(Integer.parseInt(t.value));
            }

            // 🔹 IDENTIFIER
            else if (t.type.equals("IDENTIFIER")) {
                Object v = semantic.getValue(t.value);
                if (!(v instanceof Integer)) {
                    throw new RuntimeException("Invalid variable: " + t.value);
                }
                values.push((Integer) v);
            }

            // 🔹 (
            else if (t.value.equals("(")) {
                ops.push(t.value);
            }

            // 🔹 )
            else if (t.value.equals(")")) {

                while (!ops.isEmpty() && !ops.peek().equals("(")) {
                    process(values, ops);
                }
                if (!ops.isEmpty()) {
                    ops.pop();
                }
            }

            // 🔹 operator
            else if (t.type.equals("OPERATOR")) {

                while (!ops.isEmpty() && precedence(ops.peek()) >= precedence(t.value)) {
                    process(values, ops);
                }

                ops.push(t.value);
            }
        }

        // 🔹 remaining
        while (!ops.isEmpty()) {
            process(values, ops);
        }
        
        if (values.isEmpty()) {
            throw new RuntimeException("Invalid Expression");
        }

        return values.pop();
    }
    
    public static String evaluateMixedExpression(List<Token> tokens, int start, int end, SemanticAnalyzer semantic) {

        StringBuilder result = new StringBuilder();
        List<Token> temp = new ArrayList<>();

        for (int i = start; i < end; ) {

            Token t = tokens.get(i);

            // 🔹 STRING → append directly
            if (t.type.equals("STRING")) {
                result.append(t.value);
                i++;
            }

            // 🔹 + → skip
            else if (t.type.equals("OPERATOR") && t.value.equals("+")) {
                i++;
            }

            // 🔹 NUMBER / IDENTIFIER / EXPRESSION
            else {

                temp.clear();

                int balance = 0;

                // collect full numeric expression
                while (i < end) {

                    Token curr = tokens.get(i);

                    if (curr.value.equals("(")) balance++;
                    if (curr.value.equals(")")) balance--;

                    // stop at + only if not inside ()
                    if (balance == 0 &&
                        curr.type.equals("OPERATOR") &&
                        curr.value.equals("+")) {
                        break;
                    }

                    temp.add(curr);
                    i++;
                }

                // evaluate numeric expression
                int val = evaluateExpressionTokens(temp, 0, temp.size(), semantic);
                result.append(val);
            }
        }

        return result.toString();
    }
    
    public static int runBlock(List<Token> tokens, int start, int end, SemanticAnalyzer semantic, JTextArea outputArea) {

    	int i = start;

        while (i < end) {

            // 🔹 PRINT
            if (tokens.get(i).value.equals("print")) {

                int j = i + 1;
                while (!tokens.get(j).value.equals(";")) j++;

                String result = evaluateMixedExpression(tokens, i + 1, j, semantic);

                if (outputArea != null) {
                    outputArea.append("\n✅ OUTPUT: " + result + "\n");
                } else {
                    System.out.println("\n✅ OUTPUT: " + result + "\n");
                }

                i = j + 1;
            }

            // 🔥 NESTED IF (NEW)
            else if (tokens.get(i).value.equals("if")) {

                Object valLeft = semantic.getValue(tokens.get(i+1).value);
                int left = (Integer) valLeft;

                String op = tokens.get(i+2).value;

                int right;
                if (tokens.get(i+3).type.equals("NUMBER")) {
                    right = Integer.parseInt(tokens.get(i+3).value);
                } else {
                    right = (Integer) semantic.getValue(tokens.get(i+3).value);
                }

                boolean cond;
                if (op.equals(">")) cond = left > right;
                else if (op.equals("<")) cond = left < right;
                else if (op.equals("==")) cond = left == right;
                else throw new RuntimeException("Invalid operator: " + op);

                // 🔥 handle block
                if (tokens.get(i+4).value.equals("{")) {

                    int startInner = i + 5;

                    int j = startInner;
                    int balance = 1;

                    while (balance > 0) {

                        if (tokens.get(j).value.equals("{")) balance++;
                        else if (tokens.get(j).value.equals("}")) balance--;

                        j++;
                    }

                    int endInner = j - 1;

                    if (cond) {
                        // 🔥 RECURSION
                    	int signal = runBlock(tokens, startInner, endInner, semantic, outputArea);

                    	if (signal != 0) return signal;   // 🔥 propagate break/continue

                        i = endInner + 1;

                        // skip else
                        if (i < end && tokens.get(i).value.equals("else")) {

                            int e = i + 1;

                            if (tokens.get(e).value.equals("{")) {
                                e++;
                                balance = 1;

                                while (balance > 0) {

                                    if (tokens.get(e).value.equals("{")) balance++;
                                    else if (tokens.get(e).value.equals("}")) balance--;

                                    e++;
                                }
                                i = e + 1;
                            } else {
                                i += 2;
                            }
                        }
                    }
                    else {
                        // skip if block
                        i = endInner + 1;

                        // run else
                        if (i < end && tokens.get(i).value.equals("else")) {

                            int e = i + 1;

                            if (tokens.get(e).value.equals("{")) {

                                int startElse = e + 1;

                                balance = 1;

                                while (balance > 0) {

                                    if (tokens.get(e).value.equals("{")) balance++;
                                    else if (tokens.get(e).value.equals("}")) balance--;

                                    e++;
                                }

                                int endElse = e - 1;

                                int signal = runBlock(tokens, startElse, endElse, semantic, outputArea);

                                if (signal != 0) return signal;

                                i = endElse + 1;
                            }
                            else {
                                i += 2;
                            }
                        }
                    }
                }
            }
            
            // while
            else if (tokens.get(i).value.equals("while")) {

                int loopStart = i;   // 🔥 FIXED: stable reference

                while (true) {

                    // 🔹 evaluate condition
                    Object valLeft = semantic.getValue(tokens.get(loopStart + 1).value);
                    int left = (Integer) valLeft;

                    String op = tokens.get(loopStart + 2).value;

                    int right;
                    if (tokens.get(loopStart + 3).type.equals("NUMBER")) {
                        right = Integer.parseInt(tokens.get(loopStart + 3).value);
                    } else {
                        right = (Integer) semantic.getValue(tokens.get(loopStart + 3).value);
                    }

                    boolean cond;
                    if (op.equals(">")) cond = left > right;
                    else if (op.equals("<")) cond = left < right;
                    else if (op.equals("==")) cond = left == right;
                    else throw new RuntimeException("Invalid operator: " + op);
                    
                    if (!cond) break;

                    // 🔥 HANDLE BLOCK
                    if (tokens.get(loopStart + 4).value.equals("{")) {

                        start = loopStart + 5;

                        int j = start;
                        int balance = 1;

                        while (balance > 0) {
                            if (tokens.get(j).value.equals("{")) balance++;
                            else if (tokens.get(j).value.equals("}")) balance--;
                            j++;
                        }

                        end = j - 1;

                        // 🔥 EXECUTE LOOP BODY
                        int signal = runBlock(tokens, start, end, semantic, outputArea);

                        if (signal == 1) break;      // break
                        if (signal == 2) continue;   // continue

                    } else {
                        break;
                    }
                }

                // 🔥 MOVE POINTER AFTER LOOP BLOCK
                int j = loopStart + 5;
                int balance = 1;

                while (balance > 0) {
                    if (tokens.get(j).value.equals("{")) balance++;
                    else if (tokens.get(j).value.equals("}")) balance--;
                    j++;
                }

                i = j;
                continue;   // 🔥 VERY IMPORTANT
            }
            
            // 🔥 BREAK
            else if (tokens.get(i).value.equals("break")) {
                return 1;
            }

            // 🔥 CONTINUE
            else if (tokens.get(i).value.equals("continue")) {
                return 2;
            }
            
            else if (tokens.get(i).value.equals("}")) {
                i++;
            }

            else {
                i++;
            }
        }
        return 0;
	}

    public static void main(String[] args) {

        String code = """
                int x = 10 ;
                int y = 20 ;
                int z = x + y ;
                String name = "Hello" ;
                print name ;
                if z > 15 ;
                print z ;
                """;

        Lexer lexer = new Lexer();
        Parser parser = new Parser();
        SemanticAnalyzer semantic = new SemanticAnalyzer();
        CodeGenerator codegen = new CodeGenerator();

        // 🔹 Lexical Analysis
        List<Token> tokens = lexer.tokenize(code);
        System.out.println("TOKENS:");
        tokens.forEach(System.out::println);

        // 🔹 Syntax Analysis
        if (!parser.parse(tokens)) {
            System.out.println("Syntax Error!");
            return;
        }

        boolean condition = true;
        boolean lastIfResult = true;

        int i = 0;

        while (i < tokens.size()) {

            // 🔹 int / String declaration
            if (tokens.get(i).value.equals("int") || tokens.get(i).value.equals("String")) {

                String var = tokens.get(i+1).value;

                // ✅ Simple value (NUMBER or STRING)
                if (tokens.get(i+3).type.equals("NUMBER") || tokens.get(i+3).type.equals("STRING")) {

                    Object value;

                    if (tokens.get(i+3).type.equals("NUMBER")) {
                        value = Integer.parseInt(tokens.get(i+3).value);
                    } else {
                        value = tokens.get(i+3).value;
                    }

                    String type = tokens.get(i).value;
                    semantic.declare(var, value, type);
                    codegen.generate(var, value.toString());

                    i += 5;
                }

                // 🔥 Expression
                else {

                	int j = i + 3;

                	// 🔥 find end of expression
                	while (!tokens.get(j).value.equals(";")) {
                	    j++;
                	}

                	// 🔥 evaluate directly from tokens
                	int result = evaluateExpressionTokens(tokens, i + 3, j, semantic);

                    String type = tokens.get(i).value;
                    semantic.declare(var, result, type);
                    codegen.generate(var, String.valueOf(result));

                    i = j + 1;
                }
            }

            // 🔥 IF condition
            else if (tokens.get(i).value.equals("if")) {

                Object valLeft = semantic.getValue(tokens.get(i+1).value);
                int left = (Integer) valLeft;

                String op = tokens.get(i+2).value;

                int right;
                if (tokens.get(i+3).type.equals("NUMBER")) {
                    right = Integer.parseInt(tokens.get(i+3).value);
                } else {
                    right = (Integer) semantic.getValue(tokens.get(i+3).value);
                }

                boolean cond;
                if (op.equals(">")) cond = left > right;
                else if (op.equals("<")) cond = left < right;
                else if (op.equals("==")) cond = left == right;
                else throw new RuntimeException("Invalid operator: " + op);
                
                lastIfResult = cond;

                // 🔥 BLOCK STYLE
                if (tokens.get(i+4).value.equals("{")) {

                    int start = i + 5;

                    int j = start;
                    int balance = 1;

                    while (balance > 0) {
                        if (tokens.get(j).value.equals("{")) balance++;
                        else if (tokens.get(j).value.equals("}")) balance--;
                        j++;
                    }

                    int end = j - 1;

                    if (cond) {
                        runBlock(tokens, start, end, semantic, null);

                        // 🔥 SKIP ELSE BLOCK
                        i = end + 1;

                        if (i < tokens.size() && tokens.get(i).value.equals("else")) {

                            int e = i + 1;

                            if (tokens.get(e).value.equals("{")) {
                                e++;

                                balance = 1;

                                while (balance > 0) {
                                    if (tokens.get(e).value.equals("{")) balance++;
                                    else if (tokens.get(e).value.equals("}")) balance--;
                                    e++;
                                }
                                i = e + 1;
                            } else {
                                i += 2;
                            }
                        }
                    }
                    else {
                        // skip IF block
                        i = end + 1;

                        // 🔥 EXECUTE ELSE BLOCK
                        if (i < tokens.size() && tokens.get(i).value.equals("else")) {

                            int e = i + 1;

                            if (tokens.get(e).value.equals("{")) {

                                int startElse = e + 1;

                                balance = 1;
                                e = startElse;

                                while (balance > 0) {
                                    if (tokens.get(e).value.equals("{")) balance++;
                                    else if (tokens.get(e).value.equals("}")) balance--;
                                    e++;
                                }

                                int endElse = e - 1;

                                runBlock(tokens, startElse, endElse, semantic, null);

                                i = endElse + 1;
                            }
                            else {
                                i += 2;
                            }
                        }
                    }
                }

                else {
                    // 🔹 SINGLE LINE (old logic)
                    condition = cond;
                    i += 5;
                }
            }

            // 🔥 ELSE
            else if (tokens.get(i).value.equals("else")) {

                condition = !lastIfResult;
                i += 2;
            }
            
            // ASSIGNMENT
            else if (tokens.get(i).type.equals("IDENTIFIER") &&
                    tokens.get(i+1).value.equals("=")) {

               String var = tokens.get(i).value;

               int j = i + 2;

               while (!tokens.get(j).value.equals(";")) {
                   j++;
               }

               int result = evaluateExpressionTokens(tokens, i + 2, j, semantic);

               // semantic.declare(var, result, "int");  // or update existing
               // better:
               semantic.update(var, result);

               i = j + 1;
           }

            // 🔹 PRINT
            else if (tokens.get(i).value.equals("print")) {

                int j = i + 1;

                while (!tokens.get(j).value.equals(";")) {
                    j++;
                }

                if (condition) {

                    boolean hasString = false;

                    // 🔍 detect if string exists
                    for (int k = i + 1; k < j; k++) {
                        if (tokens.get(k).type.equals("STRING")) {
                            hasString = true;
                            break;
                        }
                    }

                    if (hasString) {
                        String result = evaluateMixedExpression(tokens, i + 1, j, semantic);

                        // GUI
                        System.out.println("\n✅ OUTPUT: " + result + "\n");

                        // CLI (Main.java → use System.out.println)
                        // System.out.println("OUTPUT: " + result);
                    }
                    else {
                        int result = evaluateExpressionTokens(tokens, i + 1, j, semantic);

                        System.out.println("\n✅ OUTPUT: " + result + "\n");
                    }
                }

                i = j + 1;
            }
            
            // While loop
            else if (tokens.get(i).value.equals("while")) {

                int loopStart = i;   // 🔥 FIXED: stable reference

                while (true) {

                    // 🔹 evaluate condition
                    Object valLeft = semantic.getValue(tokens.get(loopStart + 1).value);
                    int left = (Integer) valLeft;

                    String op = tokens.get(loopStart + 2).value;

                    int right;
                    if (tokens.get(loopStart + 3).type.equals("NUMBER")) {
                        right = Integer.parseInt(tokens.get(loopStart + 3).value);
                    } else {
                        right = (Integer) semantic.getValue(tokens.get(loopStart + 3).value);
                    }

                    boolean cond;
                    if (op.equals(">")) cond = left > right;
                    else if (op.equals("<")) cond = left < right;
                    else if (op.equals("==")) cond = left == right;
                    else throw new RuntimeException("Invalid operator: " + op);

                    if (!cond) break;

                    // 🔥 HANDLE BLOCK
                    if (tokens.get(loopStart + 4).value.equals("{")) {

                    	int startLoop = loopStart + 5;

                    	int j = startLoop;
                    	int balance = 1;

                    	while (balance > 0) {
                    	    if (tokens.get(j).value.equals("{")) balance++;
                    	    else if (tokens.get(j).value.equals("}")) balance--;
                    	    j++;
                    	}

                    	int endLoop = j - 1;


                        // 🔥 EXECUTE LOOP BODY
                    	int signal = runBlock(tokens, startLoop, endLoop, semantic, null);

                    	if (signal == 1) break;
                    	if (signal == 2) continue;

                    } else {
                        break;
                    }
                }

                // 🔥 MOVE POINTER AFTER LOOP BLOCK
                int j = loopStart + 5;
                int balance = 1;

                while (balance > 0) {
                    if (tokens.get(j).value.equals("{")) balance++;
                    else if (tokens.get(j).value.equals("}")) balance--;
                    j++;
                }

                i = j;
                continue;   // 🔥 VERY IMPORTANT
            }

            else if (tokens.get(i).value.equals("}")) {
                i++;   // skip closing brace
            }
            
            else {
                System.out.println("Unknown statement!");
                break;
            }
        }
    }
}