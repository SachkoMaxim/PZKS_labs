package com.sachkomaxim.pzks.TreeConstructor.Node;

import com.sachkomaxim.pzks.ExpressionAnalyzer.Token;
import com.sachkomaxim.pzks.ExpressionAnalyzer.TokenType;

import java.util.List;

public record FuncNode(String funcName, int pos, AstNode left, AstNode right) implements AstNode {

    @Override
    public int getPriority() {
        return 10;
    }

    @Override
    public String toInfixString() {
        return funcName + "(" + left.toInfixString()
                + ", " + right.toInfixString() + ")";
    }

    @Override
    public AstNode toBinaryForm(List<String> logs) {
        return new FuncNode(funcName, pos, left.toBinaryForm(logs), right.toBinaryForm(logs));
    }

    @Override
    public void toTokens(List<Token> tokenList) {
        tokenList.add(new Token(TokenType.FUNC, pos, funcName, false));
        tokenList.add(new Token(TokenType.L_BRACK, pos, "(", false));
        left.toTokens(tokenList);
        tokenList.add(new Token(TokenType.COMMA, pos, ",", false));
        right.toTokens(tokenList);
        tokenList.add(new Token(TokenType.R_BRACK, pos, ")", false));
    }

    @Override
    public AstNode optimize(List<String> logs) {
        AstNode optLeft = left.optimize(logs);
        AstNode optRight = right.optimize(logs);

        String name = funcName.toLowerCase();
        boolean isDiv = "div".equals(name);
        boolean isMod = "mod".equals(name);

        if (!isDiv && !isMod) {
            // If the nodes have changed, return a new object
            // otherwise return ourselves
            return (optLeft == left && optRight == right) ? this
                    : new FuncNode(funcName, pos, optLeft, optRight);
        }

        boolean lIsConst = optLeft instanceof ValueNode l && l.isConst();
        boolean rIsConst = optRight instanceof ValueNode r && r.isConst();

        if (rIsConst) {
            ValueNode rNode = (ValueNode) optRight;
            double valR = rNode.getAsDouble();
            if (valR == 0.0) {
                String expression = name + "(" + optLeft.toInfixString() + " , " + valR + ")";
                throw new ArithmeticException("Division by zero detected for function"
                        + "at position " + pos + ": " + expression);
            }

            if (isDiv && valR == 1.0) {
                logs.add("Optimization: div(x, 1) => x at position " + pos);
                return optLeft;
            }
        }

        if (AstNode.isIdentical(optLeft, optRight)) {
            double res = isDiv ? 1.0 : 0.0;
            logs.add(String.format("Optimization: %s(x, x) => %.1f at position %d",
                    name, res, pos));
            return new ValueNode(Double.toString(res), pos, true);
        }

        if (lIsConst) {
            ValueNode lNode = (ValueNode) optLeft;
            if (lNode.getAsDouble() == 0.0) {
                logs.add("Optimization: " + name + "(0, x) => 0.0 at position " + pos);
                return new ValueNode("0.0", pos, true);
            }
        }

        if (lIsConst && rIsConst) {
            ValueNode l = (ValueNode) optLeft;
            ValueNode r = (ValueNode) optRight;
            double valL = l.getAsDouble();
            double valR = r.getAsDouble();

            double res = switch (name) {
                case "div" -> (double) (long) (valL / valR);
                case "mod" -> valL % valR;
                default -> throw new IllegalStateException("Unexpected function: " + name);
            };

            logs.add(String.format("Function calculation: %s(%.2f, %.2f) => %.2f at position %d",
                    name, valL, valR, res, pos));
            return new ValueNode(Double.toString(res), pos, true);
        }

        return (optLeft == left && optRight == right) ? this
                : new FuncNode(funcName, pos, optLeft, optRight);
    }
}
