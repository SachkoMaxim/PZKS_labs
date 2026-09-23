package com.sachkomaxim.pzks.ExpressionAnalyzer;

public class Token {
    public TokenType type;
    public int pos;
    public String val;
    boolean isVirtual;

    public Token(TokenType type, int pos, String val, boolean isVirtual) {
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
