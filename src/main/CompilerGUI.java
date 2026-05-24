package main;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

import java.io.File;
import java.nio.file.Files;

import lexer.Lexer;
import parser.Parser;
import semantic.SemanticAnalyzer;
import codegen.CodeGenerator;
import model.Token;

import javax.swing.text.Highlighter;
import javax.swing.text.DefaultHighlighter;

import java.util.List;
import java.util.ArrayList;
import java.util.Stack;

public class CompilerGUI {
	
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
            
            // 🔥 ASSIGNMENT SUPPORT (FIX)
            else if (tokens.get(i).type.equals("IDENTIFIER") &&
                     tokens.get(i+1).value.equals("=")) {

                String var = tokens.get(i).value;

                int j = i + 2;

                while (!tokens.get(j).value.equals(";")) {
                    j++;
                }

                int result = evaluateExpressionTokens(tokens, i + 2, j, semantic);

                semantic.update(var, result);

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

                        continue;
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
                                continue;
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

                int safety = 0;
                
                while (true) {
                	System.out.println("Loop running...");
                	if (safety++ > 10000) {
                        throw new RuntimeException("Infinite loop detected!");
                    }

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
                    	int signal = runBlock(tokens, startLoop, endLoop, semantic, outputArea);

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
    
	public static void highlightErrorLine(JTextPane codeArea, int line) {

	    try {
	        int start = codeArea.getDocument().getDefaultRootElement().getElement(line).getStartOffset();
	        int end = codeArea.getDocument().getDefaultRootElement().getElement(line).getEndOffset();

	        Highlighter highlighter = codeArea.getHighlighter();
	        highlighter.removeAllHighlights();

	        highlighter.addHighlight(start, end,
	                new DefaultHighlighter.DefaultHighlightPainter(new Color(255, 80, 80)));

	    } catch (Exception e) {
	        e.printStackTrace();
	    }
	}
	
	public static int getLineFromIndex(String code, int charIndex) {
	    int line = 0;
	    for (int i = 0; i < charIndex && i < code.length(); i++) {
	        if (code.charAt(i) == '\n') line++;
	    }
	    return line;
	}

    public static void main(String[] args) {

        JFrame frame = new JFrame("Mini Java Compiler IDE");
        frame.setSize(950, 650);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // 🎨 Colors
        Color bg = new Color(30, 30, 30);
        Color editorBg = new Color(40, 44, 52);
        Color outputBg = new Color(20, 20, 20);
        Color text = new Color(220, 220, 220);

        // 🔹 CODE AREA (JTextPane for highlighting)
        JTextPane codeArea = new JTextPane();
        codeArea.setFont(new Font("Consolas", Font.PLAIN, 16));
        codeArea.setBackground(editorBg);
        codeArea.setForeground(text);
        codeArea.setCaretColor(Color.WHITE);
        codeArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // 🔥 Attach syntax highlighter
        new SyntaxHighlighter(codeArea);

        JScrollPane codeScroll = new JScrollPane(codeArea);

        // 🔥 Line numbers
        LineNumberView lineNumbers = new LineNumberView(codeArea);
        codeScroll.setRowHeaderView(lineNumbers);

        codeScroll.setBorder(BorderFactory.createTitledBorder("Code Editor"));

        // 🔹 OUTPUT AREA
        JTextArea outputArea = new JTextArea();
        outputArea.setEditable(false);
        outputArea.setFont(new Font("Consolas", Font.PLAIN, 14));
        outputArea.setBackground(outputBg);
        outputArea.setForeground(new Color(0, 255, 150));
        outputArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JScrollPane outputScroll = new JScrollPane(outputArea);
        outputScroll.setBorder(BorderFactory.createTitledBorder("Output"));

        // 🔀 Split layout
        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, codeScroll, outputScroll);
        splitPane.setDividerLocation(400);
        splitPane.setResizeWeight(0.7);

        // ▶ Compile Button
        JButton compileBtn = new JButton("Compile");
        compileBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        compileBtn.setBackground(new Color(0, 120, 215));
        compileBtn.setForeground(Color.WHITE);
        compileBtn.setFocusPainted(false);
        compileBtn.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        
        JButton openBtn = new JButton("📂 Open");
        JButton saveBtn = new JButton("💾 Save");

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topPanel.setBackground(bg);

        topPanel.add(openBtn);
        topPanel.add(saveBtn);
        topPanel.add(compileBtn);

        frame.setLayout(new BorderLayout());
        frame.add(topPanel, BorderLayout.NORTH);
        frame.add(splitPane, BorderLayout.CENTER);

        // 🔥 BUTTON ACTION (LOGIC UNCHANGED)
        compileBtn.addActionListener(e -> {

            new Thread(() -> {
                try {
                    runCompiler(codeArea.getText(), outputArea);
                } catch (Exception ex) {
                    outputArea.setText("❌ Error: " + ex.getMessage());
                }
            }).start();
        });
        openBtn.addActionListener(e -> {

    	    JFileChooser fileChooser = new JFileChooser();

    	    if (fileChooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
    	        try {
    	            File file = fileChooser.getSelectedFile();
    	            String content = new String(Files.readAllBytes(file.toPath()));
    	            codeArea.setText(content);
    	        } catch (Exception ex) {
    	            JOptionPane.showMessageDialog(null, "Error opening file");
    	        }
    	    }
    	});
    	
    	saveBtn.addActionListener(e -> {

    	    JFileChooser fileChooser = new JFileChooser();

    	    if (fileChooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
    	        try {
    	            File file = fileChooser.getSelectedFile();
    	            Files.write(file.toPath(), codeArea.getText().getBytes());
    	        } catch (Exception ex) {
    	            JOptionPane.showMessageDialog(null, "Error saving file");
    	        }
    	    }
    	});

        frame.setVisible(true);
    }

    // 🔥 YOUR COMPILER LOGIC (UNCHANGED)
    public static void runCompiler(String code, JTextArea outputArea) {

        Lexer lexer = new Lexer();
        Parser parser = new Parser();
        SemanticAnalyzer semantic = new SemanticAnalyzer();
        CodeGenerator codegen = new CodeGenerator();

        List<Token> tokens = lexer.tokenize(code);

        outputArea.append("=== TOKENS ===\n");
        for (Token t : tokens) {
            outputArea.append(t.toString() + "\n");
        }

        if (!parser.parse(tokens)) {
            outputArea.append("\n❌ Syntax Error!\n");

            // 🔥 throw error to trigger highlight
            throw new RuntimeException("Syntax Error");
        }

        boolean condition = true;
        boolean lastIfResult = true;
        int i = 0;

        while (i < tokens.size()) {

            if (tokens.get(i).value.equals("int") || tokens.get(i).value.equals("String")) {

                String type = tokens.get(i).value;
                String var = tokens.get(i+1).value;

                if (tokens.get(i+3).type.equals("NUMBER") || tokens.get(i+3).type.equals("STRING")) {

                    Object value;

                    if (tokens.get(i+3).type.equals("NUMBER")) {
                        value = Integer.parseInt(tokens.get(i+3).value);
                    } else {
                        value = tokens.get(i+3).value;
                    }

                    semantic.declare(var, value, type);

                    outputArea.append("\n[CODEGEN] LOAD " + value);
                    outputArea.append("\n[CODEGEN] STORE " + var + "\n");

                    i += 5;
                }

                else {

                	int j = i + 3;

                	// 🔥 find end of expression
                	while (!tokens.get(j).value.equals(";")) {
                	    j++;
                	}

                	// 🔥 evaluate directly from tokens
                	int result = evaluateExpressionTokens(tokens, i + 3, j, semantic);

                    semantic.declare(var, result, type);

                    // 🔥 show in GUI (not console)
                    outputArea.append("\n[CODEGEN] LOAD " + result);
                    outputArea.append("\n[CODEGEN] STORE " + var + "\n");

                    i = j + 1;
                }
            }

            // if statement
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
                        runBlock(tokens, start, end, semantic, outputArea);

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

                                runBlock(tokens, startElse, endElse, semantic, outputArea);

                                i = endElse + 1;
                            }
                            else {
                                i += 2;
                            }
                        }
                    }
                }

                else {
                    // single-line (keep old logic)
                    condition = cond;
                    lastIfResult = cond;
                    i += 5;
                }
            }

            else if (tokens.get(i).value.equals("else")) {
                condition = !lastIfResult;
                i += 2;
            }
            
            // assignment
            else if (tokens.get(i).type.equals("IDENTIFIER") &&
                    tokens.get(i+1).value.equals("=")) {

               String var = tokens.get(i).value;

               int j = i + 2;

               while (!tokens.get(j).value.equals(";")) {
                   j++;
               }

               int result = evaluateExpressionTokens(tokens, i + 2, j, semantic);

               //semantic.declare(var, result, "int");  // or update existing
               // better:
               semantic.update(var, result);

               i = j + 1;
           }

            // print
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
                        outputArea.append("\n✅ OUTPUT: " + result + "\n");

                        // CLI (Main.java → use System.out.println)
                        // System.out.println("OUTPUT: " + result);
                    }
                    else {
                        int result = evaluateExpressionTokens(tokens, i + 1, j, semantic);

                        outputArea.append("\n✅ OUTPUT: " + result + "\n");
                    }
                }

                i = j + 1;
            }
            
            // While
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

                        int start = loopStart + 5;

                        int j = start;
                        int balance = 1;

                        while (balance > 0) {
                            if (tokens.get(j).value.equals("{")) balance++;
                            else if (tokens.get(j).value.equals("}")) balance--;
                            j++;
                        }

                        int end = j - 1;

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
            
            else if (tokens.get(i).value.equals("}")) {
                i++;   // 🔥 just skip closing brace
            }

            else {
                outputArea.append("\n❌ Unknown Statement!\n");
                break;
            }
        }
    }

    // 🔹 evaluate function
    public static int evaluate(int a, String op, int b) {

        switch (op) {
            case "+": return a + b;
            case "-": return a - b;
            case "*": return a * b;
            case "/": return a / b;
        }
        return 0;
    }
}