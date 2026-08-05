package dev.unwritten.progression;

public final class PressureModel {
    private PressureModel() {
    }

    public static double targetPressure(long nightsObserved, int photographs, int investigations, int retreats) {
        double nightPressure = Math.min(150.0, nightsObserved * 11.0);
        double cameraPressure = photographs * 13.0;
        double curiosityPressure = investigations * 2.25;
        double retreatPressure = retreats * 0.75;
        return Math.max(0.0, nightPressure + cameraPressure + curiosityPressure + retreatPressure);
    }

    public static double easeToward(double current, double target, double maxStep) {
        if (current < target) {
            return Math.min(target, current + maxStep);
        }
        return Math.max(target, current - maxStep * 0.1);
    }

    public static long eventIntervalTicks(long baseInterval, HauntingStage stage, double frequencyMultiplier) {
        double divisor = Math.max(0.05, stage.frequencyMultiplier() * frequencyMultiplier);
        return Math.max(200L, Math.round(baseInterval / divisor));
    }
}
