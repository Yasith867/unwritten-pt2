package dev.unwritten.progression;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HauntingStageTest {
    @Test
    void pressureThresholdsAreStable() {
        assertEquals(HauntingStage.NORMALITY, HauntingStage.fromPressure(34.99));
        assertEquals(HauntingStage.RECOGNITION, HauntingStage.fromPressure(35));
        assertEquals(HauntingStage.INTRUSION, HauntingStage.fromPressure(80));
        assertEquals(HauntingStage.REPLACEMENT, HauntingStage.fromPressure(145));
        assertEquals(HauntingStage.THE_CHOICE, HauntingStage.fromPressure(220));
    }
}
