package com.sachkomaxim.pzks.SyntaxAnalyzer;

import java.util.*;

public class Lexer {
    private final String input;
    private int pos = 0;
    private char currentCh;

    public Lexer(String input) {
        this.input = input;
        this.currentCh = input.isEmpty() ? '\0' : input.charAt(pos);
    }

    public List<Token> tokenize() {
        List<Token> tokens = new ArrayList<>();
        Map<Integer, String> errors = new TreeMap<>();
        while (currentCh != '\0') {
            try {
                skipWhitespace();

                if (Character.isDigit(currentCh)) {
                    tokens.add(readConst(errors));
                } else if (Character.isLetter(currentCh)) {
                    tokens.add(readVar());
                } else if (OPERATORS.containsKey(currentCh)) {
                    tokens.add(new Token(OPERATORS.get(currentCh), pos, String.valueOf(currentCh)));
                    advance();
                } else {
                    throw new RuntimeException("Error at position " + pos + ": Unexpected character (" + currentCh + ")");
                }
            } catch (RuntimeException e) {
                errors.put(pos, e.getMessage());
                advance();
            }
        }
        if (!errors.isEmpty()) printErrors(errors);
        return tokens;
    }

    private static final Map<Character, TokenType> OPERATORS = Map.of(
            '+', TokenType.A_OP,
            '-', TokenType.A_OP,
            '*', TokenType.A_OP,
            '/', TokenType.A_OP,
            '(', TokenType.L_BRACK,
            ')', TokenType.R_BRACK,
            ',', TokenType.COMMA
    );

    private void advance() {
        pos++;
        currentCh = pos < input.length() ? input.charAt(pos) : '\0';
    }

    private void skipWhitespace() {
        while (Character.isWhitespace(currentCh)) {
            advance();
        }
    }

    private Token readConst(Map<Integer, String> errors) {
        int startPos = pos;
        StringBuilder res = new StringBuilder();
        while (Character.isDigit(currentCh)) {
            res.append(currentCh);
            advance();
        }
        if (Character.isLetter(currentCh)) {
            errors.put(pos, "Error at position " + pos + ": Invalid character after number: '" + currentCh + "'");
        }
        return new Token(TokenType.CONST, startPos, res.toString());
    }

    private Token readVar() {
        int startPos = pos;
        StringBuilder res = new StringBuilder();
        while (Character.isLetterOrDigit(currentCh)) {
            res.append(currentCh);
            advance();
        }
        skipWhitespace();
        if (currentCh == '(') {
            return new Token(TokenType.FUNC, startPos, res.toString());
        }
        return new Token(TokenType.VAR, startPos, res.toString());
    }

    private void printErrors(Map<Integer, String> errors) {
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
