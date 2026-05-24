package semantic;

import java.util.*;

public class SemanticAnalyzer {

    // 🔥 Symbol Table (stores variables)
	private Map<String, Object> symbolTable = new HashMap<>();

    // ✅ Declare variable
	public boolean declare(String var, Object value, String type) {

	    if (symbolTable.containsKey(var)) {
	        System.out.println("Error: Variable already declared -> " + var);
	        return false;
	    }

	    // 🔥 Type checking
	    if (type.equals("int") && !(value instanceof Integer)) {
	        System.out.println("Type Error: Expected int for " + var);
	        return false;
	    }

	    if (type.equals("String") && !(value instanceof String)) {
	        System.out.println("Type Error: Expected String for " + var);
	        return false;
	    }

	    symbolTable.put(var, value);
	    return true;
	}

	// update
	public void update(String var, Object value) {

	    if (!symbolTable.containsKey(var)) {
	        throw new RuntimeException("Variable not declared: " + var);
	    }

	    symbolTable.put(var, value);
	}
	
	// ✅ Get variable value
	public Object getValue(String var) {

	    if (!symbolTable.containsKey(var)) {
	        throw new RuntimeException("Variable not declared -> " + var);
	    }

	    return symbolTable.get(var);
	}

}