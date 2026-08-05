package dev.unwritten.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.unwritten.UnwrittenMod;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class UnwrittenConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "the-unwritten.json";

    public boolean enabled = true;
    public double eventFrequencyMultiplier = 1.0;
    public long baseEventIntervalTicks = 1800;
    public long minimumEventIntervalTicks = 400;
    public int gracePeriodMinutes = 12;
    public int maximumReversibleChangesPerPlayer = 3;
    public int reversibleChangeDurationTicks = 500;
    public double viewDistance = 48.0;
    public double viewHalfAngleDegrees = 52.0;
    public boolean allowInventoryIntrusions = true;
    public boolean allowReversibleWorldChanges = true;
    public boolean surveyorEnabled = true;
    public boolean debugLogging = false;

    public static UnwrittenConfig load() {
        Path path = FMLPaths.CONFIGDIR.get().resolve(FILE_NAME);
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                UnwrittenConfig loaded = GSON.fromJson(reader, UnwrittenConfig.class);
                if (loaded != null) {
                    loaded.sanitize();
                    loaded.save(path);
                    return loaded;
                }
            } catch (Exception exception) {
                UnwrittenMod.LOGGER.error("Could not read {}. Using defaults.", path, exception);
            }
        }

        UnwrittenConfig config = new UnwrittenConfig();
        config.save(path);
        return config;
    }

    private void sanitize() {
        eventFrequencyMultiplier = clamp(eventFrequencyMultiplier, 0.05, 10.0);
        baseEventIntervalTicks = Math.max(200, baseEventIntervalTicks);
        minimumEventIntervalTicks = Math.max(100, minimumEventIntervalTicks);
        gracePeriodMinutes = Math.max(0, gracePeriodMinutes);
        maximumReversibleChangesPerPlayer = Math.max(0, maximumReversibleChangesPerPlayer);
        reversibleChangeDurationTicks = Math.max(40, reversibleChangeDurationTicks);
        viewDistance = clamp(viewDistance, 8.0, 128.0);
        viewHalfAngleDegrees = clamp(viewHalfAngleDegrees, 15.0, 89.0);
    }

    private void save(Path path) {
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException exception) {
            UnwrittenMod.LOGGER.error("Could not write default config {}", path, exception);
        }
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }
}
