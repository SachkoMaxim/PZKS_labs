package com.sachkomaxim.pzks.TreeConstructor;

import com.sachkomaxim.pzks.ExpressionAnalyzer.Token;
import com.sachkomaxim.pzks.ExpressionAnalyzer.TokenType;
import com.sachkomaxim.pzks.TreeConstructor.Node.*;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public class AstParser {

    public static AstNode parse(List<Token> tokens) {
        Deque<AstNode> nodeStack = new ArrayDeque<>();
        Deque<Token> opStack = new ArrayDeque<>();

        boolean isUnaryContext = true;

        for (Token token : tokens) {
            if (token.type == TokenType.CONST || token.type == TokenType.VAR) {
                nodeStack.push(new ValueNode(token.val, token.pos, token.type == TokenType.CONST));
                isUnaryContext = false;
            } else if (token.type == TokenType.FUNC || token.type == TokenType.L_BRACK) {
                opStack.push(token);
                isUnaryContext = true;
            } else if (token.type == TokenType.COMMA) {
                // Collapse everything inside the first argument
                // of the function to the opening bracket
                while (!opStack.isEmpty() && opStack.peek().type != TokenType.L_BRACK) {
                    processNode(nodeStack, opStack.pop());
                }
                isUnaryContext = true;
            } else if (token.type == TokenType.R_BRACK) {
                while (!opStack.isEmpty() && opStack.peek().type != TokenType.L_BRACK) {
                    processNode(nodeStack, opStack.pop());
                }
                opStack.pop(); // Delete L_BRACK

                // Check if this bracket closed the function
                if (!opStack.isEmpty() && opStack.peek().type == TokenType.FUNC) {
                    Token funcToken = opStack.pop();
                    AstNode rightArg = nodeStack.pop();
                    AstNode leftArg = nodeStack.pop();

                    nodeStack.push(new FuncNode(funcToken.val, funcToken.pos, leftArg, rightArg));
                }
                isUnaryContext = false;
            } else if (token.type == TokenType.A_OP) {
                if (isUnaryContext && ("-".equals(token.val) || "+".equals(token.val))) {
                    Token unaryToken = new Token(TokenType.A_OP, token.pos, "u" + token.val, false);
                    opStack.push(unaryToken);
                } else {
                    while (!opStack.isEmpty() && opStack.peek().type == TokenType.A_OP &&
                            getPriority(opStack.peek().val) >= getPriority(token.val)) {
                        processNode(nodeStack, opStack.pop());
                    }
                    opStack.push(token);
                }
                isUnaryContext = true;
            }
        }

        while (!opStack.isEmpty()) {
            processNode(nodeStack, opStack.pop());
        }

        return nodeStack.pop();
    }

    private static void processNode(Deque<AstNode> nodeStack, Token opToken) {
        // If it is a unary operator, it takes only ONE node from the stack.
        if (opToken.val.equals("u-") || opToken.val.equals("u+") || opToken.val.equals("!")) {
            AstNode child = nodeStack.pop();
            nodeStack.push(new OpNode(opToken.val, opToken.pos, null, child));
        } else {
            AstNode right = nodeStack.pop();
            AstNode left = nodeStack.pop();
            nodeStack.push(new OpNode(opToken.val, opToken.pos, left, right));
        }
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
