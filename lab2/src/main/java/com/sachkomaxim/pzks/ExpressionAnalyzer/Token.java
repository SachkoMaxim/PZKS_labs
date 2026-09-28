package com.sachkomaxim.pzks.ExpressionAnalyzer;

import java.util.Locale;

public class Token {
    public TokenType type;
    public int pos;
    public String val;
    boolean isVirtual;

    public Token(TokenType type, int pos, String val, boolean isVirtual) {
        this.type = type;
        this.pos = pos;
        this.isVirtual = isVirtual;

        if (type == TokenType.CONST && val != null) {
            try {
                double d = parseAnyDouble(val);

                if (d == (long) d) {
                    this.val = Long.toString((long) d); // 39.0 -> 39
                } else {
                    // 0.39999999999 -> 0.4
                    this.val = String.format(Locale.US, "%.10g", d).replaceAll("\\.?0+$", "");
                }
            } catch (Exception e) {
                // If the format is not recognized (or it is an error text), leave the original
                this.val = val;
            }
        } else {
            this.val = val;
        }
    }

    private double parseAnyDouble(String text) {
        String clean = text.trim().toLowerCase();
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

    @Override
    public String toString() {
        return isVirtual ? val : type + "(" + val + ")[" + pos + "]";
    }

    public String toTreeString() {
        return val;
    }
}
