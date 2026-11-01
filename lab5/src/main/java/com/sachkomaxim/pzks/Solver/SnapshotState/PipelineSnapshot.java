package com.sachkomaxim.pzks.Solver.SnapshotState;

import java.util.List;

public record PipelineSnapshot(
        int tick,
        String readBufferTask,          // What is currently waiting in ReadBuffer
        List<String> stageTasks,        // List of instruction IDs at each stage
        String writeBufferTask,         // What to expect in WriteBuffer
        String sharedMemoryState,       // Memory state for tracking RAW dependencies
        String currentMode,             // Current active mode
        List<Integer> stalledStages,    // Numbers of blocked stages (Multi-Stall Tracking)
        String fetchStallReason         // Why exactly is Read blocked?
) {}
