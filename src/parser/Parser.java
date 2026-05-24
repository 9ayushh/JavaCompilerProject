package parser;

import java.util.*;
import model.Token;

public class Parser {

    public boolean parse(List<Token> tokens) {

        int i = 0;

        while (i < tokens.size()) {

            String type = tokens.get(i).value;

            // 🔹 int / String declaration
            if (type.equals("int") || type.equals("String")) {

                // basic structure: type var =
                if (!(tokens.get(i+1).type.equals("IDENTIFIER") &&
                      tokens.get(i+2).value.equals("="))) {
                    return false;
                }

                int j = i + 3;

                // 🔥 CASE 1: simple assignment
                if ((tokens.get(j).type.equals("NUMBER") ||
                     tokens.get(j).type.equals("STRING") ||
                     tokens.get(j).type.equals("IDENTIFIER")) &&
                     tokens.get(j+1).value.equals(";")) {

                    i = j + 2;
                }

                // 🔥 CASE 2: expression (UPDATED FOR PARENTHESES)
                else {

                    int balance = 0; // 🔥 track parentheses

                    // first token must be valid
                    if (!(tokens.get(j).type.equals("IDENTIFIER") ||
                          tokens.get(j).type.equals("NUMBER") ||
                          tokens.get(j).value.equals("("))) {
                        return false;
                    }

                    while (j < tokens.size()) {

                        String val = tokens.get(j).value;

                        // 🔥 handle parentheses
                        if (val.equals("(")) balance++;
                        if (val.equals(")")) balance--;

                        // ❌ invalid case
                        if (balance < 0) return false;

                        // stop at ;
                        if (val.equals(";")) break;

                        // allowed tokens inside expression
                        if (!(tokens.get(j).type.equals("IDENTIFIER") ||
                              tokens.get(j).type.equals("NUMBER") ||
                              tokens.get(j).type.equals("OPERATOR") ||
                              val.equals("(") || val.equals(")"))) {
                            return false;
                        }

                        j++;
                    }

                    // ❌ unmatched parentheses
                    if (balance != 0) return false;

                    // must end with ;
                    if (j < tokens.size() && tokens.get(j).value.equals(";")) {
                        i = j + 1;
                    } else {
                        return false;
                    }
                }
            }
            
            else if (tokens.get(i).type.equals("IDENTIFIER") &&
                    tokens.get(i+1).value.equals("=")) {

               int j = i + 2;
               int balance = 0;

               // 🔥 validate expression
               while (j < tokens.size()) {

                   String val = tokens.get(j).value;

                   if (val.equals("(")) balance++;
                   if (val.equals(")")) balance--;

                   if (balance < 0) return false;

                   if (val.equals(";")) break;

                   if (!(tokens.get(j).type.equals("IDENTIFIER") ||
                         tokens.get(j).type.equals("NUMBER") ||
                         tokens.get(j).type.equals("OPERATOR") ||
                         val.equals("(") || val.equals(")"))) {
                       return false;
                   }

                   j++;
               }

               if (balance != 0) return false;

               if (j < tokens.size() && tokens.get(j).value.equals(";")) {
                   i = j + 1;
               } else {
                   return false;
               }
           }

            // 🔹 print x ;
            else if (tokens.get(i).value.equals("print")) {

                int j = i + 1;

                int balance = 0;

                // 🔥 first token must be valid
                if (!(tokens.get(j).type.equals("IDENTIFIER") ||
                      tokens.get(j).type.equals("NUMBER") ||
                      tokens.get(j).type.equals("STRING") ||
                      tokens.get(j).value.equals("("))) {
                    return false;
                }

                while (j < tokens.size()) {

                    String val = tokens.get(j).value;

                    // parentheses tracking
                    if (val.equals("(")) balance++;
                    if (val.equals(")")) balance--;

                    if (balance < 0) return false;

                    if (val.equals(";")) break;

                    // allowed tokens
                    if (!(tokens.get(j).type.equals("IDENTIFIER") ||
                          tokens.get(j).type.equals("NUMBER") ||
                          tokens.get(j).type.equals("STRING") ||
                          tokens.get(j).type.equals("OPERATOR") ||
                          val.equals("(") || val.equals(")"))) {
                        return false;
                    }

                    j++;
                }

                if (balance != 0) return false;

                if (j < tokens.size() && tokens.get(j).value.equals(";")) {
                    i = j + 1;
                } else {
                    return false;
                }
            }

            // 🔥 if condition
            else if (tokens.get(i).value.equals("if")) {

                // basic condition check
                if (tokens.get(i+1).type.equals("IDENTIFIER") &&
                    tokens.get(i+2).type.equals("REL_OP") &&
                    (tokens.get(i+3).type.equals("NUMBER") || tokens.get(i+3).type.equals("IDENTIFIER"))) {

                    int j = i + 4;

                    // 🔥 search for ; or : or {
                    while (j < tokens.size() &&
                          !(tokens.get(j).value.equals(";") ||
                            tokens.get(j).value.equals(":") ||
                            tokens.get(j).value.equals("{"))) {
                        j++;
                    }

                    if (j < tokens.size()) {
                        i = j + 1;
                    } else {
                        return false;
                    }

                } else {
                    return false;
                }
            }

            // 🔥 else ;
            else if (tokens.get(i).value.equals("else")) {

                int j = i + 1;

                while (j < tokens.size() &&
                      !(tokens.get(j).value.equals(";") ||
                        tokens.get(j).value.equals(":") ||
                        tokens.get(j).value.equals("{"))) {
                    j++;
                }

                if (j < tokens.size()) {
                    i = j + 1;
                } else {
                    return false;
                }
            }
            
            // while
            else if (tokens.get(i).value.equals("while")) {

                // check condition
                if (tokens.get(i+1).type.equals("IDENTIFIER") &&
                    tokens.get(i+2).type.equals("REL_OP") &&
                    (tokens.get(i+3).type.equals("NUMBER") || tokens.get(i+3).type.equals("IDENTIFIER"))) {

                    int j = i + 4;

                    // 🔥 find { or ;
                    while (j < tokens.size() &&
                          !(tokens.get(j).value.equals("{") || tokens.get(j).value.equals(";"))) {
                        j++;
                    }

                    if (j < tokens.size()) {
                        i = j + 1;
                    } else {
                        return false;
                    }

                } else {
                    return false;
                }
            }
            
            // break and continue
            else if (tokens.get(i).value.equals("break") ||
                    tokens.get(i).value.equals("continue")) {

               if (tokens.get(i+1).value.equals(";")) {
                   i += 2;
               } else {
                   return false;
               }
           }
            
            else if (tokens.get(i).value.equals("}")) {
                i++;
            }

            else {
                return false;
            }
        }

        return true;
    }
}