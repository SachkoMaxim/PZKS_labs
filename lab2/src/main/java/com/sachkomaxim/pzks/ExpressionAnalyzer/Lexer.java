package com.sachkomaxim.pzks.ExpressionAnalyzer;

import java.util.*;

public class Lexer {
    private final String input;
    private final Map<Integer, String> errors;

    private int pos = 0;
    private char currentCh;

    private static final Map<Character, TokenType> OPERATORS = Map.ofEntries(
            Map.entry('+', TokenType.A_OP),
            Map.entry('-', TokenType.A_OP),
            Map.entry('*', TokenType.A_OP),
            Map.entry('/', TokenType.A_OP),
            Map.entry('^', TokenType.A_OP),
            Map.entry('&', TokenType.A_OP),
            Map.entry('|', TokenType.A_OP),
            Map.entry('!', TokenType.A_OP),
            Map.entry('(', TokenType.L_BRACK),
            Map.entry(')', TokenType.R_BRACK),
            Map.entry(',', TokenType.COMMA)
    );

    private static final Map<String, TokenType> ID_OP = Map.of(
            "++", TokenType.INC_DEC,
            "--", TokenType.INC_DEC
    );

    private static final List<String> FUNC_OP = List.of(
            "mod", "div"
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
                    tokens.add(readConst(tokens));
                } else if (Character.isLetter(currentCh)) {
                    tokens.add(readVar(tokens));
                } else if (OPERATORS.containsKey(currentCh)) {
                    tokens.add(readOp());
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

    private Token readConst(List<Token> tokens) {
        int startPos = pos;
        StringBuilder res = new StringBuilder();

        if (!tokens.isEmpty() && (tokens.getLast().type == TokenType.R_BRACK
                || tokens.getLast().type == TokenType.VAR
                || tokens.getLast().type == TokenType.CONST)) {
            tokens.add(new Token(TokenType.A_OP, pos, "*", true));
        }

        if (currentCh == '0' && pos + 1 < input.length()) {
            char nextCh = input.charAt(pos + 1);
            if (nextCh == 'x' || nextCh == 'X') {
                readHexConst(res);
            } else if (nextCh == 'b' || nextCh == 'B') {
                readBinConst(res);
            } else {
                readDecConst(res);
            }
        } else {
            readDecConst(res);
        }

        skipWhitespace();
        if (Character.isLetterOrDigit(currentCh) || currentCh == '(') {
            tokens.add(new Token(TokenType.CONST, startPos, res.toString(), false));
            return new Token(TokenType.A_OP, pos, "*", true);
        }

        return new Token(TokenType.CONST, startPos, res.toString(), false);
    }

    private void readHexConst (StringBuilder res) {
        for (int i = 0; i < 2; i++) {
            res.append(currentCh);
            advance();
        }

        boolean hasDot = false;
        while (isHexDigit(currentCh) || currentCh == '.') {
            if (currentCh == '.') {
                if (hasDot) break;
                hasDot = true;
            }

            res.append(currentCh);
            advance();
        }
    }

    private void readBinConst (StringBuilder res) {
        for (int i = 0; i < 2; i++) {
            res.append(currentCh);
            advance();
        }

        boolean hasDot = false;
        while (isBinDigit(currentCh) || currentCh == '.') {
            if (currentCh == '.') {
                if (hasDot) break;
                hasDot = true;
            }

            res.append(currentCh);
            advance();
        }
    }

    private void readDecConst (StringBuilder res) {
        boolean hasDot = false;
        while (Character.isDigit(currentCh) || currentCh == '.') {
            if (currentCh == '.') {
                if (hasDot) break;
                hasDot = true;
            }

            res.append(currentCh);
            advance();
        }
    }

    private Token readVar(List<Token> tokens) {
        int startPos = pos;
        StringBuilder res = new StringBuilder();

        if (!tokens.isEmpty() && (tokens.getLast().type == TokenType.R_BRACK
                || tokens.getLast().type == TokenType.VAR
                || tokens.getLast().type == TokenType.CONST)) {
            tokens.add(new Token(TokenType.A_OP, pos, "*", true));
        }

        while (Character.isLetterOrDigit(currentCh)) {
            res.append(currentCh);
            advance();
        }

        skipWhitespace();
        if (currentCh == '(' || FUNC_OP.contains(res.toString())) {
            return new Token(TokenType.FUNC, startPos, res.toString(),  false);
        }

        if (Character.isLetterOrDigit(currentCh)) {
            tokens.add(new Token(TokenType.VAR, startPos, res.toString(),  false));
            return new Token(TokenType.A_OP, pos, "*", true);
        }

        return new Token(TokenType.VAR, startPos, res.toString(),  false);
    }

    private Token readOp() {
        Token op;
        String id_op = pos + 1 < input.length()
                ? String.valueOf(currentCh) + input.charAt(pos + 1)
                : String.valueOf(currentCh);
        if (ID_OP.containsKey(id_op)) {
            int startPos = pos;
            advance();
            op = new Token(TokenType.INC_DEC, startPos, id_op, false);
            advance();
        }
        else {
            op = new Token(OPERATORS.get(currentCh), pos,
                    String.valueOf(currentCh), false);
            advance();
        }

        return op;
    }

    private boolean isHexDigit(char ch) {
        return Character.isDigit(ch)
                || (ch >= 'a' && ch <= 'f')
                || (ch >= 'A' && ch <= 'F');
    }

    private boolean isBinDigit(char ch) {
        return ch == '0' || ch == '1';
    }
}
