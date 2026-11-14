package com.sachkomaxim.pzks.ConsoleWriter;

import com.sachkomaxim.pzks.ExpressionAnalyzer.Token;
import com.sachkomaxim.pzks.FormsGenerator.FormStep;
import com.sachkomaxim.pzks.TreeConstructor.ExpressionOptimizer;
import com.sachkomaxim.pzks.TreeConstructor.Node.AstNode;

import java.util.*;

public class CWriter {
    static String Green = "\u001b[32m";
    static String Red = "\u001b[31m";
    static String Reset = "\u001b[0m";

    public static String getInputText(Scanner scanner) {
        System.out.print("Expression: ");
        return scanner.nextLine();
    }

    public static String getCommand(Scanner scanner, String line) {
        System.out.print(line);
        return scanner.nextLine();
    }

    public static void printInput(String input, Map<Integer, String> errors) {
        if (errors.isEmpty()) {
            System.out.println(Green + input + Reset);
        } else {
            StringBuilder textErrors = new StringBuilder();
            for (int i = 0; i < input.length(); i++) {
                char ch = input.charAt(i);

                if (errors.containsKey(i)) {
                    textErrors.append(Red).append(ch).append(Reset);
                } else {
                    textErrors.append(ch);
                }
            }
            System.out.println(textErrors.toString());
        }
    }

    public static void printTokens(List<Token> tokens) {
        StringJoiner joiner = new StringJoiner(" + ");
        tokens.forEach(token -> joiner.add(token.toString()));
        System.out.print(joiner);
        System.out.println();
    }

    public static void printExpressionByTokens(List<Token> tokens) {
        for (Token token : tokens) {
            System.out.print(token.toTreeString());
        }
        System.out.println();
    }

    public static void printFormSteps(
            String title, List<FormStep> forms, ExpressionOptimizer optimizer, List<List<String>> allExprLogs
    ) {
        System.out.println(title);
        System.out.println("\n" + "=".repeat(50));

        List<String> baseLogs = new ArrayList<>(optimizer.getLogs());

        int i = 0;
        for (FormStep step : forms) {
            List<Token> stepTokens = new ArrayList<>();
            step.tree().toTokens(stepTokens);

            List<String> variantLogs = new ArrayList<>(baseLogs);

            step = new FormStep(
                    optimizer.optimize(stepTokens),
                    step.label(),
                    step.level()
            );
            forms.set(i, step);

            variantLogs.addAll(optimizer.getLogs());
            allExprLogs.add(variantLogs);

            System.out.println(i + ") " + step.label());
            System.out.println(step.tree().toInfixString());
            i++;

            if (i < forms.size()) System.out.println();
        }
        System.out.println("=".repeat(50));
    }

    public static void printErrors(String input, Map<Integer, String> errors) {
        int inputLength = input.length();
        for (int i = 0; i < inputLength; i++) {
            if (errors.containsKey(i)) {
                System.out.print("^");
            } else {
                System.out.print(" ");
            }
        }
        System.out.println();
        errors.values().forEach(System.out::println);
    }
}
