package com.sachkomaxim.pzks;

import com.sachkomaxim.pzks.SyntaxAnalyzer.Lexer;
import com.sachkomaxim.pzks.SyntaxAnalyzer.SyntaxAnalyzer;
import com.sachkomaxim.pzks.SyntaxAnalyzer.Token;

import java.util.*;

public class Main {
    public static void main(String[] args) {
        Map<Integer, String> errors = new TreeMap<>();
        Scanner sc = new Scanner(System.in);

        try (sc) {
            String text = getInputText(sc);

            Lexer lexer = new Lexer(text, errors);
            List<Token> tokens = lexer.tokenize();

            System.out.println();
            StringJoiner joiner = new StringJoiner(" + ");
            tokens.forEach(token -> joiner.add(token.toString()));
            System.out.print(joiner);
            System.out.println();

            SyntaxAnalyzer analyzer = new SyntaxAnalyzer(tokens, errors);
            analyzer.analyze();

            System.out.println();
            System.out.println(text.toString());
            if (!errors.isEmpty()) {
                printErrors(text, errors);
            } else {
                System.out.println("Syntax analysis complete with no errors");
            }
        } catch (Exception ex) {
            throw new RuntimeException("Error:" + ex.getMessage());
        }
    }

    private static String getInputText(Scanner scanner) {
        System.out.print("Expression: ");
        return scanner.nextLine();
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
