package com.sachkomaxim.pzks.FormsGenerator;

import com.sachkomaxim.pzks.TreeConstructor.Node.AstNode;

import java.util.ArrayList;
import java.util.List;

public class FlatTerm {
    public boolean isPositive;
    public List<AstNode> numerators = new ArrayList<>();
    public List<AstNode> denominators = new ArrayList<>();

    public FlatTerm(boolean isPositive) {
        this.isPositive = isPositive;
    }

    public FlatTerm cloneTerm() {
        FlatTerm copy = new FlatTerm(this.isPositive);
        copy.numerators.addAll(this.numerators);
        copy.denominators.addAll(this.denominators);
        return copy;
    }
}
