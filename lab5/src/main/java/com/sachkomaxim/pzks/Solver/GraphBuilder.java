package com.sachkomaxim.pzks.Solver;

import com.sachkomaxim.pzks.Solver.SnapshotState.TaskNode;
import com.sachkomaxim.pzks.TreeConstructor.Parallel.TreeNode;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class GraphBuilder {
    private int taskCounter = 1;
    private final List<TaskNode> allTasks = new ArrayList<>();

    public List<TaskNode> buildGraph(TreeNode root) {
        allTasks.clear();
        taskCounter = 1;

        // Recursive tree traversal
        traverse(root);

        // Sort tasks by level
        allTasks.sort(Comparator.comparingInt((TaskNode t) -> t.level));

        return allTasks;
    }

    private TaskNode traverse(TreeNode node) {
        if (node == null) return null;

        // If it is just a variable or constant (a leaf of a tree) it is level 0
        if (!node.isOp) {
            TaskNode leaf = new TaskNode(node.id, "VAL");
            leaf.level = 0;
            return leaf;
        }

        // Traversal of branches
        TaskNode leftTask = traverse(node.left);
        TaskNode rightTask = traverse(node.right);

        String taskId = "T" + taskCounter++;
        TaskNode currentTask = new TaskNode(taskId, node.id);

        // Add dependencies if the arguments are themselves operations (level > 0)
        int leftLevel = 0;
        int rightLevel = 0;

        if (leftTask != null) {
            leftLevel = leftTask.level;
            if (!leftTask.op.equals("VAL")) currentTask.dependencies.add(leftTask);
        }
        if (rightTask != null) {
            rightLevel = rightTask.level;
            if (!rightTask.op.equals("VAL")) currentTask.dependencies.add(rightTask);
        }

        currentTask.level = Math.max(leftLevel, rightLevel) + 1;

        String leftStr = leftTask != null ? leftTask.id : "";
        String rightStr = rightTask != null ? rightTask.id : "";
        currentTask.expressionText = leftStr + " " + currentTask.op + " " + rightStr;

        allTasks.add(currentTask);
        return currentTask;
    }

    public void printGraphInfo(List<TaskNode> tasks) {
        if (tasks == null || tasks.isEmpty()) return;
        System.out.println("\n" + "-".repeat(10) + " Task Graph " + "-".repeat(10));
        for (TaskNode task : tasks) {
            System.out.printf("Level %d | Operation %s | Task %s: %s\n",
                    task.level, task.op, task.id, task.expressionText);
        }
        System.out.println("-".repeat(50) + "\n");
    }
}
