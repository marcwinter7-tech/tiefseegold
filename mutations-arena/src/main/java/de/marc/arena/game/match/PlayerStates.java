package de.marc.arena.game.match;

import de.marc.arena.api.ArenaService;
import de.marc.arena.game.combat.StatApplier;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;

/** Zustandswechsel eines Spielers (Lobby, Kämpfer, Zuschauer). */
public final class PlayerStates {

    private PlayerStates() {}

    public static void reset(Player p) {
        for (PotionEffect e : p.getActivePotionEffects()) p.removePotionEffect(e.getType());
        p.setFireTicks(0);
        p.setFreezeTicks(0);
        p.setFallDistance(0);
        p.setArrowsInBody(0);
        p.setAbsorptionAmount(0);
        p.setFoodLevel(20);
        p.setSaturation(5);
        p.setExhaustion(0);
        p.setGlowing(false);
        p.setInvisible(false);
        p.setVelocity(new org.bukkit.util.Vector());
        p.setHealth(StatApplier.maxHealth(p));
    }

    public static void lobby(Player p, ArenaService arenas, boolean teleport) {
        if (p.isDead()) return;
        if (p.getGameMode() != GameMode.ADVENTURE) p.setGameMode(GameMode.ADVENTURE);
        p.setAllowFlight(false);
        p.setFlying(false);
        reset(p);
        p.getInventory().clear();
        p.setItemOnCursor(null);
        if (teleport) {
            try { p.teleport(arenas.lobbySpawn()); } catch (Exception ignored) {}
        }
        try { arenas.applyLobbyAmbience(p); } catch (Exception ignored) {}
    }

    public static void fighter(Player p) {
        if (p.getGameMode() != GameMode.SURVIVAL) p.setGameMode(GameMode.SURVIVAL);
        p.setAllowFlight(false);
        p.setFlying(false);
        reset(p);
    }

    public static void spectator(Player p) {
        p.getInventory().clear();
        p.setItemOnCursor(null);
        for (PotionEffect e : p.getActivePotionEffects()) p.removePotionEffect(e.getType());
        p.setFireTicks(0);
        p.setGameMode(GameMode.SPECTATOR);
    }
}
