package com.sachkomaxim.pzks;

import com.sachkomaxim.pzks.ConsoleWriter.CWriter;
import com.sachkomaxim.pzks.ExpressionAnalyzer.ExpressionAnalyzer;
import com.sachkomaxim.pzks.ExpressionAnalyzer.Token;
import com.sachkomaxim.pzks.FormsGenerator.*;
import com.sachkomaxim.pzks.TreeConstructor.*;
import com.sachkomaxim.pzks.TreeConstructor.Node.AstNode;
import com.sachkomaxim.pzks.TreeConstructor.Parallel.TreeNode;

import java.util.*;

public class Main {

    public static void main(String[] args) {
        Map<Integer, String> errors = new TreeMap<>();
        Scanner sc = new Scanner(System.in);

        try (sc) {
            String text = CWriter.getInputText(sc);

            ExpressionAnalyzer analyzer = new ExpressionAnalyzer(text, errors);
            List<Token> tokens = analyzer.analyze();

            System.out.println();
            CWriter.printInput(text, errors);
            if (!errors.isEmpty()) {
                CWriter.printErrors(text, errors);
                System.out.println();
                CWriter.printTokens(tokens);
            } else {
                System.out.println("Expression analysis complete with no errors");
                System.out.println();

                ExpressionOptimizer optimizer = new ExpressionOptimizer();
                AstNode optimizedTree = optimizer.optimize(tokens);

                System.out.println("Expression after optimization:");
                System.out.println(optimizedTree.toInfixString());
                System.out.println();
                System.out.println("List of optimizations:");
                for (String log : optimizer.getLogs()) {
                    System.out.println(log);
                }
                System.out.println();

                List<FormStep> aForms = AssociativeFormGenerator.generate(optimizedTree, 500);

                System.out.println("Associative forms:");
                int i = 0;

                System.out.println("\n" + "=".repeat(50));
                for (FormStep step : aForms) {
                    List<Token> stepTokens = new ArrayList<>();
                    step.tree().toTokens(stepTokens);

                    AstNode optTree = optimizer.optimize(stepTokens);

                    System.out.println(i + ") " + step.label());
                    System.out.println(optTree.toInfixString());
                    i++;
                    if (i < aForms.size()) System.out.println();
                }
                System.out.println("=".repeat(50));

                List<FormStep> dForms = DistributiveFormGenerator.generate(optimizedTree, 100000);

                System.out.println("Distributive forms:");
                i = 0;

                System.out.println("\n" + "=".repeat(50));
                for (FormStep step : dForms) {
                    List<Token> stepTokens = new ArrayList<>();
                    step.tree().toTokens(stepTokens);

                    AstNode optTree = optimizer.optimize(stepTokens);

                    System.out.println(i + ") " + step.label());
                    System.out.println(optTree.toInfixString());
                    i++;
                    if (i < dForms.size()) System.out.println();
                }
                System.out.println("=".repeat(50));

                AstNode balancedTree = TreeBalancer.balance(optimizedTree);
                System.out.println("Expression after balancing:");
                List<Token> resultTokens = new ArrayList<>();
                balancedTree.toTokens(resultTokens);

                CWriter.printExpressionByTokens(resultTokens);

                List<Token> postfixTokens = PostfixConverter.convertToPostfix(resultTokens);
                TreeNode parallelTree = ParallelGraphTree.buildTree(postfixTokens);

                System.out.println("\nExpression tree");
                ParallelGraphTree.printTree(parallelTree);
            }
        } catch (Exception ex) {
            throw new RuntimeException("Error:" + ex.getMessage());
        }
    }
}
