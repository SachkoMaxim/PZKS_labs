package com.sachkomaxim.pzks.Solver;

import com.sachkomaxim.pzks.Solver.SnapshotState.PipelineSnapshot;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.Map;

public class GanttPanel extends JPanel {
    private final List<PipelineSnapshot> history;
    private final Map<String, String> taskOp;

    public GanttPanel(List<PipelineSnapshot> history, Map<String, String> taskOp) {
        this.history = history;
        this.taskOp = taskOp;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;

        int cellWidth = 60;
        int cellHeight = 25;
        int startX = 50;
        int startY = 40;

        // Draw the column headers
        String[] headers = {"Tick", "Read", "S1", "S2", "S3", "Write"};
        g2.setFont(new Font("Arial", Font.BOLD, 12));
        for (int i = 0; i < headers.length; i++) {
            g2.drawString(headers[i], startX + i * cellWidth + 15, startY - 10);
        }

        // Drawing a pipeline belt based on history
        for (int row = 0; row < history.size(); row++) {
            PipelineSnapshot snap = history.get(row);
            int y = startY + row * cellHeight;

            // Tick number
            g2.setColor(Color.BLACK);
            g2.drawString(String.valueOf(snap.tick()), startX + 15, y + 18);
            g2.drawRect(startX, y, cellWidth, cellHeight);

            // Read
            g2.setColor(Color.BLACK);
            g2.drawRect(startX + cellWidth, y, cellWidth, cellHeight);
            if (!snap.readBufferTask().isEmpty()) {
                g2.setColor(new Color(167, 188, 250));
                g2.fillRect(startX + cellWidth + 1, y + 1, cellWidth - 1, cellHeight - 1);
                g2.setColor(Color.BLUE);
                g2.drawString(snap.readBufferTask(), startX + cellWidth + 10, y + 18);
            }

            // S1, S2, S3
            g2.setColor(Color.BLACK);
            for (int i = 0; i < snap.stageTasks().size(); i++) {
                String stage = snap.stageTasks().get(i);
                drawCell(g2, stage, startX + (2 + i) * cellWidth, y, cellWidth, cellHeight);
            }

            // Write
            g2.setColor(Color.BLACK);
            g2.drawRect(startX + 5 * cellWidth, y, cellWidth, cellHeight);
            if (!snap.writeBufferTask().isEmpty()) {
                g2.setColor(new Color(255, 200, 200));
                g2.fillRect(startX + 5 * cellWidth + 1, y + 1, cellWidth - 1, cellHeight - 1);
                g2.setColor(Color.RED);
                g2.drawString(snap.writeBufferTask(), startX + 5 * cellWidth + 10, y + 18);
            }
        }
    }

    private void drawCell(Graphics2D g2, String task, int x, int y, int w, int h) {
        g2.setColor(Color.BLACK);
        g2.drawRect(x, y, w, h);

        if (!"--".equals(task)) {
            switch (taskOp.get(task)) {
                case "+":
                    g2.setColor(new Color(144, 238, 144));
                    break;
                case "-":
                    g2.setColor(new Color(135, 167, 177));
                    break;
                case "*":
                    g2.setColor(new Color(238, 222, 144));
                    break;
                case "/":
                    g2.setColor(new Color(168, 135, 177));
                    break;
                default:
                    g2.setColor(new Color(154, 154, 154));
                    break;
            }
            g2.fillRect(x + 1, y + 1, w - 1, h - 1);

            g2.setColor(Color.BLACK);
            g2.drawString(task, x + 20, y + 18);
        }
    }

    public static void display(List<PipelineSnapshot> history, Map<String, String> taskOp) {
        JFrame frame = new JFrame("Visualization of a Static Pipeline – Gantt Chart");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        GanttPanel panel = new GanttPanel(history, taskOp);
        panel.setPreferredSize(new Dimension(500, 100 + history.size() * 25));

        JScrollPane scrollPane = new JScrollPane(panel);
        frame.add(scrollPane);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}
