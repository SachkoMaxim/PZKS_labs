package com.sachkomaxim.pzks.ExpressionAnalyzer;

import java.util.List;
import java.util.Map;

public class ExpressionAnalyzer {
    private final String input;
    private final Map<Integer, String> errors;

    public ExpressionAnalyzer(String input, Map<Integer, String> errors) {
        this.input = input;
        this.errors = errors;
    }

    public List<Token> analyze() {
        Lexer lexer = new Lexer(input, errors);
        List<Token> tokens = lexer.tokenize();

        SyntaxAnalyzer analyzer = new SyntaxAnalyzer(tokens, errors);
        analyzer.analyze();

        return tokens;
    }
}
