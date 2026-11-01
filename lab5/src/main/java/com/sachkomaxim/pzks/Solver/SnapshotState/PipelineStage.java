package com.sachkomaxim.pzks.Solver.SnapshotState;

public class PipelineStage {
    private final int stageNumber;
    private TaskNode currentInstruction;

    public PipelineStage(int stageNumber) {
        this.stageNumber = stageNumber;
        this.currentInstruction = null;
    }

    public boolean isEmpty() {
        return currentInstruction == null;
    }

    public TaskNode getCurrentInstruction() {
        return currentInstruction;
    }

    // Places an instruction onto the stage & initializes its internal timer
    public void setInstruction(TaskNode instruction) {
        this.currentInstruction = instruction;
        if (instruction != null) {
            instruction.initTicksForStage();
        }
    }

    // Clears the stage
    public void clear() {
        this.currentInstruction = null;
    }

    // Performs work during the current tick
    public void processTick() {
        if (currentInstruction != null && currentInstruction.remainingTicks > 0) {
            currentInstruction.remainingTicks--;
        }
    }

    public int getStageNumber() {
        return stageNumber;
    }
}
