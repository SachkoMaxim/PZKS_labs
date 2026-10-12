package com.sachkomaxim.pzks.TreeConstructor.Node;

import com.sachkomaxim.pzks.ExpressionAnalyzer.Token;
import com.sachkomaxim.pzks.ExpressionAnalyzer.TokenType;

import java.util.List;

public record OpNode(String op, int pos, AstNode left, AstNode right) implements AstNode {

    @Override
    public int getPriority() {
        return switch (op) {
            case "u-", "u+", "!" -> 4;
            case "^" -> 3;
            case "*", "/", "div", "mod" -> 2;
            case "+", "-", "&", "|" -> 1;
            default -> 0;
        };
    }

    @Override
    public String toInfixString() {
        String leftStr = (left != null) ? left.toInfixString() : "";
        if (left != null && left.getPriority() < this.getPriority()) {
            leftStr = "(" + leftStr + ")";
        }
        String rightStr = right.toInfixString();
        if (right.getPriority() < this.getPriority()
                || (right.getPriority() == this.getPriority()
                && (op.equals("-") || op.equals("/")))) {
            rightStr = "(" + rightStr + ")";
        }
        return (left == null) ? isUnaryOp(op) + rightStr
                : leftStr + " " + op + " " + rightStr;
    }

    private String isUnaryOp(String op) {
        return op.equals("u-") ? "-" : (op.equals("u+") ? "+" : op);
    }

    @Override
    public AstNode toBinaryForm(List<String> logs) {
        AstNode binLeft = (left != null) ? left.toBinaryForm(logs) : null;
        AstNode binRight = right.toBinaryForm(logs);

        // Final removal of unary operations outside the main optimization loop
        // Converting unary minus to binary form 0 - x FOR LINEARIZATION
        if (binLeft == null && "u-".equals(op)) {
            logs.add("Optimization: Converting unary minus to binary subtraction (0.0 - value) at position " + pos);
            return new OpNode("-", pos, new ValueNode("0.0", pos, true), binRight);
        }
        if (binLeft == null && "u+".equals(op)) {
            logs.add("Optimization: Removing the unary plus (+a => a) at position " + pos);
            return binRight;
        }

        return new OpNode(op, pos, binLeft, binRight);
    }

    @Override
    public void toTokens(List<Token> tokenList) {
        // If this is a binary operation, enclose its subexpression
        // in brackets to force brackets
        boolean useBrackets = (left != null);

        if (useBrackets) {
            tokenList.add(new Token(TokenType.L_BRACK, pos, "(", false));
        }

        if (left != null) {
            left.toTokens(tokenList);
            // Add the operator itself between the left and right operands
            tokenList.add(new Token(TokenType.A_OP, pos, op, false));
        } else {
            // Unary operator (e.g., !, u-, u+)
            tokenList.add(new Token(TokenType.A_OP, pos, op, false));
        }

        right.toTokens(tokenList);

        if (useBrackets) {
            tokenList.add(new Token(TokenType.R_BRACK, pos, ")", false));
        }
    }

    @Override
    public AstNode optimize(List<String> logs) {
        // Optimize children from bottom to top
        AstNode optLeft = (left != null) ? left.optimize(logs) : null;
        AstNode optRight = right.optimize(logs);

        // --- 1. Processing unary operations ---
        if (left == null) {
            if ("!".equals(op)) {
                if (optRight instanceof ValueNode vn && vn.isConst()) {
                    double val = vn.getAsDouble();
                    double res = (val == 0.0) ? 1.0 : 0.0;
                    logs.add(String.format("Optimization: Computing unary negation !%.1f => %.1f at position %d",
                            val, res, pos));
                    return new ValueNode(Double.toString(res), pos, true);
                }
                if (optRight instanceof OpNode on && "!".equals(on.op())) {
                    logs.add("Optimization: Removing double negation (!!a => a) at position " + pos);
                    return on.right();
                }
            }
            if ("u-".equals(op)) {
                if (optRight instanceof ValueNode vn && vn.isConst()) {
                    double val = vn.getAsDouble();
                    logs.add(String.format("Optimization: Collapsing Unary minus for -%.2f at position %d",
                            val, pos));
                    return new ValueNode(Double.toString(-val), pos, true);
                }
                if (optRight instanceof OpNode on && "u-".equals(on.op())) {
                    logs.add("Optimization: Simplification of double unary minus (--a => a) at position " + pos);
                    return on.right();
                }
            }
            return (optRight == right) ? this : new OpNode(op, pos, null, optRight);
        }

        // --- 2. Check for division by zero ---
        if (("/".equals(op) || "div".equals(op) || "mod".equals(op)) && isConstZero(optRight)) {
            String expression = optLeft.toInfixString() + " " + op + " " + optRight.toInfixString();
            throw new ArithmeticException("Division by zero detected at position "
                    + pos + ": " + expression);
        }


        // --- 3. Dividing and subtracting identical subtrees ---
        if (AstNode.isIdentical(optLeft, optRight)) {
            if ("-".equals(op)) {
                logs.add("Optimization: Subtracting identical values (x - x => 0.0) at position "
                        + pos);
                return new ValueNode("0.0", pos, true);
            }
            if ("/".equals(op)) {
                logs.add("Optimization: Dividing identical values (x / x => 1.0) at position "
                        + pos);
                return new ValueNode("1.0", pos, true);
            }
        }

        // --- 4. Constant Folding for double ---
        if (optLeft instanceof ValueNode l && optRight instanceof ValueNode r
                && l.isConst() && r.isConst()) {
            double vL = l.getAsDouble();
            double vR = r.getAsDouble();
            double res = switch (op) {
                case "+" -> vL + vR;
                case "-" -> vL - vR;
                case "*" -> vL * vR;
                case "/" -> vL / vR;
                case "^" -> Math.pow(vL, vR);
                case "&" -> (long) vL & (long) vR;
                case "|" -> (long) vL | (long) vR;
                default -> Double.NaN;
            };
            if (!Double.isNaN(res)) {
                logs.add(String.format("Constants collapse: %.2f %s %.2f => %.2f",
                        vL, op, vR, res));
                return new ValueNode(Double.toString(res), pos, true);
            }
        }

        // --- 5. Associative join and rotation ---
        // Constants through addition/subtraction: (x + 3) - 5 => x - 2
        if (optRight instanceof ValueNode r && r.isConst()
                && optLeft instanceof OpNode lOp) {
            if (lOp.right() instanceof ValueNode lr && lr.isConst()) {
                if (("+".equals(op) || "-".equals(op))
                        && ("+".equals(lOp.op()) || "-".equals(lOp.op()))) {
                    double vLConst = lr.getAsDouble();
                    double vRConst = r.getAsDouble();
                    double combined = lOp.op().equals("-") ? -vLConst : vLConst;
                    combined = op.equals("-") ? combined - vRConst : combined + vRConst;

                    logs.add(String.format("Optimization: Associative joining by adding %.2f %s %.2f at position %d",
                            vLConst, op, vRConst, pos));
                    String newOp = combined >= 0 ? "+" : "-";
                    return new OpNode(newOp, pos, lOp.left(),
                            new ValueNode(Double.toString(Math.abs(combined)), pos, true));
                }
            }
        }

        // Associative join via multiplication: (c * 2) * 3 => c * 6
        if ("*".equals(op) && optRight instanceof ValueNode r && r.isConst()
                && optLeft instanceof OpNode lOp && "*".equals(lOp.op())) {
            if (lOp.right() instanceof ValueNode lr && lr.isConst()) {
                double vLConst = lr.getAsDouble();
                double vRConst = r.getAsDouble();
                double combined = vLConst * vRConst;

                logs.add(String.format("Optimization: Associative joining by multiplying %.2f * %.2f at position %d",
                        vLConst, vRConst, pos));
                return new OpNode("*", pos, lOp.left(),
                        new ValueNode(Double.toString(combined), pos, true));
            }
        }

        // Rotation and reduction of identical variables in chains: (a + a) - a => a
        if ("-".equals(op) && optLeft instanceof OpNode lOp && "+".equals(lOp.op())) {
            if (AstNode.isIdentical(lOp.right(), optRight)) {
                logs.add("Optimization: Reducing mutually canceling terms (a + b) - b => a at position "
                        + pos);
                return lOp.left();
            }
            if (AstNode.isIdentical(lOp.left(), optRight)) {
                logs.add("Optimization: Reducing mutually canceling terms (a + b) - a => b at position "
                        + pos);
                return lOp.right();
            }
        }

        // --- 6. Arithmetic laws for 0.0 and 1.0 ---
        if (isConstZero(optLeft)) {
            if ("+".equals(op) || "|".equals(op)) {
                logs.add("Optimization: Neutral 0 on the left for '" + op + "' at position " + pos);
                return optRight;
            }
            if ("*".equals(op) || "&".equals(op)) {
                logs.add("Optimization: Left zero absorption for '" + op
                        + "' (res. 0.0) at position " + pos);
                return optLeft;
            }
            if ("/".equals(op)) {
                logs.add("Optimization: Dividing zero by the value (0 / x => 0.0) at position " + pos);
                return optLeft;
            }
            if ("^".equals(op)) {
                logs.add("Optimization: 0 to the power of x (res. 0) at position " + pos);
                return optLeft;
            }
        }
        if (isConstZero(optRight)) {
            if ("+".equals(op) || "-".equals(op) || "|".equals(op)) {
                logs.add("Optimization: Neutral 0 on the right for '" + op + "' at position " + pos);
                return optLeft;
            }
            if ("*".equals(op) || "&".equals(op)) {
                logs.add("Optimization: Right zero absorption for '" + op
                        + "' (res. 0.0) at position " + pos);
                return optRight;
            }
            if ("^".equals(op)) {
                logs.add("Optimization: Raising to the power of 0 (x^0 => 1.0) at position " + pos);
                return new ValueNode("1.0", pos, true);
            }
        }
        if (isConstOne(optLeft)) {
            if ("*".equals(op)) {
                logs.add("Optimization: Neutral 1 on the left for '*' at position " + pos);
                return optRight;
            }
            if ("^".equals(op)) {
                logs.add("Optimization: 1 to any power (1^x => 1.0) at position " + pos);
                return optLeft;
            }
        }
        if (isConstOne(optRight)) {
            if ("*".equals(op) || "/".equals(op) || "^".equals(op)) {
                logs.add("Optimization: Neutral 1 on the right for '" + op
                        + "' at position " + pos);
                return optLeft;
            }
        }

        // --- 7. Strategic brackets expansion (Linearization for tree width) ---
        // a - (b - c) => (a - b) + c, and also a - (b + c) => (a - b) - c
        if ("-".equals(op) && optRight instanceof OpNode rOp) {
            if ("+".equals(rOp.op()) || "-".equals(rOp.op())) {
                logs.add("Optimization: Opening brackets after a unary/binary minus before '" +
                        rOp.toInfixString() + "' at position " + pos);
                OpNode newLeft = new OpNode("-", pos, optLeft, rOp.left());
                String nextOp = "+".equals(rOp.op()) ? "-" : "+";
                return new OpNode(nextOp, pos, newLeft, rOp.right());
            }
        }
        // a + (b - c) => (a + b) - c, and also a + (b + c) => (a + b) + c
        if ("+".equals(op) && optRight instanceof OpNode rOp) {
            if ("+".equals(rOp.op()) || "-".equals(rOp.op())) {
                logs.add("Optimization: Opening brackets after a plus sign before '" +
                        rOp.toInfixString() + "' at position " + pos);
                OpNode newLeft = new OpNode("+", pos, optLeft, rOp.left());
                return new OpNode(rOp.op(), pos, newLeft, rOp.right());
            }
        }
        // a / (b / c) => (a / b) * c, and also  a / (b * c) => (a / b) / c
        if ("/".equals(op) && optRight instanceof OpNode rOp) {
            if ("*".equals(rOp.op()) || "/".equals(rOp.op())) {
                logs.add("Optimization: Opening brackets in the denominator at position "
                        + pos);
                OpNode newLeft = new OpNode("/", pos, optLeft, rOp.left());
                String nextOp = "*".equals(rOp.op()) ? "/" : "*";
                return new OpNode(nextOp, pos, newLeft, rOp.right());
            }
        }

        return (optLeft == left && optRight == right) ? this : new OpNode(op, pos, optLeft, optRight);
    }

    private boolean isConstZero(AstNode n) {
        return n instanceof ValueNode vn && vn.isConst() && vn.getAsDouble() == 0.0;
    }

    private boolean isConstOne(AstNode n) {
        return n instanceof ValueNode vn && vn.isConst() && vn.getAsDouble() == 1.0;
    }
}
