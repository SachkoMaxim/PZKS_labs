package com.sachkomaxim.pzks.TreeConstructor;

import com.sachkomaxim.pzks.ExpressionAnalyzer.Token;
import com.sachkomaxim.pzks.ExpressionAnalyzer.TokenType;
import com.sachkomaxim.pzks.TreeConstructor.Parallel.TreeNode;

import java.util.*;

public class ParallelGraphTree {

    public static TreeNode buildTree(List<Token> postfixTokens) {
        if (postfixTokens == null || postfixTokens.isEmpty()) return null;

        Deque<TreeNode> stack = new ArrayDeque<>();

        for (Token token : postfixTokens) {
            if (token.type == TokenType.CONST || token.type == TokenType.VAR) {
                stack.push(new TreeNode(token.val, null, null, false));
            } else if (token.type == TokenType.A_OP || token.type == TokenType.FUNC) {
                if (stack.isEmpty()) continue; // protection against incorrect expression
                TreeNode right = stack.pop();

                // Check for unary operation
                if (stack.isEmpty() && ("u-".equals(token.val)
                        || "u+".equals(token.val) || "!".equals(token.val))) {
                    String opSymbol = token.val.startsWith("u") ? token.val.substring(1) : token.val;
                    TreeNode opNode = new TreeNode(opSymbol, null, right, true);
                    stack.push(opNode);
                } else if (!stack.isEmpty()) {
                    TreeNode left = stack.pop();
                    // Create a binary operation node
                    TreeNode opNode = new TreeNode(token.val, left, right, true);
                    stack.push(opNode);
                }
            }
        }
        // Return the final root node left on the stack
        return stack.isEmpty() ? null : stack.pop();
    }

    public static void printTree(TreeNode root) {
        if (root == null) return;
        printTreeHelper(root, "", true);
    }

    public static void printTreeHelper(TreeNode node, String padding, boolean isLeft) {
        if (node == null) return;

        String nodeText = node.isOp ? node.id + " ┤" : node.id;

        int textLength = nodeText.length();
        if (node.isOp) {
            textLength -= 1;
        }

        int branchLength = textLength + 4;
        String spaces = " ".repeat(branchLength);
        String pipes  = "│" + " ".repeat(branchLength - 1);

        if (node.right != null) {
            printTreeHelper(node.right, padding + (isLeft ? pipes : spaces), false);
        }

        System.out.println(padding + (isLeft ? "└── " : "┌── ") + nodeText);

        if (node.left != null) {
            printTreeHelper(node.left, padding + (isLeft ? spaces : pipes), true);
        }
    }
}
