package com.sachkomaxim.pzks.TreeConstructor;

import com.sachkomaxim.pzks.ExpressionAnalyzer.Token;
import com.sachkomaxim.pzks.ExpressionAnalyzer.TokenType;

import java.util.*;

public class PostfixConverter {
    public static List<Token> convertToPostfix(List<Token> infixTokens) {
        List<Token> postfix = new ArrayList<>();
        Deque<Token> opStack = new ArrayDeque<>();

        for (Token token : infixTokens) {
            if (token.type == TokenType.CONST || token.type == TokenType.VAR) {
                postfix.add(token);
            }
            else if (token.type == TokenType.FUNC || token.type == TokenType.L_BRACK) {
                opStack.push(token);
            }
            else if (token.type == TokenType.COMMA) {
                while (!opStack.isEmpty() && opStack.peek().type != TokenType.L_BRACK) {
                    postfix.add(opStack.pop());
                }
            }
            else if (token.type == TokenType.R_BRACK) {
                while (!opStack.isEmpty() && opStack.peek().type != TokenType.L_BRACK) {
                    postfix.add(opStack.pop());
                }
                opStack.pop(); // delete L_BRACK

                if (!opStack.isEmpty() && opStack.peek().type == TokenType.FUNC) {
                    postfix.add(opStack.pop());
                }
            }
            else if (token.type == TokenType.A_OP) {
                while (!opStack.isEmpty() && opStack.peek().type == TokenType.A_OP &&
                        getPriority(opStack.peek().val) >= getPriority(token.val)) {
                    postfix.add(opStack.pop());
                }
                opStack.push(token);
            }
        }

        while (!opStack.isEmpty()) {
            postfix.add(opStack.pop());
        }
        return postfix;
    }

    private static int getPriority(String op) {
        return switch (op) {
            case "u-", "u+", "!" -> 4;
            case "^" -> 3;
            case "*", "/", "div", "mod" -> 2;
            case "+", "-", "&", "|" -> 1;
            default -> 0;
        };
    }
}
