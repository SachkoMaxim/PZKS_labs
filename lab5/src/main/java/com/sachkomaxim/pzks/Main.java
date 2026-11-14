package com.sachkomaxim.pzks;

import com.sachkomaxim.pzks.ConsoleWriter.CWriter;
import com.sachkomaxim.pzks.ExpressionAnalyzer.ExpressionAnalyzer;
import com.sachkomaxim.pzks.ExpressionAnalyzer.Token;
import com.sachkomaxim.pzks.FormsGenerator.*;
import com.sachkomaxim.pzks.Solver.*;
import com.sachkomaxim.pzks.Solver.SnapshotState.TaskNode;
import com.sachkomaxim.pzks.TreeConstructor.*;
import com.sachkomaxim.pzks.TreeConstructor.Node.AstNode;
import com.sachkomaxim.pzks.TreeConstructor.Parallel.TreeNode;

import java.util.*;

public class Main {

    public static void main(String[] args) {
        Map<Integer, String> errors = new TreeMap<>();

        try (Scanner sc = new Scanner(System.in)) {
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
                CWriter.printTokens(tokens);

                ExpressionOptimizer optimizer = new ExpressionOptimizer();
                AstNode optimizedTree = optimizer.optimize(tokens);

                List<List<String>> allExprLogs = new ArrayList<>();

                List<FormStep> expressions = optimizeByMethod(sc, optimizedTree, optimizer, allExprLogs);
                solveExpression(expressions, sc, allExprLogs);
            }
        } catch (Exception ex) {
            System.err.println(ex.getMessage());
        }
    }

    private static List<FormStep> optimizeByMethod(
            Scanner sc, AstNode optimizedTree, ExpressionOptimizer optimizer, List<List<String>> allExprLogs
    ) {
        String command = CWriter.getCommand(
                sc,
                "Write optimization command (0 - none, a - associative, d - distributive): "
        );

        switch (command) {
            case "0":
                List<FormStep> zeroForm = new ArrayList<>(
                        List.of(new FormStep(optimizedTree, "Optimized form"))
                );
                CWriter.printFormSteps("Optimized form:", zeroForm, optimizer, allExprLogs);
                return zeroForm;
            case "a":
                List<FormStep> aForms = AssociativeFormGenerator.generate(optimizedTree, 500);
                CWriter.printFormSteps("Associative forms:", aForms, optimizer, allExprLogs);
                return aForms;
            case "d":
                List<FormStep> dForms = DistributiveFormGenerator.generate(optimizedTree, 100000);
                CWriter.printFormSteps("Distributive forms:", dForms, optimizer, allExprLogs);
                return dForms;
            default:
                throw new IllegalArgumentException("Error: Invalid command \"" + command + "\"");
        }
    }

    private static void solveExpression(List<FormStep> forms, Scanner sc, List<List<String>> allExprLogs) {
        if (forms.isEmpty()) {
            throw new IllegalArgumentException("Error: No forms found");
        }

        if (forms.size() == 1) {
            AstNode exp = forms.getFirst().tree();
            List<TaskNode> tasks = makeTasks(exp, allExprLogs.getFirst());

            StaticPipelineSimulator.simulate(tasks);
        } else {
            String commandStr = CWriter.getCommand(
                    sc,
                    "Write form number (from 0 to " + (forms.size() - 1) + "): "
            );
            int command;
            try {
                command = Integer.parseInt(commandStr);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(
                        "Error: Command must be a number, but got \"" + commandStr + "\""
                );
            }

            if (command < 0 ||  command >= forms.size()) {
                throw new IllegalArgumentException("Error: Invalid form number \"" + command + "\"");
            } else {
                AstNode exp = forms.get(command).tree();
                List<TaskNode> tasks = makeTasks(exp, allExprLogs.get(command));

                StaticPipelineSimulator.simulate(tasks);
            }
        }
    }

    private static List<TaskNode> makeTasks(AstNode exp, List<String> logs) {
        System.out.println("List of optimizations:");
        for (String log : logs) {
            System.out.println(log);
        }

        AstNode balancedTree = TreeBalancer.balance(exp);
        System.out.println("\nExpression after balancing:");
        List<Token> resultTokens = new ArrayList<>();
        balancedTree.toTokens(resultTokens);

        CWriter.printExpressionByTokens(resultTokens);

        List<Token> postfixTokens = PostfixConverter.convertToPostfix(resultTokens);
        TreeNode parallelTree = ParallelGraphTree.buildTree(postfixTokens);

        System.out.println("\nExpression tree");
        ParallelGraphTree.printTree(parallelTree);

        System.out.println();

        GraphBuilder graphBuilder = new GraphBuilder();
        List<TaskNode> tasks = graphBuilder.buildGraph(parallelTree);
        graphBuilder.printGraphInfo(tasks);

        return tasks;
    }
}
