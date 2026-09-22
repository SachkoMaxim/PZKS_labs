package com.sachkomaxim.pzks.ExpressionAnalyzer;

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

    private static class BracketContext {
        final Token token;
        final String isFunction;
        int argCount;

        BracketContext(Token token, String isFunction, int argCount) {
            this.token = token;
            this.isFunction = isFunction;
            this.argCount = argCount;
        }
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
        // Stack to track if bracket is part of a function by checking name
        // (null if not function bracket), number of open brackets,
        // number of arguments in function (0 if not a function)
        Deque<BracketContext> bracketStack = new ArrayDeque<>();

        for (int i = 0; i < tokens.size(); i++) {
            Token token = tokens.get(i);

            if (token.type == TokenType.L_BRACK) {
                String isFunc = (i > 0 && tokens.get(i - 1).type == TokenType.FUNC)
                        ? tokens.get(i - 1).val : null;

                boolean isEmptyBrackets = (i + 1 < tokens.size()
                        && tokens.get(i + 1).type == TokenType.R_BRACK);
                int initArgs = isEmptyBrackets ? 0 : 1;

                bracketStack.push(new BracketContext(token, isFunc, initArgs));

                // Validation of empty brackets
                if (isEmptyBrackets && (isFunc == null
                        || FUNC_OP.contains(tokens.get(i - 1).val))) {
                        errors.put(token.pos, "Error at position " + token.pos
                                + ": Empty brackets are only allowed for function calls");
                }
            } else if (token.type == TokenType.R_BRACK) {
                if (!bracketStack.isEmpty()) {
                    BracketContext context = bracketStack.pop();

                    if (context.isFunction != null && FUNC_OP.contains(context.isFunction)
                            && context.argCount != 2) {
                            errors.put(token.pos, "Error at position " + token.pos
                                    + ": Functions div or mod must have exactly "
                                    + "2 arguments, but found " + context.argCount);
                    }
                } else {
                    errors.put(token.pos, "Error at position " + token.pos
                            + ": Too many closing brackets");
                }
            } else if (token.type == TokenType.COMMA) {
                // Check if comma inside the function by checking if there are open brackets in function
                BracketContext curContext = bracketStack.peek();
                boolean insideFunction = curContext != null && curContext.isFunction != null;

                if (!insideFunction) {
                    errors.put(token.pos, "Error at position " + token.pos
                            + ": Comma is only allowed inside function arguments");
                } else {
                    curContext.argCount++;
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
            }
        }

        while (!bracketStack.isEmpty()) {
            Token unmatched = bracketStack.pop().token;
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
