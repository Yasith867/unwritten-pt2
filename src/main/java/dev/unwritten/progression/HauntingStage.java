package dev.unwritten.progression;

public enum HauntingStage {
    NORMALITY(0, 0.65),
    RECOGNITION(35, 1.0),
    INTRUSION(80, 1.35),
    REPLACEMENT(145, 1.7),
    THE_CHOICE(220, 2.0);

    private final int minimumPressure;
    private final double frequencyMultiplier;

    HauntingStage(int minimumPressure, double frequencyMultiplier) {
        this.minimumPressure = minimumPressure;
        this.frequencyMultiplier = frequencyMultiplier;
    }

    public int minimumPressure() {
        return minimumPressure;
    }

    public double frequencyMultiplier() {
        return frequencyMultiplier;
    }

    public static HauntingStage fromPressure(double pressure) {
        HauntingStage result = NORMALITY;
        for (HauntingStage stage : values()) {
            if (pressure >= stage.minimumPressure) {
                result = stage;
            }
        }
        return result;
    }
}
