package dev.unwritten.progression;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PressureModelTest {
    @Test
    void photographsAccelerateRecognition() {
        double withoutCamera = PressureModel.targetPressure(2, 0, 0, 0);
        double withCamera = PressureModel.targetPressure(2, 2, 0, 0);
        assertTrue(withCamera - withoutCamera >= 25.0);
        assertEquals(HauntingStage.RECOGNITION, HauntingStage.fromPressure(withCamera));
    }

    @Test
    void pressureMovesGraduallyAndDoesNotOvershoot() {
        assertEquals(0.08, PressureModel.easeToward(0.0, 10.0, 0.08), 0.00001);
        assertEquals(10.0, PressureModel.easeToward(9.99, 10.0, 0.08), 0.00001);
        assertEquals(9.992, PressureModel.easeToward(10.0, 0.0, 0.08), 0.00001);
    }

    @Test
    void escalationShortensButBoundsEventIntervals() {
        long normal = PressureModel.eventIntervalTicks(1800, HauntingStage.NORMALITY, 1.0);
        long replacement = PressureModel.eventIntervalTicks(1800, HauntingStage.REPLACEMENT, 1.0);
        assertTrue(replacement < normal);
        assertTrue(replacement >= 200);
    }
}
