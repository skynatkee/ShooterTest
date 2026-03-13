import java.awt.*;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public class ShooterGUI extends JFrame {

    private final ShooterPhysics physics = new ShooterPhysics();
    private final TrajectoryPlotter plotter = new TrajectoryPlotter();

    private JSlider distanceSlider;
    private JTextField distanceField;

    private JTextField shooterHeightField;
    private JTextField wheelRadiusField;
    private JTextField efficiencyField;

    private JSlider maxRPMslider;
    private JTextField maxRPMfield;

    private JSlider minAngleSlider;
    private JSlider maxAngleSlider;
    private JTextField minAngleField;
    private JTextField maxAngleField;

    public ShooterGUI() {
        super("FRC 2026 Shooter Simulator (Steep Entry, Auto Hood Adjust)");

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 750);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(buildControlPanel(), BorderLayout.WEST);
        add(plotter, BorderLayout.CENTER);

        recompute();
    }

    private JPanel buildControlPanel() {
        JPanel panel = new JPanel();
        panel.setPreferredSize(new Dimension(350, 750));
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        panel.add(new JLabel("Distance to front of hub (ft):"));
        distanceSlider = new JSlider(0, 40, 15);
        distanceSlider.setMajorTickSpacing(10);
        distanceSlider.setMinorTickSpacing(1);
        distanceSlider.setPaintTicks(true);
        distanceSlider.setPaintLabels(true);
        panel.add(distanceSlider);

        distanceField = new JTextField("15", 5);
        panel.add(distanceField);
        panel.add(Box.createVerticalStrut(10));

        panel.add(new JLabel("Shooter height (in):"));
        shooterHeightField = new JTextField("26", 5);
        panel.add(shooterHeightField);
        panel.add(Box.createVerticalStrut(10));

        panel.add(new JLabel("Wheel radius (in):"));
        wheelRadiusField = new JTextField("2", 5);
        panel.add(wheelRadiusField);
        panel.add(Box.createVerticalStrut(10));

        panel.add(new JLabel("Efficiency (0–1):"));
        efficiencyField = new JTextField("0.5", 5);
        panel.add(efficiencyField);
        panel.add(Box.createVerticalStrut(10));

        panel.add(new JLabel("Max RPM:"));
        maxRPMslider = new JSlider(0, 10000, 5000);
        maxRPMslider.setMajorTickSpacing(2000);
        maxRPMslider.setMinorTickSpacing(500);
        maxRPMslider.setPaintTicks(true);
        maxRPMslider.setPaintLabels(true);
        panel.add(maxRPMslider);

        maxRPMfield = new JTextField("5000", 6);
        panel.add(maxRPMfield);
        panel.add(Box.createVerticalStrut(20));

        panel.add(new JLabel("Min angle (deg):"));
        minAngleSlider = new JSlider(1, 89, 41);
        minAngleSlider.setMajorTickSpacing(20);
        minAngleSlider.setMinorTickSpacing(5);
        minAngleSlider.setPaintTicks(true);
        minAngleSlider.setPaintLabels(true);
        panel.add(minAngleSlider);

        minAngleField = new JTextField("41", 5);
        panel.add(minAngleField);
        panel.add(Box.createVerticalStrut(10));

        panel.add(new JLabel("Max angle (deg):"));
        maxAngleSlider = new JSlider(1, 89, 70);
        maxAngleSlider.setMajorTickSpacing(20);
        maxAngleSlider.setMinorTickSpacing(5);
        maxAngleSlider.setPaintTicks(true);
        maxAngleSlider.setPaintLabels(true);
        panel.add(maxAngleSlider);

        maxAngleField = new JTextField("70", 5);
        panel.add(maxAngleField);
        panel.add(Box.createVerticalStrut(20));

        JButton recomputeButton = new JButton("Recompute");
        panel.add(recomputeButton);

        distanceSlider.addChangeListener(e -> {
            distanceField.setText(String.valueOf(distanceSlider.getValue()));
            recompute();
        });

        maxRPMslider.addChangeListener(e -> {
            maxRPMfield.setText(String.valueOf(maxRPMslider.getValue()));
            recompute();
        });

        minAngleSlider.addChangeListener(e -> {
            minAngleField.setText(String.valueOf(minAngleSlider.getValue()));
            if (minAngleSlider.getValue() > maxAngleSlider.getValue())
                maxAngleSlider.setValue(minAngleSlider.getValue());
            recompute();
        });

        maxAngleSlider.addChangeListener(e -> {
            maxAngleField.setText(String.valueOf(maxAngleSlider.getValue()));
            if (maxAngleSlider.getValue() < minAngleSlider.getValue())
                minAngleSlider.setValue(maxAngleSlider.getValue());
            recompute();
        });

        addDocListener(distanceField);
        addDocListener(shooterHeightField);
        addDocListener(wheelRadiusField);
        addDocListener(efficiencyField);
        addDocListener(maxRPMfield);
        addDocListener(minAngleField);
        addDocListener(maxAngleField);

        recomputeButton.addActionListener(e -> recompute());

        return panel;
    }

    private void addDocListener(JTextField field) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { recompute(); }
            @Override public void removeUpdate(DocumentEvent e) { recompute(); }
            @Override public void changedUpdate(DocumentEvent e) { recompute(); }
        });
    }

    private void recompute() {
        try {
            double distanceFrontFt = parseNonNegative(distanceField.getText(), 15);
            distanceSlider.setValue((int)Math.round(distanceFrontFt));
            double distanceFrontIn = distanceFrontFt * 12.0;

            double shooterHeightIn = parseNonNegative(shooterHeightField.getText(), 26);

            double hubRimHeightIn = 72.0;
            if (hubRimHeightIn < shooterHeightIn) hubRimHeightIn = shooterHeightIn;

            double wheelRadiusIn = parseNonNegative(wheelRadiusField.getText(), 2);
            if (wheelRadiusIn < 0.01) wheelRadiusIn = 0.01;

            double efficiency = parseNonNegative(efficiencyField.getText(), 0.5);
            if (efficiency <= 0) efficiency = 0.01;
            if (efficiency > 1) efficiency = 1.0;

            double maxRPM = parseNonNegative(maxRPMfield.getText(), 5000);
            if (maxRPM < 1) maxRPM = 1;
            maxRPMslider.setValue((int)Math.round(maxRPM));

            double minAngle = parseNonNegative(minAngleField.getText(), 41);
            double maxAngle = parseNonNegative(maxAngleField.getText(), 70);

            if (minAngle < 1) minAngle = 1;
            if (maxAngle > 89) maxAngle = 89;
            if (maxAngle < minAngle) maxAngle = minAngle;

            minAngleSlider.setValue((int)Math.round(minAngle));
            maxAngleSlider.setValue((int)Math.round(maxAngle));

            double hubDepth = 41.7;
            double hubWidth = 47.0;

            double distanceRimIn = distanceFrontIn + hubDepth / 2.0;

            physics.setHubGeometry(distanceFrontIn, hubRimHeightIn, hubWidth, hubDepth);

            ShooterPhysics.ShotResult result = physics.computeOptionC(
                    distanceRimIn,
                    shooterHeightIn,
                    hubRimHeightIn,
                    wheelRadiusIn,
                    efficiency,
                    maxRPM,
                    minAngle,
                    maxAngle
            );

            plotter.setHub(distanceFrontIn, hubRimHeightIn, hubWidth, hubDepth);
            plotter.setResult(result);

        } catch (Exception ignored) {}
    }

    private double parseNonNegative(String text, double fallback) {
        try {
            double v = Double.parseDouble(text.trim());
            return Math.max(v, 0);
        } catch (Exception e) {
            return fallback;
        }
    }
}