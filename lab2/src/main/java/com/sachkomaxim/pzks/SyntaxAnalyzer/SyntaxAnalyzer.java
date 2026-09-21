package com.sachkomaxim.pzks.SyntaxAnalyzer;

import java.util.*;

public class SyntaxAnalyzer {
    private final List<Token> tokens;
    private final Map<Integer, String> errors;
    private TokenType currentState;

    private static final Map<TokenType, List<TokenType>> TRANSITIONS =
            Map.ofEntries(
                    Map.entry(TokenType.START, List.of(TokenType.CONST,
                            TokenType.VAR, TokenType.FUNC, TokenType.L_BRACK,
                            TokenType.A_OP)),

                    Map.entry(TokenType.CONST, List.of(TokenType.A_OP,
                            TokenType.R_BRACK, TokenType.COMMA, TokenType.END)),

                    Map.entry(TokenType.VAR, List.of(TokenType.A_OP,
                            TokenType.R_BRACK, TokenType.COMMA, TokenType.END,
                            TokenType.INC_DEC)),

                    Map.entry(TokenType.FUNC, List.of(TokenType.L_BRACK)),

                    Map.entry(TokenType.A_OP, List.of(TokenType.CONST,
                            TokenType.VAR, TokenType.FUNC, TokenType.L_BRACK,
                            TokenType.A_OP)),

                    Map.entry(TokenType.INC_DEC, List.of(TokenType.R_BRACK,
                            TokenType.A_OP, TokenType.COMMA)),

                    Map.entry(TokenType.L_BRACK, List.of(TokenType.CONST,
                            TokenType.VAR, TokenType.FUNC, TokenType.L_BRACK,
                            TokenType.R_BRACK, TokenType.A_OP)),

                    Map.entry(TokenType.R_BRACK, List.of(TokenType.A_OP,
                            TokenType.R_BRACK, TokenType.COMMA, TokenType.END)),

                    Map.entry(TokenType.COMMA, List.of(TokenType.CONST,
                            TokenType.VAR, TokenType.FUNC, TokenType.L_BRACK,
                            TokenType.A_OP))
            );

    private static final List<String> EXCEPT_OP = List.of(
            "+", "-", "!"
    );

    private static final List<String> FUNC_OP = List.of(
            "mod", "div"
    );

    public SyntaxAnalyzer(List<Token> tokens, Map<Integer, String> errors) {
        this.tokens = tokens;
        this.errors = errors;
        this.currentState = TokenType.WAIT;
    }

    public void analyze() {
        if (tokens.isEmpty()) {
            return;
        }
        checkStart();
        checkTransitions();
        checkStructureAndFunctions();
        checkEnd();
    }

    private void checkStart() {
        currentState = TokenType.START;
        Token first = tokens.getFirst();

        if (!TRANSITIONS.getOrDefault(currentState, List.of()).contains(first.type)) {
            errors.put(first.pos, "Error at position " + first.pos
                    + ": Invalid start with " + first.type);
        } else if (first.type == TokenType.A_OP && !EXCEPT_OP.contains(first.val)) {
            errors.put(first.pos, "Error at position " + first.pos
                    + ": Only '+' or '-' are allowed as operators at "
                    + "the start of an expression"
            );
        }
    }

    private void checkTransitions() {
        Token previous = null;
        for (int i = 0; i < tokens.size(); i++) {
            Token token = tokens.get(i);

            if (previous != null) {
                List<TokenType> allowedNext =
                        TRANSITIONS.getOrDefault(currentState, List.of());

                if (!allowedNext.contains(token.type)) {
                    errors.put(token.pos, "Error at position " + token.pos
                            + ": " + token.type + " cannot follow "
                            + previous.type
                    );
                }
            }

            if (token.type == TokenType.A_OP) {
                boolean isCurrentUnary = (currentState == TokenType.START
                        || currentState == TokenType.L_BRACK
                        || currentState == TokenType.A_OP
                        || currentState == TokenType.COMMA);

                if (isCurrentUnary) {
                    if (!EXCEPT_OP.contains(token.val)) {
                        errors.put(token.pos, "Error at position " + token.pos
                                + ": Operator '" + token.val
                                + "' is not allowed as unary");
                    }

                    if (i < tokens.size() - 1
                            && tokens.get(i + 1).type == TokenType.A_OP) {
                        Token nextToken = tokens.get(i + 1);
                        errors.put(nextToken.pos, "Error at position " + nextToken.pos
                                + ": Too many operators");
                    }
                }
            }

            previous = token;
            currentState = previous.type;
        }
    }

    private void checkStructureAndFunctions() {
        Deque<Token> bracketStack = new ArrayDeque<>();
        // Stack to track if bracket is part of a function
        Deque<Boolean> isFunctionPartStack = new ArrayDeque<>();
        Deque<Integer> funcPos = new ArrayDeque<>();
        Deque<Integer> argumentCountStack = new ArrayDeque<>();

        for (int i = 0; i < tokens.size(); i++) {
            Token token = tokens.get(i);

            if (token.type == TokenType.L_BRACK) {
                bracketStack.push(token);

                boolean isFunc = (i > 0 && tokens.get(i - 1).type == TokenType.FUNC);
                isFunctionPartStack.push(isFunc);

                if (isFunc) {
                    funcPos.push(i - 1);
                }

                // Validation of empty brackets
                if (i + 1 < tokens.size() && tokens.get(i + 1).type == TokenType.R_BRACK) {
                    if (!isFunc || FUNC_OP.contains(tokens.get(i - 1).val)) {
                        argumentCountStack.push(0);
                        errors.put(token.pos, "Error at position " + token.pos
                                + ": Empty brackets are only allowed for function calls");
                    } else {
                        argumentCountStack.push(0);
                    }
                } else {
                    argumentCountStack.push(1);
                }
            } else if (token.type == TokenType.R_BRACK) {
                if (!bracketStack.isEmpty()) {
                    bracketStack.pop();
                    Boolean isClosedFunc = isFunctionPartStack.pop();
                    int pos = funcPos.pop();
                    int argsCount = argumentCountStack.pop();

                    if (isClosedFunc && FUNC_OP.contains(tokens.get(pos).val)) {
                        if (argsCount != 2) {
                            errors.put(token.pos, "Error at position " + token.pos
                                    + ": Functions div or mod must have exactly "
                                    + "2 arguments, but found " + argsCount);
                        }
                    }
                } else {
                    errors.put(token.pos, "Error at position " + token.pos
                            + ": Too many closing brackets");
                }
            } else if (token.type == TokenType.COMMA) {
                // Check if comma inside the function by checking if there are open brackets in function
                boolean insideFunction = !isFunctionPartStack.isEmpty() && isFunctionPartStack.peek();

                if (!insideFunction) {
                    errors.put(token.pos, "Error at position " + token.pos
                            + ": Comma is only allowed inside function arguments");
                }

                if (i > 0 && tokens.get(i - 1).type == TokenType.L_BRACK) {
                    errors.put(token.pos, "Error at position " + token.pos
                            + ": Empty argument before comma");
                }

                if (i + 1 < tokens.size() && (tokens.get(i + 1).type == TokenType.R_BRACK
                        || tokens.get(i + 1).type == TokenType.COMMA)) {
                    errors.put(token.pos, "Error at position " + token.pos
                            + ": Empty argument after comma");
                }

                if (!argumentCountStack.isEmpty() && insideFunction) {
                    int currentArgs = argumentCountStack.pop();
                    argumentCountStack.push(currentArgs + 1);
                }
            }
        }

        while (!bracketStack.isEmpty()) {
            Token unmatched = bracketStack.pop();
            errors.put(unmatched.pos, "Error at position " + unmatched.pos
                    + ": Too many opening brackets");
        }
    }

    private void checkEnd() {
        Token last = tokens.getLast();
        currentState =  last.type;
        if (!TRANSITIONS.getOrDefault(currentState, List.of()).contains(TokenType.END)) {
            errors.put(last.pos, "Error at position " + last.pos
                    + ": Invalid end with " + last.type);
        } else {
            currentState = TokenType.END;
        }
    }
}
