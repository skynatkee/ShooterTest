import java.awt.*;
import javax.swing.*;

public class TrajectoryPlotter extends JPanel {

    private ShooterPhysics.ShotResult result;

    private double hubFrontXIn = 0;
    private double hubRimHeightIn = 72.0;
    private double hubWidthIn = 47.0;
    private double hubDepthIn = 41.7;

    private static final double MAX_Y_IN = 150.0;

    public void setResult(ShooterPhysics.ShotResult result) {
        this.result = result;
        repaint();
    }

    public void setHub(double hubFrontXIn, double hubRimHeightIn, double hubWidthIn, double hubDepthIn) {
        this.hubFrontXIn = hubFrontXIn;
        this.hubRimHeightIn = hubRimHeightIn;
        this.hubWidthIn = hubWidthIn;
        this.hubDepthIn = hubDepthIn;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (result == null) return;

        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        int margin = 60;

        g2.setColor(Color.BLACK);
        g2.setStroke(new BasicStroke(2));
        g2.drawLine(margin, h - margin, w - margin, h - margin);
        g2.drawLine(margin, h - margin, margin, margin);

        g2.setFont(new Font("Arial", Font.PLAIN, 14));
        g2.drawString("Distance (in)", w / 2 - 40, h - 20);
        g2.drawString("Height (in)", 10, margin - 20);

        double[][] traj = result.trajectory;
        if (traj.length < 2) {
            g2.drawString("No valid trajectory", margin + 10, margin + 20);
            return;
        }

        double maxX = 0;
        for (double[] p : traj) maxX = Math.max(maxX, p[0]);
        maxX = Math.max(maxX, hubFrontXIn + hubDepthIn);
        if (maxX == 0) maxX = 1;
        maxX *= 1.1;

        double maxY = MAX_Y_IN;

        drawHub(g2, w, h, margin, maxX, maxY);

        g2.setColor(result.valid ? Color.BLUE : Color.RED);
        g2.setStroke(new BasicStroke(2));

        for (int i = 0; i < traj.length - 1; i++) {
            double x1 = traj[i][0], y1 = traj[i][1];
            double x2 = traj[i + 1][0], y2 = traj[i + 1][1];

            int px1 = margin + (int)((x1 / maxX) * (w - 2 * margin));
            int py1 = h - margin - (int)((y1 / maxY) * (h - 2 * margin));
            int px2 = margin + (int)((x2 / maxX) * (w - 2 * margin));
            int py2 = h - margin - (int)((y2 / maxY) * (h - 2 * margin));

            g2.drawLine(px1, py1, px2, py2);
        }

        g2.setColor(Color.BLACK);
        g2.setFont(new Font("Consolas", Font.PLAIN, 14));

        int tx = margin + 10, ty = margin + 20;

        g2.drawString(String.format("Angle range: %.1f° – %.1f°",
                Math.toDegrees(result.minAngleRad),
                Math.toDegrees(result.maxAngleRad)), tx, ty); ty += 18;

        g2.drawString(String.format("Chosen angle: %.2f°",
                Math.toDegrees(result.angleRad)), tx, ty); ty += 18;

        g2.drawString(String.format("Velocity: %.1f in/s", result.velocityInPerSec), tx, ty); ty += 18;
        g2.drawString(String.format("RPM: %.1f", result.rpm), tx, ty); ty += 18;
        g2.drawString(String.format("Time of flight: %.3f s", result.timeOfFlightSec), tx, ty);
    }

    private void drawHub(Graphics2D g2, int w, int h, int margin, double maxX, double maxY) {
        g2.setColor(new Color(180, 0, 0));
        g2.setStroke(new BasicStroke(3));

        int baseFrontX = margin + (int)((hubFrontXIn / maxX) * (w - 2 * margin));
        int baseBackX = margin + (int)(((hubFrontXIn + hubDepthIn) / maxX) * (w - 2 * margin));

        int baseY = h - margin;
        int topY = h - margin - (int)((hubRimHeightIn / maxY) * (h - 2 * margin));

        double rimCenterX = hubFrontXIn + hubDepthIn / 2.0;
        double rimLeft = rimCenterX - hubWidthIn / 2.0;
        double rimRight = rimCenterX + hubWidthIn / 2.0;

        int rimLeftX = margin + (int)((rimLeft / maxX) * (w - 2 * margin));
        int rimRightX = margin + (int)((rimRight / maxX) * (w - 2 * margin));

        g2.drawLine(baseFrontX, baseY, baseFrontX, topY);
        g2.drawLine(baseBackX, baseY, baseBackX, topY);
        g2.drawLine(rimLeftX, topY, rimRightX, topY);

        g2.setColor(Color.BLACK);
        g2.drawString("Hub", (rimLeftX + rimRightX) / 2 - 10, topY - 10);
    }
}