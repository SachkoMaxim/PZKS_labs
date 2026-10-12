package com.sachkomaxim.pzks.TreeConstructor.Node;

import com.sachkomaxim.pzks.ExpressionAnalyzer.Token;

import java.util.List;

public sealed interface AstNode permits ValueNode, FuncNode, OpNode {
    int pos();
    int getPriority();
    String toInfixString();
    AstNode optimize(List<String> logs);
    AstNode toBinaryForm(List<String> logs);
    void toTokens(List<Token> tokenList);

    static boolean isIdentical(AstNode a, AstNode b) {
        if (a == null || b == null) return a == b;
        return switch (a) {
            case ValueNode va when b instanceof ValueNode vb ->
                    va.isConst() && vb.isConst() ? va.getAsDouble() == vb.getAsDouble()
                            : va.val().equals(vb.val());
            case OpNode oa when b instanceof OpNode ob ->
                    oa.op().equals(ob.op()) && isIdentical(oa.left(), ob.left())
                            && isIdentical(oa.right(), ob.right());
            case FuncNode fa when b instanceof FuncNode fb ->
                    fa.funcName().equalsIgnoreCase(fb.funcName())
                            && isIdentical(fa.left(), fb.left())
                            && isIdentical(fa.right(), fb.right());
            default -> false;
        };
    }
}
