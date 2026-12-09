package com.example.nieblafog;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.function.Consumer;

/** Logica del lado servidor: aplica cambios y sincroniza a los clientes. */
public final class FogManager {
    private FogManager() {}

    public static FogSavedData data(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(FogSavedData::load, FogSavedData::new, "nieblafog");
    }

    public static FogState effective(ServerPlayer p) {
        return data(p.server).effective(p.getUUID());
    }

    /**
     * targets == null  -> afecta a TODOS (global, incluye a los que entren despues).
     * targets != null  -> afecta solo a esos jugadores.
     * Devuelve el estado resultante (del primer objetivo si son varios).
     */
    public static FogState update(MinecraftServer server, Collection<ServerPlayer> targets, Consumer<FogState> change) {
        FogSavedData d = data(server);
        FogState result;
        if (targets == null) {
            change.accept(d.global);
            d.overrides.clear();
            result = d.global.copy();
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                FogNetwork.send(p, d.global);
            }
        } else {
            result = null;
            for (ServerPlayer p : targets) {
                FogState s = d.effective(p.getUUID()).copy();
                change.accept(s);
                d.overrides.put(p.getUUID(), s);
                FogNetwork.send(p, s);
                if (result == null) result = s.copy();
            }
            if (result == null) result = d.global.copy();
        }
        d.setDirty();
        return result;
    }
}
