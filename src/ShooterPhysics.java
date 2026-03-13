public class ShooterPhysics {

    private final double g = 386.088; // in/s^2

    private double hubFrontXIn = 0;
    private double hubDepthIn = 41.7;
    private double hubWidthIn = 47.0;
    private double hubRimHeightIn = 72.0;

    private final double ballRadiusIn = 15.0 / 2.54 / 2.0;

    public void setHubGeometry(double frontX, double rimHeight, double width, double depth) {
        this.hubFrontXIn = frontX;
        this.hubRimHeightIn = rimHeight;
        this.hubWidthIn = width;
        this.hubDepthIn = depth;
    }

    /**
     * Mode D‑A:
     * Steepest downward final‑velocity angle, automatically lowering hood angle
     * until RPM <= maxRPM.
     */
    public ShotResult computeOptionC(
            double distanceRimIn,
            double shooterHeightIn,
            double hubRimHeightIn,
            double wheelRadiusIn,
            double efficiency,
            double maxRPM,
            double minAngleDeg,
            double maxAngleDeg
    ) {
        distanceRimIn = Math.max(distanceRimIn, 0);
        shooterHeightIn = Math.max(shooterHeightIn, 0);
        hubRimHeightIn = Math.max(hubRimHeightIn, shooterHeightIn);
        wheelRadiusIn = Math.max(wheelRadiusIn, 0.01);
        efficiency = Math.max(0.01, Math.min(efficiency, 1.0));
        maxRPM = Math.max(maxRPM, 1);

        double h = hubRimHeightIn - shooterHeightIn;

        double bestAngle = Double.NaN;
        double bestVelocity = Double.NaN;
        double bestTime = Double.NaN;
        double bestRPM = Double.NaN;
        double bestFinalAngle = Double.NaN;

        // Search from steepest → flattest
        for (double angleDeg = maxAngleDeg; angleDeg >= minAngleDeg; angleDeg -= 0.1) {

            double theta = Math.toRadians(angleDeg);
            double cos = Math.cos(theta);
            double tan = Math.tan(theta);

            double denom = 2 * cos * cos * (distanceRimIn * tan - h);
            if (denom <= 0) continue;

            double v = Math.sqrt((g * distanceRimIn * distanceRimIn) / denom);
            double t = distanceRimIn / (v * cos);

            double vx = v * cos;
            double vy = v * Math.sin(theta) - g * t;

            if (vy >= 0) continue; // must be descending

            double rpm = velocityToRPM(v, wheelRadiusIn, efficiency);

            // If RPM too high, lower hood (continue loop)
            if (rpm > maxRPM) continue;

            double finalAngle = Math.atan2(vy, vx); // negative = downward

            if (Double.isNaN(bestAngle)) {
                bestAngle = theta;
                bestVelocity = v;
                bestTime = t;
                bestRPM = rpm;
                bestFinalAngle = finalAngle;
            } else {
                if (finalAngle < bestFinalAngle - 1e-4) {
                    bestAngle = theta;
                    bestVelocity = v;
                    bestTime = t;
                    bestRPM = rpm;
                    bestFinalAngle = finalAngle;
                } else if (Math.abs(finalAngle - bestFinalAngle) <= 1e-4 && rpm < bestRPM) {
                    bestAngle = theta;
                    bestVelocity = v;
                    bestTime = t;
                    bestRPM = rpm;
                    bestFinalAngle = finalAngle;
                }
            }
        }

        if (Double.isNaN(bestAngle)) {
            return ShotResult.invalid(minAngleDeg, maxAngleDeg);
        }

        double[][] traj = generateTrajectory(bestAngle, bestVelocity, shooterHeightIn);

        return new ShotResult(
                bestAngle,
                bestVelocity,
                bestRPM,
                bestTime,
                true,
                traj,
                Math.toRadians(minAngleDeg),
                Math.toRadians(maxAngleDeg)
        );
    }

    private double velocityToRPM(double ballVelocityInPerSec, double wheelRadiusIn, double efficiency) {
        double wheelSurfaceVelocity = ballVelocityInPerSec / efficiency;
        double circumferenceIn = 2 * Math.PI * wheelRadiusIn;
        double revPerSec = wheelSurfaceVelocity / circumferenceIn;
        return revPerSec * 60.0;
    }

    private double[][] generateTrajectory(double angleRad, double velocity, double shooterHeightIn) {
        if (Double.isNaN(angleRad) || Double.isNaN(velocity)) {
            return new double[0][0];
        }

        double cos = Math.cos(angleRad);
        double sin = Math.sin(angleRad);

        double vx = velocity * cos;
        double vy0 = velocity * sin;

        double dt = 0.01;
        double t = 0;

        java.util.ArrayList<double[]> pts = new java.util.ArrayList<>();

        while (t < 3.0) {
            double x = vx * t;
            double y = shooterHeightIn + vy0 * t - 0.5 * g * t * t;
            if (y < 0) y = 0;

            pts.add(new double[]{x, y});
            if (y <= 0 && t > 0) break;

            t += dt;
        }

        return pts.toArray(new double[0][]);
    }

    public static class ShotResult {
        public final double angleRad;
        public final double velocityInPerSec;
        public final double rpm;
        public final double timeOfFlightSec;
        public final boolean valid;
        public final double[][] trajectory;
        public final double minAngleRad;
        public final double maxAngleRad;

        public ShotResult(double angleRad,
                          double velocityInPerSec,
                          double rpm,
                          double timeOfFlightSec,
                          boolean valid,
                          double[][] trajectory,
                          double minAngleRad,
                          double maxAngleRad) {
            this.angleRad = angleRad;
            this.velocityInPerSec = velocityInPerSec;
            this.rpm = rpm;
            this.timeOfFlightSec = timeOfFlightSec;
            this.valid = valid;
            this.trajectory = trajectory;
            this.minAngleRad = minAngleRad;
            this.maxAngleRad = maxAngleRad;
        }

        public static ShotResult invalid(double minAngleDeg, double maxAngleDeg) {
            return new ShotResult(
                    Double.NaN, Double.NaN, Double.NaN, Double.NaN,
                    false, new double[0][0],
                    Math.toRadians(minAngleDeg),
                    Math.toRadians(maxAngleDeg)
            );
        }
    }
}