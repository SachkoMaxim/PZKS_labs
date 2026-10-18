package com.sachkomaxim.pzks.FormsGenerator;

import com.sachkomaxim.pzks.TreeConstructor.Node.AstNode;

/**
 * @param level Нове поле для збереження глибини кроку
 */
public record FormStep(AstNode tree, String label, int level) {
    public FormStep(AstNode tree, String label) {
        this(tree, label, 0);
    }
}
