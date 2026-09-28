package com.sachkomaxim.pzks.TreeConstructor;

import com.sachkomaxim.pzks.TreeConstructor.Node.*;

import java.util.ArrayList;
import java.util.List;

public class TreeBalancer {

    public static AstNode balance(AstNode root) {
        if (root == null) return null;

        // If this is an operation that can be balanced and grouped
        if (root instanceof OpNode opNode &&
                ("+".equals(opNode.op()) || "*".equals(opNode.op()))) {
            String targetOp = opNode.op();
            List<AstNode> leaves = new ArrayList<>();

            // 1. Collect all flat leaves from the chain of operations
            collectLeaves(root, targetOp, leaves);

            // 2. Recursively balance each individual leaf (if there are other subtrees inside)
            for (int i = 0; i < leaves.size(); i++) {
                leaves.set(i, balance(leaves.get(i)));
            }

            // 3. Grouping: move constants one way, variables the other
            leaves.sort((node1, node2) -> {
                boolean isConst1 = node1 instanceof ValueNode vn && vn.isConst();
                boolean isConst2 = node2 instanceof ValueNode vn && vn.isConst();
                return Boolean.compare(isConst1, isConst2); // Constants will be next to each other
            });

            // 4. Build a balanced tree from collected leaves
            return buildBalancedTree(leaves, 0, leaves.size() - 1, targetOp, opNode.pos());
        }

        // For functions and other operations - just balance their children
        if (root instanceof FuncNode func) {
            return new FuncNode(func.funcName(), func.pos(), balance(func.left()), balance(func.right()));
        }
        if (root instanceof OpNode op) {
            AstNode left = op.left() != null ? balance(op.left()) : null;
            return new OpNode(op.op(), op.pos(), left, balance(op.right()));
        }

        return root;
    }

    private static void collectLeaves(AstNode node, String op, List<AstNode> leaves) {
        if (node instanceof OpNode opNode && opNode.op().equals(op) && opNode.left() != null) {
            collectLeaves(opNode.left(), op, leaves);
            collectLeaves(opNode.right(), op, leaves);
        } else {
            leaves.add(node);
        }
    }

    private static AstNode buildBalancedTree(List<AstNode> leaves, int start, int end, String op, int pos) {
        if (start == end) return leaves.get(start);

        // Find the middle of the list for a perfect split in half
        int mid = start + (end - start) / 2;

        AstNode leftChild = buildBalancedTree(leaves, start, mid, op, pos);
        AstNode rightChild = buildBalancedTree(leaves, mid + 1, end, op, pos);

        return new OpNode(op, pos, leftChild, rightChild);
    }
}
