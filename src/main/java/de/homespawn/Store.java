package de.homespawn;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;

/** Speichert Spawn und Homes in <Welt>/homespawn.json */
public class Store {
    public record Pos(String dim, double x, double y, double z, float yaw, float pitch) {
        static Pos of(ServerPlayer p) {
            return new Pos(p.serverLevel().dimension().location().toString(),
                    p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot());
        }

        boolean teleport(ServerPlayer p) {
            ServerLevel level = p.server.getLevel(
                    ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(dim)));
            if (level == null) return false;
            p.stopRiding();
            p.teleportTo(level, x, y, z, yaw, pitch);
            return true;
        }
    }

    public static class Data {
        Pos spawn;
        Map<String, LinkedHashMap<String, Pos>> homes = new LinkedHashMap<>();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    static Data data = new Data();
    private static Path file;

    static void load(MinecraftServer server) {
        file = server.getWorldPath(LevelResource.ROOT).resolve("homespawn.json");
        data = new Data();
        if (!Files.exists(file)) return;
        try {
            Data loaded = GSON.fromJson(Files.readString(file), Data.class);
            if (loaded != null) data = loaded;
        } catch (IOException | RuntimeException e) {
            // Nicht mit leeren Daten weiterlaufen, sonst wird die Datei beim nächsten Speichern überschrieben
            throw new IllegalStateException("homespawn.json ist nicht lesbar: " + file, e);
        }
    }

    static void save() {
        try {
            Path tmp = file.resolveSibling("homespawn.json.tmp");
            Files.writeString(tmp, GSON.toJson(data));
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("homespawn.json konnte nicht gespeichert werden", e);
        }
    }

    static LinkedHashMap<String, Pos> homes(ServerPlayer p) {
        return data.homes.computeIfAbsent(p.getStringUUID(), k -> new LinkedHashMap<>());
    }
}
