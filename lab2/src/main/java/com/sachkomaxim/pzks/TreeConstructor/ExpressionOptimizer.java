package com.sachkomaxim.pzks.TreeConstructor;

import com.sachkomaxim.pzks.ExpressionAnalyzer.Token;
import com.sachkomaxim.pzks.ExpressionAnalyzer.TokenType;

import java.util.ArrayList;
import java.util.List;

public class ExpressionOptimizer {
    private final List<Token> tokens;
    private final List<String> optimizations = new ArrayList<>();

    public ExpressionOptimizer(List<Token> tokens) {
        this.tokens = tokens;
    }

    public void analyze() {
        if (tokens.isEmpty()) {
            return;
        }
        checkTokens();
    }

    private void checkTokens() {
        boolean changed;
        do {
            changed = false;

            validateDivisionByZero();

            if (optimizeZeros()) {
                changed = true;
                continue;
            }

            if (applyArithmeticRule()) {
                changed = true;
            }
        } while (changed);
    }

    private boolean optimizeZeros() {
        int i = 0;
        while (i < tokens.size() - 2) {
            Token t1 = tokens.get(i);
            Token t2 = tokens.get(i + 1);
            Token t3 = tokens.get(i + 2);

            if (isOperand(t1)
                    && t2.type == TokenType.A_OP && "*".equals(t2.val)
                    && t3.type == TokenType.CONST && "0".equals(t3.val)) {
                tokens.set(i, new Token(TokenType.CONST, t3.pos, "0", true));
                tokens.remove(i + 2);
                tokens.remove(i + 1);
                return true;
            }

            if (t1.type == TokenType.CONST && "0".equals(t1.val)
                    && t2.type == TokenType.A_OP && ("*".equals(t2.val)
                    || "/".equals(t2.val))
                    && isOperand(t3)) {
                tokens.remove(i + 2);
                tokens.remove(i + 1);
                return true;
            }

            i++;
        }
        return false;
    }

    private boolean applyArithmeticRule() {
        int i = 0;
        while (i < tokens.size() - 2) {
            Token t1 = tokens.get(i);
            Token t2 = tokens.get(i + 1);
            Token t3 = tokens.get(i + 2);

            if (t2.type == TokenType.A_OP) {
                String op = t2.val;

                if (isOperand(t1) && t3.type == TokenType.CONST
                        && (("0".equals(t3.val) && ("+".equals(op) || "-".equals(op)))
                        || ("1".equals(t3.val) && ("*".equals(op) || "/".equals(op)))))
                {
                    tokens.remove(i + 2);
                    tokens.remove(i + 1);
                    return true;
                }

                if (t1.type == TokenType.CONST && isOperand(t3)
                        && (("0".equals(t1.val) && "+".equals(op))
                        || ("1".equals(t1.val) && "*".equals(op))))
                {
                    tokens.remove(i + 1);
                    tokens.remove(i);
                    return true;
                }
            }

            i++;
        }
        return false;
    }

    private void validateDivisionByZero() {
        for (int i = 0; i < tokens.size() - 1; i++) {
            Token current = tokens.get(i);
            Token next = tokens.get(i + 1);

            if (current.type == TokenType.A_OP && current.val.equals("/") &&
                    next.type == TokenType.CONST && next.val.equals("0")) {
                throw new ArithmeticException("Error: Division by zero on position " + next.pos);
            }
        }
    }

    private boolean isOperand(Token t) {
        return t.type == TokenType.CONST || t.type == TokenType.VAR;
    }
}
