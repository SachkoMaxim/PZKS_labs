package com.sachkomaxim.pzks.ConsoleWriter;

import com.sachkomaxim.pzks.ExpressionAnalyzer.Token;

import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.StringJoiner;

public class CWriter {
    static String Green = "\u001b[32m";
    static String Red = "\u001b[31m";
    static String Reset = "\u001b[0m";

    public static String getInputText(Scanner scanner) {
        System.out.print("Expression: ");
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
