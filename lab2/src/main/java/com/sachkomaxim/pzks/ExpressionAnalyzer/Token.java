package com.sachkomaxim.pzks.ExpressionAnalyzer;

public class Token {
    TokenType type;
    int pos;
    String val;
    boolean isVirtual;

    Token(TokenType type, int pos, String val, boolean isVirtual) {
        this.type = type;
        this.pos = pos;
        this.val = val;
        this.isVirtual = isVirtual;
    }

    @Override
    public String toString() {
        return isVirtual ? val : type + "(" + val + ")[" + pos + "]";
    }
}
