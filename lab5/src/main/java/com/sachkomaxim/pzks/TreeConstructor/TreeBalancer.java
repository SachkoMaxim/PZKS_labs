package com.sachkomaxim.pzks.TreeConstructor;

import com.sachkomaxim.pzks.TreeConstructor.Node.*;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

public class TreeBalancer {

    private static record SignNode(boolean isPositive, AstNode node) {}

    public static AstNode balance(AstNode root) {
        if (root == null) return null;

        // Processing plus/minus chains (+, -)
        if (root instanceof OpNode opNode
                && ("+".equals(opNode.op()) || "-".equals(opNode.op()))) {
            List<SignNode> terms = new ArrayList<>();

            // Collect absolutely all terms, taking into account signs and ignoring phantom zeros
            collectPolyTerms(root, true, terms);

            // Recursively balance the internal structure of each individual term
            for (int i = 0; i < terms.size(); i++) {
                AstNode balancedChild = balance(terms.get(i).node());
                terms.set(i, new SignNode(terms.get(i).isPositive(), balancedChild));
            }

            // Building a broad balanced tree using the bisection method
            return buildBalancedPoly(terms, 0, terms.size() - 1, opNode.pos());
        }

        // Processing division chains (/)
        if (root instanceof OpNode opNode && "/".equals(opNode.op())) {
            List<AstNode> denominatorLeaves = new ArrayList<>();
            AstNode numerator = collectDivLeaves(root, denominatorLeaves);
            AstNode balancedNumerator = balance(numerator);

            for (int i = 0; i < denominatorLeaves.size(); i++) {
                denominatorLeaves.set(i, balance(denominatorLeaves.get(i)));
            }

            // Grouping: move constants one way, variables the other
            denominatorLeaves.sort((node1, node2) -> {
                boolean isConst1 = node1 instanceof ValueNode vn && vn.isConst();
                boolean isConst2 = node2 instanceof ValueNode vn && vn.isConst();
                return Boolean.compare(isConst1, isConst2);  // Constants will be next to each other
            });

            AstNode balancedDenominator = buildBalancedTree(denominatorLeaves, 0,
                    denominatorLeaves.size() - 1, "*", opNode.pos());
            return new OpNode("/", opNode.pos(), balancedNumerator, balancedDenominator);
        }

        // Processing multiplication chains (*)
        if (root instanceof OpNode opNode && "*".equals(opNode.op())) {
            List<AstNode> leaves = new ArrayList<>();
            collectLeaves(root, "*", leaves);
            // Recursively balance each individual leaf (if there are other subtrees inside)
            for (int i = 0; i < leaves.size(); i++) {
                leaves.set(i, balance(leaves.get(i)));
            }

            leaves.sort((node1, node2) -> {
                boolean isConst1 = node1 instanceof ValueNode vn && vn.isConst();
                boolean isConst2 = node2 instanceof ValueNode vn && vn.isConst();
                return Boolean.compare(isConst1, isConst2);
            });
            return buildBalancedTree(leaves, 0, leaves.size() - 1, "*", opNode.pos());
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

    private static void collectPolyTerms(AstNode node, boolean currentSign, List<SignNode> terms) {
        if (node instanceof OpNode opNode && ("+".equals(opNode.op()) || "-".equals(opNode.op()))) {
            // Check for a unary minus in the form "0.0 - x"
            if ("-".equals(opNode.op()) && opNode.left() instanceof ValueNode vn && vn.isConst() && vn.getAsDouble() == 0.0) {
                // Ignore the left zero, and take the right term with the sign inverted.
                collectPolyTerms(opNode.right(), !currentSign, terms);
                return;
            }

            if (opNode.left() != null) {
                collectPolyTerms(opNode.left(), currentSign, terms);
                boolean rightSign = "-".equals(opNode.op()) ? !currentSign : currentSign;
                collectPolyTerms(opNode.right(), rightSign, terms);
            } else {
                terms.add(new SignNode(currentSign, node));
            }
        } else {
            terms.add(new SignNode(currentSign, node));
        }
    }

    private static AstNode buildBalancedPoly(List<SignNode> terms, int start, int end, int pos) {
        // Only one element
        if (start == end) {
            SignNode term = terms.get(start);
            if (!term.isPositive()) {
                return new OpNode("-", pos, new ValueNode("0.0", pos, true), term.node());
            }
            return term.node();
        }

        // Handle the base case for two elements to avoid phantom zeros and brackets
        if (end - start == 1) {
            SignNode leftTerm = terms.get(start);
            SignNode rightTerm = terms.get(end);

            if (leftTerm.isPositive() && rightTerm.isPositive()) {
                return new OpNode("+", pos, leftTerm.node(), rightTerm.node());
            } else if (leftTerm.isPositive() && !rightTerm.isPositive()) {
                return new OpNode("-", pos, leftTerm.node(), rightTerm.node());
            } else if (!leftTerm.isPositive() && rightTerm.isPositive()) {
                return new OpNode("-", pos, rightTerm.node(), leftTerm.node()); // -a + b => b - a
            } else {
                // -a - b => (0.0 - a) - b
                AstNode leftUn = new OpNode("-", pos, new ValueNode("0.0", pos, true),
                        leftTerm.node());
                return new OpNode("-", pos, leftUn, rightTerm.node());
            }
        }

        int mid = findBalancedMid(start, end, i -> getTreeWeight(terms.get(i).node()));

        AstNode leftChild = buildBalancedPoly(terms, start, mid, pos);

        // Look at the sign of the first element in the right part of the subtree
        SignNode firstRightTerm = terms.get(mid + 1);

        if (!firstRightTerm.isPositive()) {
            // If the next part starts with a minus, invert all its signs and place a MINUS between the trees
            List<SignNode> invertedRight = new ArrayList<>();
            for (int i = mid + 1; i <= end; i++) {
                SignNode t = terms.get(i);
                invertedRight.add(new SignNode(!t.isPositive(), t.node()));
            }
            AstNode rightChild = buildBalancedPoly(invertedRight, 0, invertedRight.size() - 1, pos);
            return new OpNode("-", pos, leftChild, rightChild);
        } else {
            // If the right-hand side is positive, join with a plus sign.
            AstNode rightChild = buildBalancedPoly(terms, mid + 1, end, pos);
            return new OpNode("+", pos, leftChild, rightChild);
        }
    }

    private static AstNode collectDivLeaves(AstNode node, List<AstNode> denominatorLeaves) {
        if (node instanceof OpNode opNode && "/".equals(opNode.op()) && opNode.left() != null) {
            AstNode deepNumerator = collectDivLeaves(opNode.left(), denominatorLeaves);
            denominatorLeaves.add(opNode.right());
            return deepNumerator;
        }
        return node;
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

        int mid = findBalancedMid(start, end, i -> getTreeWeight(leaves.get(i)));

        AstNode leftChild = buildBalancedTree(leaves, start, mid, op, pos);
        AstNode rightChild = buildBalancedTree(leaves, mid + 1, end, op, pos);
        return new OpNode(op, pos, leftChild, rightChild);
    }

    private static int findBalancedMid(int start, int end, IntUnaryOperator weightProvider) {
        // Calculation of the total weight of the entire current section
        int totalWeight = 0;
        for (int i = start; i <= end; i++) {
            totalWeight += weightProvider.applyAsInt(i);
        }

        int mid = start;
        int currentLeftWeight = 0;
        int bestDifference = Integer.MAX_VALUE;

        // Finding the index 'mid' that divides the weight as evenly as possible
        for (int i = start; i < end; i++) {
            currentLeftWeight += weightProvider.applyAsInt(i);
            int currentRightWeight = totalWeight - currentLeftWeight;
            int difference = Math.abs(currentLeftWeight - currentRightWeight);

            if (difference < bestDifference) {
                bestDifference = difference;
                mid = i;
            }
        }
        return mid;
    }

    private static int getTreeWeight(AstNode node) {
        if (node == null) return 0;
        if (node instanceof ValueNode) return 1;
        if (node instanceof OpNode op) {
            return 1 + getTreeWeight(op.left()) + getTreeWeight(op.right());
        }
        if (node instanceof FuncNode func) {
            return 1 + getTreeWeight(func.left()) + getTreeWeight(func.right());
        }
        return 1;
    }
}
