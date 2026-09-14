package com.sachkomaxim.pzks;

import com.sachkomaxim.pzks.SyntaxAnalyzer.Lexer;
import com.sachkomaxim.pzks.SyntaxAnalyzer.SyntaxAnalyzer;
import com.sachkomaxim.pzks.SyntaxAnalyzer.Token;

import java.util.*;

public class Main {
    static String Green = "\u001b[32m";
    static String Red = "\u001b[31m";
    static String Reset = "\u001b[0m";

    public static void main(String[] args) {
        Map<Integer, String> errors = new TreeMap<>();
        Scanner sc = new Scanner(System.in);

        try (sc) {
            String text = getInputText(sc);

            Lexer lexer = new Lexer(text, errors);
            List<Token> tokens = lexer.tokenize();

            SyntaxAnalyzer analyzer = new SyntaxAnalyzer(tokens, errors);
            analyzer.analyze();

            System.out.println();
            printInput(text, errors);
            if (!errors.isEmpty()) {
                printErrors(text, errors);
            } else {
                System.out.println("Expression analysis complete with no errors");
            }

            System.out.println();
            StringJoiner joiner = new StringJoiner(" + ");
            tokens.forEach(token -> joiner.add(token.toString()));
            System.out.print(joiner);
            System.out.println();
        } catch (Exception ex) {
            throw new RuntimeException("Error:" + ex.getMessage());
        }
    }

    private static String getInputText(Scanner scanner) {
        System.out.print("Expression: ");
        return scanner.nextLine();
    }

    private static void printInput(String input, Map<Integer, String> errors) {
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

    private static void printErrors(String input, Map<Integer, String> errors) {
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
