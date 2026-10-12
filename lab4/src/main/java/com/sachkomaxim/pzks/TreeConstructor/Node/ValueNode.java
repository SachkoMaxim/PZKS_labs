package com.sachkomaxim.pzks.TreeConstructor.Node;

import com.sachkomaxim.pzks.ExpressionAnalyzer.Token;
import com.sachkomaxim.pzks.ExpressionAnalyzer.TokenType;

import java.util.List;
import java.util.Locale;

public record ValueNode(String val, int pos, boolean isConst) implements AstNode {

    @Override
    public int getPriority() {
        return 10;
    }

    @Override
    public String toInfixString() {
        if (isConst) {
            try {
                double d = getAsDouble();
                if (d == (long) d) return Long.toString((long) d);
                return String.format(Locale.US, "%.10g", d).replaceAll("\\.?0+$", "");
            } catch (Exception e) {
                return val;
            }
        }
        return val;
    }

    @Override
    public AstNode optimize(List<String> logs) {
        return this;
    }

    @Override
    public AstNode toBinaryForm(List<String> logs) {
        return this;
    }

    @Override
    public void toTokens(List<Token> tokenList) {
        // Determine the token type (const or var)
        TokenType type = this.isConst ? TokenType.CONST : TokenType.VAR;
        tokenList.add(new Token(type, pos, val, isConst));
    }

    public double getAsDouble() {
        String clean = val.trim().toLowerCase();
        if (clean.startsWith("0x")) {
            if (!clean.contains("p")) clean += "p0";
            return Double.parseDouble(clean);
        }
        if (clean.startsWith("0b")) {
            clean = clean.substring(2);
            if (!clean.contains(".")) {
                return Long.parseLong(clean, 2);
            }
            String[] parts = clean.split("\\.");
            long intPart = parts[0].isEmpty() ? 0 : Long.parseLong(parts[0], 2);

            double fracPart = 0;
            if (parts.length > 1) {
                for (int i = 0; i < parts[1].length(); i++) {
                    if (parts[1].charAt(i) == '1') {
                        fracPart += 1.0 / Math.pow(2, i + 1);
                    }
                }
            }
            return intPart + fracPart;
        }
        return Double.parseDouble(clean);
    }
}
