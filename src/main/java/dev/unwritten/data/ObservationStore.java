package dev.unwritten.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import dev.unwritten.UnwrittenMod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class ObservationStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type MAP_TYPE = new TypeToken<Map<UUID, PlayerObservation>>() { }.getType();
    private final Map<UUID, PlayerObservation> players = new LinkedHashMap<>();
    private Path path;

    public void load(MinecraftServer server) {
        path = server.getWorldPath(LevelResource.ROOT).resolve("the_unwritten").resolve("observations.json");
        players.clear();
        if (!Files.exists(path)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(path)) {
            Map<UUID, PlayerObservation> loaded = GSON.fromJson(reader, MAP_TYPE);
            if (loaded != null) {
                players.putAll(loaded);
            }
        } catch (Exception exception) {
            UnwrittenMod.LOGGER.error("The Surveyor could not read its observations", exception);
        }
    }

    public PlayerObservation get(ServerPlayer player, long tick) {
        return players.computeIfAbsent(player.getUUID(), ignored -> PlayerObservation.create(player, tick));
    }

    public PlayerObservation get(UUID playerId) {
        return players.get(playerId);
    }

    public void reset(UUID playerId) {
        players.remove(playerId);
    }

    public void save() {
        if (path == null) {
            return;
        }
        try {
            Files.createDirectories(path.getParent());
            Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
            try (Writer writer = Files.newBufferedWriter(temporary)) {
                GSON.toJson(players, MAP_TYPE, writer);
            }
            Files.move(temporary, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception exception) {
            UnwrittenMod.LOGGER.error("The Surveyor could not preserve its observations", exception);
        }
    }
}
