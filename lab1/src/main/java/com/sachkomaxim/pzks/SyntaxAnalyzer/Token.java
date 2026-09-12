package com.sachkomaxim.pzks.SyntaxAnalyzer;

public class Token {
    TokenType type;
    int pos;
    String val;

    Token(TokenType type, int pos, String val) {
        this.type = type;
        this.pos = pos;
        this.val = val;
    }

    @Override
    public String toString() {
        return type + "(" + val + ")[" + pos + "]";
    }
}
