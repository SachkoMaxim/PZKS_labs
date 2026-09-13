package com.sachkomaxim.pzks.SyntaxAnalyzer;

import java.util.*;

public class Lexer {
    private final String input;
    private final Map<Integer, String> errors;

    private int pos = 0;
    private char currentCh;

    private static final Map<Character, TokenType> OPERATORS = Map.of(
            '+', TokenType.A_OP,
            '-', TokenType.A_OP,
            '*', TokenType.A_OP,
            '/', TokenType.A_OP,
            '(', TokenType.L_BRACK,
            ')', TokenType.R_BRACK,
            ',', TokenType.COMMA
    );

    private static final Map<String, TokenType> ID_OP = Map.of(
            "++", TokenType.INC_DEC,
            "--", TokenType.INC_DEC
    );

    public Lexer(String input, Map<Integer, String> errors) {
        this.input = input;
        this.errors = errors;
        this.currentCh = input.isEmpty() ? '\0' : input.charAt(pos);
    }

    public List<Token> tokenize() {
        List<Token> tokens = new ArrayList<>();
        while (currentCh != '\0') {
            try {
                skipWhitespace();

                if (Character.isDigit(currentCh)) {
                    tokens.add(readConst(errors));
                } else if (Character.isLetter(currentCh)) {
                    tokens.add(readVar());
                } else if (OPERATORS.containsKey(currentCh)) {
                    String id_op = pos + 1 < input.length()
                            ? String.valueOf(currentCh) + input.charAt(pos + 1)
                            : String.valueOf(currentCh);
                    if (ID_OP.containsKey(id_op)) {
                        int startPos = pos;
                        advance();
                        tokens.add(new Token(TokenType.INC_DEC, startPos, id_op));
                        advance();
                    }
                    else {
                        tokens.add(new Token(OPERATORS.get(currentCh), pos, String.valueOf(currentCh)));
                        advance();
                    }
                } else {
                    throw new RuntimeException("Error at position " + pos
                            + ": Unexpected character (" + currentCh + ")");
                }
            } catch (RuntimeException e) {
                errors.put(pos, e.getMessage());
                advance();
            }
        }
        return tokens;
    }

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
        boolean hasDot = false;

        while (Character.isDigit(currentCh) || currentCh == '.') {
            if (currentCh == '.') {
                if (hasDot) break;
                hasDot = true;
            }

            res.append(currentCh);
            advance();
        }
        if (Character.isLetter(currentCh)) {
            errors.put(pos, "Error at position " + pos +
                    ": Invalid character after number: '" + currentCh + "'");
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
}
