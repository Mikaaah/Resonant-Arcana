package nl.townsandkingdoms.resonantarcana;

final class AimVisibility {
    private AimVisibility() {
    }

    static boolean obscures(double x, double y, double z, double lookX, double lookY, double lookZ, double particleRadius) {
        double distanceSquared = x * x + y * y + z * z;
        double radius = Math.clamp(particleRadius, 0.0, 1.0);
        double near = 1.25 + radius;
        if (distanceSquared < near * near) {
            return true;
        } else {
            double forward = x * lookX + y * lookY + z * lookZ;
            if (!(forward < 0.0) && !(forward > 6.0)) {
                double clearance = 0.4 + forward * 0.15 + radius;
                return distanceSquared - forward * forward < clearance * clearance;
            } else {
                return false;
            }
        }
    }
}
