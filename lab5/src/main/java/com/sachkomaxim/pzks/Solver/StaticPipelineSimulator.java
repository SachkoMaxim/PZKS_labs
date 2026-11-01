package com.sachkomaxim.pzks.Solver;

import com.sachkomaxim.pzks.Solver.SnapshotState.*;

import java.util.*;

public class StaticPipelineSimulator {
    // Fixed pipeline depth
    private static final int NUM_STAGES = 3;

    public static void simulate(List<TaskNode> rawTasks) {
        if (rawTasks == null || rawTasks.isEmpty()) {
            System.out.println("The task list is empty. The expression is a value"
                    + "\nNo task can be performed.");
            return;
        }

        // Filter for real operations only (discard VAL)
        List<TaskNode> tasksToProcess = new ArrayList<>();
        Map<String, String> taskOp = new HashMap<>();
        for (TaskNode task : rawTasks) {
            if (!"VAL".equals(task.op)) {
                tasksToProcess.add(task);
                taskOp.put(task.id, task.op);
            }
        }

        List<TaskNode> remainingTasks = new ArrayList<>(tasksToProcess);
        Set<String> sharedMemory = new HashSet<>();

        // Initialization of pipeline stages
        PipelineStage[] stages = new PipelineStage[NUM_STAGES];
        for (int i = 0; i < NUM_STAGES; i++) {
            stages[i] = new PipelineStage(i + 1);
        }

        // Buffers
        TaskNode readBuffer = null;
        TaskNode writeBuffer = null;
        String currentPipelineOpType = null;

        // Metrics for final analysis
        int totalStalls = 0;
        int modeSwitchCount = 0;
        int totalStageUsage = 0;
        List<PipelineSnapshot> history = new ArrayList<>();
        int tick = 1;

        System.out.println("=== LAUNCHING THE STATIC PIPELINE WITH SHARED MEMORY ===");

        while (!remainingTasks.isEmpty() || readBuffer != null
                || writeBuffer != null || !isPipelineEmpty(stages)
        ) {

            boolean busUsedForWrite = false;
            boolean busUsedForRead = false;
            List<Integer> stalledStages = new ArrayList<>();
            String fetchStallReason = null;

            // A string for fixing instruction ID that is recorded at this tick
            String activeWriteTask = "";

            // PHASE 1: WRITE ARBITRATION & LOGGING
            if (writeBuffer != null) {
                writeBuffer.state = OpState.COMPLETED;
                writeBuffer.writeEnd = tick;
                sharedMemory.add(writeBuffer.id);

                // Record the instruction on the bus is WRITE
                activeWriteTask = "=>" + writeBuffer.id;
                busUsedForWrite = true;
            }

            // PHASE 2: HARDWARE RESET LOOK-AHEAD (Pipeline Flush Analysis)
            boolean previousStagesEmpty = true;
            for (int i = 0; i < NUM_STAGES - 1; i++) {
                if (!stages[i].isEmpty()) {
                    previousStagesEmpty = false;
                    break;
                }
            }

            PipelineStage lastStage = stages[NUM_STAGES - 1];
            boolean lastStageFinishingRightNow = !lastStage.isEmpty()
                    && lastStage.getCurrentInstruction().willFinishRightNow();

            boolean pipelineWillBeFreeNextTick = previousStagesEmpty && (lastStage.isEmpty()
                    || lastStageFinishingRightNow) && readBuffer == null && writeBuffer == null;

            // Current physical state (whether pipeline is empty right now at the beginning of a tick)
            boolean isCurrentlyEmpty = isPipelineEmpty(stages) && readBuffer == null
                    && writeBuffer == null;

            // PHASE 3: READ PHASE (Fetching a new instruction)
            boolean s1WillBeFreeNextTick = stages[0].isEmpty()
                    || stages[0].getCurrentInstruction().willFinishRightNow();

            boolean canRead = !busUsedForWrite && (readBuffer == null) && s1WillBeFreeNextTick;

            if (canRead) {
                String searchMode = (pipelineWillBeFreeNextTick || isCurrentlyEmpty)
                        ? null : currentPipelineOpType;

                TaskNode nextTask = findNextReadyTask(remainingTasks, sharedMemory, searchMode);

                if (nextTask != null) {
                    readBuffer = nextTask;
                    readBuffer.state = OpState.IN_PIPELINE;
                    readBuffer.readStart = tick;

                    busUsedForRead = true;

                    String targetMode = getBaseOpType(nextTask);
                    // Calculate the hardware flush if old mode exists and is changing
                    if (currentPipelineOpType != null && !currentPipelineOpType.equals(targetMode)) {
                        modeSwitchCount++;
                    }

                    currentPipelineOpType = targetMode;
                    remainingTasks.remove(nextTask);
                } else {
                    // Analysis of stall causes
                    TaskNode nextReadyCandidate = peekNextReadyTask(remainingTasks, sharedMemory);
                    if (nextReadyCandidate != null && currentPipelineOpType != null
                            && !getBaseOpType(nextReadyCandidate).equals(currentPipelineOpType)
                    ) {
                        fetchStallReason = "Mode conflict: waiting for pipeline drain";
                        totalStalls++;
                    }
                }
            } else {
                // Analysis of stall causes
                TaskNode nextReadyCandidate = peekNextReadyTask(remainingTasks, sharedMemory);
                if (nextReadyCandidate != null) {
                    if (busUsedForWrite) {
                        fetchStallReason = "Bus conflict: WRITE in progress, READ delayed";
                        totalStalls++;
                    } else if (!s1WillBeFreeNextTick && readBuffer == null) {
                        fetchStallReason = "S1 busy: waiting for S1 to finish";
                        totalStalls++;
                    }
                }
            }

            // PHASE 4: PROCESS (Reducing execution ticks at the stages)
            for (int i = 0; i < NUM_STAGES; i++) {
                if (!stages[i].isEmpty()) {
                    stages[i].processTick();
                    totalStageUsage++;
                }
            }

            // Snapshot collection for logs
            List<String> stageTasks = new ArrayList<>();
            for (int i = 0; i < NUM_STAGES; i++) {
                stageTasks.add(stages[i].isEmpty()
                        ? "--" : stages[i].getCurrentInstruction().id);
            }

            history.add(new PipelineSnapshot(
                    tick,
                    readBuffer != null ? (readBuffer.id + "=>") : "",
                    stageTasks,
                    activeWriteTask,
                    sharedMemory.toString(),
                    isCurrentlyEmpty ? "FREE" : currentPipelineOpType,
                    stalledStages,
                    fetchStallReason
            ));

            // PHASE 5: PULL SHIFT (Physical shift at the end of the tick)
            // Clearing writeBuffer if Phase 1 has just successfully completed and logging has occurred
            if (busUsedForWrite) {
                writeBuffer = null;
            }

            // Exit: S3 -> writeBuffer
            if (writeBuffer == null && !lastStage.isEmpty()
                    && lastStage.getCurrentInstruction().remainingTicks == 0
            ) {
                writeBuffer = lastStage.getCurrentInstruction();
                lastStage.clear();
            }

            // Reverse Pull-traversal of stages (S2 -> S3, S1 -> S2)
            for (int i = NUM_STAGES - 2; i >= 0; i--) {
                PipelineStage currentStage = stages[i];
                PipelineStage nextStage = stages[i + 1];

                if (!currentStage.isEmpty()
                        && currentStage.getCurrentInstruction().remainingTicks == 0
                ) {
                    if (nextStage.isEmpty()) {
                        nextStage.setInstruction(currentStage.getCurrentInstruction());
                        currentStage.clear();
                    } else {
                        stalledStages.add(i + 1);
                    }
                }
            }

            // Moving from readBuffer -> S1
            if (stages[0].isEmpty() && readBuffer != null) {
                stages[0].setInstruction(readBuffer);
                readBuffer = null;
            }

            tick++;
        }

        int totalParallelTime = tick - 1;
        printTaskSchedule(tasksToProcess);
        printGanttChart(history);
        GanttPanel.display(history, taskOp);
        printMetrics(
                tasksToProcess,
                totalParallelTime,
                totalStalls,
                modeSwitchCount,
                totalStageUsage
        );
    }

    private static boolean isPipelineEmpty(PipelineStage[] stages) {
        for (PipelineStage stage : stages) {
            if (!stage.isEmpty()) return false;
        }
        return true;
    }

    private static TaskNode findNextReadyTask(
            List<TaskNode> tasks, Set<String> sharedMemory, String currentPipelineOpType
    ) {
        List<TaskNode> candidateTasks = new ArrayList<>();

        for (TaskNode task : tasks) {
            // Validation of RAW dependencies (data must be computed and written to memory)
            boolean dependenciesMet = true;
            for (TaskNode dep : task.dependencies) {
                if ("VAL".equals(dep.op)) continue;
                if (!sharedMemory.contains(dep.id)) {
                    dependenciesMet = false;
                    break;
                }
            }
            if (!dependenciesMet) continue;

            // Pipeline type validation: skip instructions of a different type
            if (currentPipelineOpType != null
                    && !currentPipelineOpType.equals(getBaseOpType(task))
            ) {
                continue;
            }
            candidateTasks.add(task);
        }

        if (candidateTasks.isEmpty()) return null;

        // Multi-criteria queue sorting
        candidateTasks.sort((a, b) -> {
            // Priority #1: alignment with the current active mode
            if (currentPipelineOpType != null) {
                boolean aMatches = getBaseOpType(a).equals(currentPipelineOpType);
                boolean bMatches = getBaseOpType(b).equals(currentPipelineOpType);
                if (aMatches != bMatches) return aMatches ? -1 : 1;
            }

            // Priority #2: higher priority for deeper levels in tree
            int levelCompare = Integer.compare(b.level, a.level);
            if (levelCompare != 0) return levelCompare;

            // Priority #3: longer computation duration (ticks / weight)
            int timeCompare = Integer.compare(b.executionTime, a.executionTime);
            if (timeCompare != 0) return timeCompare;

            // Priority #4: initial order in the description
            return Integer.compare(tasks.indexOf(a), tasks.indexOf(b));
        });
        return candidateTasks.getFirst();
    }

    private static TaskNode peekNextReadyTask(
            List<TaskNode> tasks, Set<String> sharedMemory
    ) {
        return findNextReadyTask(
                new ArrayList<>(tasks),
                sharedMemory,
                null
        );
    }

    private static String getBaseOpType(TaskNode task) {
        if (task == null) return null;

        return "MODE_" + task.executionTime + "_CLOCK"
                + (task.executionTime > 1 ? "S" : "");
    }

    private static void printGanttChart(List<PipelineSnapshot> history) {
        System.out.println("\n" + "═".repeat(25)
                + " GANTT CHART FOR STATIC PIPELINE "
                + "═".repeat(25)
        );

        System.out.printf("║ %-5s ║ %-6s ║ %-5s ║ %-5s ║ %-5s ║ %-6s ║ %-13s │ %s\n",
                "Tick", "Read", "S1", "S2", "S3", "Write", "Pipeline Mode", "Stall Reason");
        System.out.println("╠" + "═".repeat(7) + "╬" + "═".repeat(8)
                + "╬" + "═".repeat(7) + "╬" + "═".repeat(7)
                + "╬" + "═".repeat(7) + "╬" + "═".repeat(8) + "╣"
                + "─".repeat(15) + "│"
        );

        for (PipelineSnapshot snapshot : history) {
            System.out.printf("║ %-5s ║ %-6s ║ %-5s ║ %-5s ║ %-5s ║ %-6s ║ %-13s │ %s\n",
                    snapshot.tick(),
                    snapshot.readBufferTask(),
                    snapshot.stageTasks().get(0),
                    snapshot.stageTasks().get(1),
                    snapshot.stageTasks().get(2),
                    snapshot.writeBufferTask(),
                    snapshot.currentMode(),
                    snapshot.fetchStallReason() != null
                            ? "[STALL] " + snapshot.fetchStallReason() : "OK"
            );
        }
        System.out.println("═".repeat(83) + "\n");
    }

    private static void printTaskSchedule(List<TaskNode> tasks) {
        System.out.println("Operations:");
        List<TaskNode> sortedTasks = new ArrayList<>(tasks);

        // Sort tasks by their entry time into the pipeline
        sortedTasks.sort(Comparator.comparingInt(t -> t.readStart));
        for (int i = 0; i < sortedTasks.size(); i++) {
            TaskNode task = sortedTasks.get(i);

            String opSign = task.op;
            System.out.printf("[%d] %s (%s) ─ Entry: Tick_%d, Exit: Tick_%d\n",
                    i, task.expressionText, opSign, task.readStart, task.writeEnd);
        }
        System.out.println();
    }

    private static void printMetrics(
            List<TaskNode> tasksToProcess, int tPar, int totalStalls,
            int modeSwitches, int totalStageUsage
    ) {
        int totalExecutionUnits = 0;

        for (TaskNode task : tasksToProcess) {
            // Each task involves NUM_STAGES (3) stages,
            // multiplied by its individual execution weight
            totalExecutionUnits += task.executionTime * NUM_STAGES;
        }

        // Add 2 ticks to the input Read and output Write buffers
        int tSeq = totalExecutionUnits + 2;

        double speedup = (double) tSeq / tPar;
        double efficiency = speedup / (double) NUM_STAGES;
        double avgUtilization = ((double) totalStageUsage / (tPar * NUM_STAGES)) * 100;

        System.out.println("─".repeat(20) + " PERFORMANCE METRICS " + "─".repeat(20));
        System.out.printf("+ Sequential Execution Time      (T_seq)     : %d ticks\n", tSeq);
        System.out.printf("+ Parallel Static Pipeline Time  (T_par)     : %d ticks\n", tPar);
        System.out.printf("+ Acceleration Factor            (Speedup)   : %.2f\n", speedup);
        System.out.printf("+ Efficiency Coefficient         (C_ef)      : %.2f\n", efficiency);
        System.out.printf("+ Average Stage Utilization                  : %.2f%%\n", avgUtilization);
        System.out.printf("+ Total Pipeline Stall Ticks                 : %d\n", totalStalls);
        System.out.printf("+ Hardware Mode Switches         (Flushes)   : %d\n", modeSwitches);
        System.out.println("─".repeat(61) + "\n");
    }
}
