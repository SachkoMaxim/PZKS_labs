package com.sachkomaxim.pzks.TreeConstructor.Parallel;

public class TreeNode {
    public String id;
    public TreeNode left;
    public TreeNode right;
    public boolean isOp;

    public TreeNode(String id, TreeNode left, TreeNode right, boolean isOp) {
        this.id = id;
        this.left = left;
        this.right = right;
        this.isOp = isOp;
    }
}
