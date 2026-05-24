package lexer;

import java.util.*;
import model.Token;

public class Lexer {

	private static final Set<String> keywords = Set.of(
	    "int", "float", "String", "if", "else", "while", "print"
	);

    public List<Token> tokenize(String input) {
        List<Token> tokens = new ArrayList<>();
        
        input = input
                .replace("==", " __EQ__ ")
                .replace("=", " = ")
                .replace("__EQ__", " == ")
                .replace(";", " ; ")
                .replace("+", " + ")
                .replace("-", " - ")
                .replace("*", " * ")
                .replace("/", " / ")
                .replace("(", " ( ")
                .replace(")", " ) ")
                .replace(">", " > ")
                .replace("<", " < ")
                .replace("{", " { ")
                .replace("}", " } ")
                .replace(":", " : ");

        String[] parts = input.split("\\s+");

        for (int i = 0; i < parts.length; i++) {

            String part = parts[i].trim();

            if (part.length() == 0) continue;

            // 🔥 HANDLE STRING (multi-word)
            if (part.startsWith("\"")) {

                StringBuilder sb = new StringBuilder();

                // remove starting quote
                part = part.substring(1);

                while (true) {

                    if (part.endsWith("\"")) {
                        sb.append(part, 0, part.length() - 1);
                        break;
                    } else {
                        sb.append(part).append(" ");
                        i++;
                        part = parts[i];
                    }
                }

                tokens.add(new Token("STRING", sb.toString()));
            }

            else if (keywords.contains(part)) {
                tokens.add(new Token("KEYWORD", part));
            }
            else if (part.matches("[0-9]+")) {
                tokens.add(new Token("NUMBER", part));
            }
            else if (part.matches("[+\\-*/]")) {
                tokens.add(new Token("OPERATOR", part));
            }
            else if (part.equals("(") || part.equals(")")) {
                tokens.add(new Token("PAREN", part));
            }
            else if (part.equals("{") || part.equals("}")) {
                tokens.add(new Token("BLOCK", part));
            }
            else if (part.equals(":")) {
                tokens.add(new Token("COLON", part));
            }
            else if (part.equals("=")) {
                tokens.add(new Token("ASSIGN", "="));
            }
            else if (part.equals(";")) {
                tokens.add(new Token("END", ";"));
            }
            else if (part.matches("==|[><]")) {
                tokens.add(new Token("REL_OP", part));
            }
            else {
                tokens.add(new Token("IDENTIFIER", part));
            }
        }

        return tokens;
    }
}