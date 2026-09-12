package com.sachkomaxim.pzks;

import com.sachkomaxim.pzks.SyntaxAnalyzer.Lexer;
import com.sachkomaxim.pzks.SyntaxAnalyzer.Token;

import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        try (sc) {
            String text = getInputText(sc);

            System.out.println(text.toString());

            Lexer lexer = new Lexer(text);
            List<Token> tokens = lexer.tokenize();

            System.out.println();
            StringJoiner joiner = new StringJoiner(" + ");
            tokens.forEach(token -> joiner.add(token.toString()));
            System.out.print(joiner);
        } catch (Exception ex) {
            throw new RuntimeException("Error:" + ex.getMessage());
        }
    }

    private static String getInputText(Scanner scanner) {
        System.out.print("Expression: ");
        return scanner.nextLine();
    }
}
