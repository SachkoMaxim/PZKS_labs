package com.sachkomaxim.pzks;

import com.sachkomaxim.pzks.ConsoleWriter.CWriter;
import com.sachkomaxim.pzks.ExpressionAnalyzer.ExpressionAnalyzer;
import com.sachkomaxim.pzks.ExpressionAnalyzer.Token;
import com.sachkomaxim.pzks.TreeConstructor.ExpressionOptimizer;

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

                ExpressionOptimizer optimizer = new ExpressionOptimizer(tokens);
                optimizer.analyze();
                CWriter.printTokens(tokens);
            }
        } catch (Exception ex) {
            throw new RuntimeException("Error:" + ex.getMessage());
        }
    }
}
