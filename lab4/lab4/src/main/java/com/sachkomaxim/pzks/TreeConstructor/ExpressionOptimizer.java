package com.sachkomaxim.pzks.TreeConstructor;

import com.sachkomaxim.pzks.ExpressionAnalyzer.Token;
import com.sachkomaxim.pzks.TreeConstructor.Node.*;

import java.util.*;

public class ExpressionOptimizer {
    private final List<String> logs = new ArrayList<>();
    private static final int MAX_ITERATIONS = 500;

    public List<String> getLogs() {
        return logs;
    }

    private void log(String message) {
        logs.add(message);
    }

    public AstNode optimize(List<Token> tokens) {
        logs.clear();

        try {
            AstNode root = AstParser.parse(tokens);

            // Basic optimization
            root = optimizeByRules(root);

            // Postprocessing: Convert the remaining unary minuses to binary form 0 - x
            AstNode finalTree = root.toBinaryForm(logs);

            return finalTree;
        } catch (Exception e) {
            System.err.println("\u001b[31mERROR: " + e.getMessage() + "\u001b[0m");
            System.err.println("\u001b[31mProgram terminated due to division by zero during optimization."
                    + "\u001b[0m");
            System.exit(1);
        }

        return null;
    }

    public AstNode optimizeByRules(AstNode root) {
        AstNode current = root;
        AstNode previous;
        int iterations = 0;

        do {
            previous = current;
            current = current.optimize(logs);
            iterations++;

            // Protection against infinite recursion
            if (iterations >= MAX_ITERATIONS) {
                logs.add("Warning: Safe iteration limit reached!");
                break;
            }
        } while (!current.equals(previous));

        return current;
    }
}
