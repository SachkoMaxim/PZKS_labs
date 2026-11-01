package com.sachkomaxim.pzks.Solver.SnapshotState;

import java.util.ArrayList;
import java.util.List;

public class TaskNode {
    public String id;           // T1, T2, ...
    public String op;           // +, -, *, /
    public int executionTime;   // 1, 2, 3, ...

    public List<TaskNode> dependencies = new ArrayList<>();
    public int level = 0;

    public int readStart = -1;    // reading start time
    public int writeEnd = -1;     // physical memory write time

    public String expressionText;

    public OpState state = OpState.PENDING;
    // How many more ticks should "linger" at the current stage
    public int remainingTicks = 0;

    public TaskNode(String id, String op) {
        this.id = id;
        this.op = op;
        this.executionTime = switch (op) {
            case "+", "-" -> 1;
            case "*" -> 2;
            case "/" -> 4;
            default -> 1;
        };
    }

    public void initTicksForStage() {
        this.remainingTicks = this.executionTime;
    }

    // Look-ahead check: will complete itself EXACTLY on the current tick?
    public boolean willFinishRightNow() {
        return this.remainingTicks == 1;
    }
}
