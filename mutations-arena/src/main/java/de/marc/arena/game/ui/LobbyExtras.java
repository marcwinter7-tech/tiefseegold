package de.marc.arena.game.ui;

import de.marc.arena.game.GameManager;
import de.marc.arena.game.stats.HallOfFame;
import de.marc.arena.game.util.Items;
import de.marc.arena.game.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Allay;
import org.bukkit.entity.Axolotl;
import org.bukkit.entity.Breedable;
import org.bukkit.entity.Cat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Fox;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Panda;
import org.bukkit.entity.Parrot;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Lobby-Extras: Haustiere, die dir in der Lobby folgen (freigeschaltet über Siege), und wechselbare
 * Lobby-Musik aus Notenblock-Klängen (Kategorie „Musikblöcke“ – der Regler in den Toneinstellungen gilt).
 */
public final class LobbyExtras implements Listener {

    // ------------------------------------------------------------------ Haustiere

    public enum Pet {
        FOX("fuchs", "Baby-Fuchs", EntityType.FOX, Material.FOX_SPAWN_EGG, 0),
        CAT("katze", "Kätzchen", EntityType.CAT, Material.CAT_SPAWN_EGG, 0),
        AXOLOTL("axolotl", "Axolotl", EntityType.AXOLOTL, Material.AXOLOTL_SPAWN_EGG, 1),
        FROG("frosch", "Frosch", EntityType.FROG, Material.FROG_SPAWN_EGG, 3),
        BEE("biene", "Biene", EntityType.BEE, Material.BEE_SPAWN_EGG, 5),
        ALLAY("allay", "Allay", EntityType.ALLAY, Material.ALLAY_SPAWN_EGG, 8),
        PANDA("panda", "Baby-Panda", EntityType.PANDA, Material.PANDA_SPAWN_EGG, 12),
        PARROT("papagei", "Papagei", EntityType.PARROT, Material.PARROT_SPAWN_EGG, 15),
        SNIFFER("sniffer", "Baby-Sniffer", EntityType.SNIFFER, Material.SNIFFER_SPAWN_EGG, 20),
        WITHER("wither", "Mini-Wither", EntityType.WITHER, Material.WITHER_SKELETON_SKULL, 30, 0.3, 1.4),
        DRAGON("drache", "Mini-Enderdrache", EntityType.ENDER_DRAGON, Material.DRAGON_HEAD, 50, 1, 1.8),
        WARDEN("warden", "Mini-Warden", EntityType.WARDEN, Material.SCULK_SHRIEKER, 100, 0.36, 0);

        public final String id, display;
        final EntityType type;
        final Material icon;
        final int wins;
        /** Verkleinerung (Attribut SCALE); > 0 = ohne KI, wird per Teleport mitgeführt, Schwebehöhe in Blöcken. */
        final double scale, hover;

        Pet(String id, String display, EntityType type, Material icon, int wins) { this(id, display, type, icon, wins, 0, 0); }

        Pet(String id, String display, EntityType type, Material icon, int wins, double scale, double hover) {
            this.id = id; this.display = display; this.type = type; this.icon = icon; this.wins = wins; this.scale = scale; this.hover = hover;
        }

        static Pet byId(String s) {
            for (Pet p : values()) if (p.id.equalsIgnoreCase(s) || p.name().equalsIgnoreCase(s)) return p;
            return null;
        }
    }

    // ------------------------------------------------------------------ Musik

    private record Track(Sound sound, float volume, int[][] steps) {}
    private record Song(String id, String display, String mood, Material icon, int ticksPerStep, List<Track> tracks, int length) {}

    private static final String TAG = "mutationsarena_pet";

    private final GameManager manager;
    private final File file;
    private final YamlConfiguration prefs;
    private final Map<UUID, Mob> pets = new HashMap<>();
    private final Map<UUID, int[]> playback = new HashMap<>();   // {Lied, Schritt, Tick im Schritt}
    private final List<Song> songs = new ArrayList<>();
    private BukkitTask task;
    private int tick;

    public LobbyExtras(GameManager manager) {
        this.manager = manager;
        this.file = new File(manager.plugin().getDataFolder(), "lobby.yml");
        this.prefs = YamlConfiguration.loadConfiguration(file);
        buildSongs();
    }

    public void start() {
        if (task == null) task = Bukkit.getScheduler().runTaskTimer(manager.plugin(), this::tick, 20L, 1L);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        for (Mob m : pets.values()) if (m.isValid()) m.remove();
        pets.clear();
        for (var l : dragons.values()) for (var d : l) if (d.isValid()) d.remove();
        dragons.clear();
        var w = manager.world();
        if (w != null) for (Entity e : w.getEntities()) if (e.getScoreboardTags().contains(TAG)) e.remove();
    }

    private void save() {
        try { prefs.save(file); } catch (IOException e) { manager.plugin().getLogger().warning("lobby.yml: " + e.getMessage()); }
    }

    private Pet petOf(Player p) {
        String s = prefs.getString(p.getUniqueId() + ".haustier");
        Pet pet = s == null ? null : Pet.byId(s);
        return pet != null && unlocked(p, pet) ? pet : null;
    }

    /** Liedindex, -1 = aus. Neue Spieler hören das erste Lied. */
    private int songOf(Player p) {
        return Math.min(songs.size() - 1, prefs.getInt(p.getUniqueId() + ".musik", 0));
    }

    private int wins(Player p) {
        HallOfFame.Entry e = manager.hallOfFame().get(p.getUniqueId());
        return e == null ? 0 : e.wins();
    }

    private boolean unlocked(Player p, Pet pet) {
        return pet.wins <= 0 || p.hasPermission("arena.admin") || wins(p) >= pet.wins;
    }

    public void setPet(Player p, Pet pet) {
        prefs.set(p.getUniqueId() + ".haustier", pet == null ? null : pet.id);
        save();
        despawn(p.getUniqueId());
    }

    public void setSong(Player p, int idx) {
        prefs.set(p.getUniqueId() + ".musik", idx);
        save();
        playback.remove(p.getUniqueId());
    }

    // ------------------------------------------------------------------ Ablauf

    private void tick() {
        tick++;
        var w = manager.world();
        if (w == null) return;
        for (Player p : w.getPlayers()) {
            boolean lobby = manager.inLobby(p.getLocation()) && p.getGameMode() != org.bukkit.GameMode.SPECTATOR;
            // Musik
            int s = songOf(p);
            if (lobby && s >= 0) music(p, s);
            else playback.remove(p.getUniqueId());
            // Mini-Bosse: jede Tick sanft hinterher
            if (lobby && tick % 5 != 0) {
                Pet pet = petOf(p);
                Mob m = pets.get(p.getUniqueId());
                if (pet == Pet.DRAGON) followDragon(p);
                else if (pet != null && pet.scale > 0 && m != null && m.isValid() && m.getType() == pet.type) glide(p, pet, m);
            }
            // Haustier (alle 5 Ticks)
            if (tick % 5 == 0) {
                Pet pet = lobby ? petOf(p) : null;
                if (pet == null) despawn(p.getUniqueId());
                else follow(p, pet);
            }
        }
        if (tick % 100 == 0) {
            for (UUID id : new ArrayList<>(dragons.keySet())) {
                Player p = Bukkit.getPlayer(id);
                if (p == null || !p.isOnline() || !p.getWorld().equals(w)) despawn(id);
            }
            pets.entrySet().removeIf(e -> {
                Player p = Bukkit.getPlayer(e.getKey());
                if (p == null || !p.isOnline() || !p.getWorld().equals(w)) { if (e.getValue().isValid()) e.getValue().remove(); return true; }
                return false;
            });
        }
    }

    private void despawn(UUID id) {
        Mob m = pets.remove(id);
        if (m != null && m.isValid()) m.remove();
        List<org.bukkit.entity.Display> parts = dragons.remove(id);
        if (parts != null) for (var d : parts) if (d.isValid()) d.remove();
        dragonPos.remove(id);
    }

    // ------------------------------------------------------------------ Mini-Enderdrache (aus Display-Teilen)

    private final Map<UUID, List<org.bukkit.entity.Display>> dragons = new HashMap<>();
    private final Map<UUID, Location> dragonPos = new HashMap<>();

    /** Gesamtgröße des Mini-Drachen. */
    private static final float DS = 1.3f;

    /** Teile: Material, min x/y/z, Größe x/y/z (Blick nach +Z, Ursprung = Körpermitte). */
    private static final Object[][] DRAGON = {
            {Material.BLACK_CONCRETE, -0.17, -0.13, -0.32, 0.34, 0.26, 0.64},      // Körper
            {Material.BLACK_CONCRETE, -0.08, -0.02, 0.28, 0.16, 0.16, 0.26},       // Hals
            {Material.BLACK_CONCRETE, -0.07, -0.08, -0.58, 0.14, 0.14, 0.28},      // Schwanz 1
            {Material.BLACK_CONCRETE, -0.05, -0.06, -0.82, 0.10, 0.10, 0.26},      // Schwanz 2
            {Material.BLACK_CONCRETE, -0.03, -0.04, -1.02, 0.06, 0.06, 0.22},      // Schwanz 3
            {Material.GRAY_CONCRETE, -0.03, 0.13, -0.28, 0.06, 0.06, 0.08},        // Rückenzacken
            {Material.GRAY_CONCRETE, -0.03, 0.13, -0.04, 0.06, 0.06, 0.08},
            {Material.GRAY_CONCRETE, -0.03, 0.13, 0.20, 0.06, 0.06, 0.08},
            {Material.BLACK_CONCRETE, 0.10, -0.32, -0.05, 0.07, 0.20, 0.07},       // Beine
            {Material.BLACK_CONCRETE, -0.17, -0.32, -0.05, 0.07, 0.20, 0.07},
    };

    private void followDragon(Player p) {
        UUID id = p.getUniqueId();
        List<org.bukkit.entity.Display> parts = dragons.get(id);
        if (parts != null) for (var d : parts) if (!d.isValid()) { despawn(id); parts = null; break; }
        Location pl = p.getLocation();
        if (parts == null) {
            Location at = behind(pl).add(0, 1.6, 0);
            at.setYaw(pl.getYaw());
            parts = new ArrayList<>();
            for (Object[] o : DRAGON) {
                float[] f = new float[6];
                for (int i = 0; i < 6; i++) f[i] = ((Number) o[i + 1]).floatValue() * DS;
                parts.add(at.getWorld().spawn(at, org.bukkit.entity.BlockDisplay.class, b -> {
                    b.setBlock(((Material) o[0]).createBlockData());
                    prepDisplay(b);
                    b.setTransformation(new org.bukkit.util.Transformation(new org.joml.Vector3f(f[0], f[1], f[2]), new org.joml.Quaternionf(),
                            new org.joml.Vector3f(f[3], f[4], f[5]), new org.joml.Quaternionf()));
                }));
            }
            // Flügel (Gelenk an der Körperseite)
            for (int side = 0; side < 2; side++) {
                final int sd = side;
                parts.add(at.getWorld().spawn(at, org.bukkit.entity.BlockDisplay.class, b -> {
                    b.setBlock(Material.GRAY_CONCRETE.createBlockData());
                    prepDisplay(b);
                    b.setTransformation(wing(sd, 0.4f));
                }));
            }
            // Kopf: echter Drachenkopf
            parts.add(at.getWorld().spawn(at, org.bukkit.entity.ItemDisplay.class, d -> {
                d.setItemStack(new org.bukkit.inventory.ItemStack(Material.DRAGON_HEAD));
                d.setItemDisplayTransform(org.bukkit.entity.ItemDisplay.ItemDisplayTransform.FIXED);
                prepDisplay(d);
                d.setTransformation(new org.bukkit.util.Transformation(new org.joml.Vector3f(0, 0.12f * DS, 0.66f * DS),
                        new org.joml.Quaternionf().rotateY((float) Math.PI), new org.joml.Vector3f(0.42f * DS, 0.42f * DS, 0.42f * DS), new org.joml.Quaternionf()));
            }));
            dragons.put(id, parts);
            dragonPos.put(id, at);
            return;
        }
        // Zielpunkt: seitlich hinter dem Spieler, schwebend mit Wippen
        org.bukkit.util.Vector dir = pl.getDirection().setY(0);
        if (dir.lengthSquared() < 1e-6) dir = new org.bukkit.util.Vector(0, 0, 1);
        dir.normalize();
        org.bukkit.util.Vector side = new org.bukkit.util.Vector(-dir.getZ(), 0, dir.getX());
        Location target = pl.clone().add(dir.clone().multiply(-1.6)).add(side.multiply(-1.1));
        target.setY(pl.getY() + 1.9 + Math.sin(tick / 8.0) * 0.15);
        Location cur = dragonPos.get(id);
        if (cur == null || !cur.getWorld().equals(target.getWorld()) || cur.distanceSquared(target) > 16 * 16) cur = target.clone();
        Location next = cur.clone().add(target.toVector().subtract(cur.toVector()).multiply(0.18));
        org.bukkit.util.Vector mv = next.toVector().subtract(cur.toVector());
        float yaw = mv.clone().setY(0).lengthSquared() > 0.0004 ? (float) Math.toDegrees(Math.atan2(-mv.getX(), mv.getZ())) : pl.getYaw();
        float prevYaw = cur.getYaw();
        float dy = ((yaw - prevYaw) % 360 + 540) % 360 - 180;
        next.setYaw(prevYaw + dy * 0.25f);
        next.setPitch(0);
        dragonPos.put(id, next);
        boolean flapNow = tick % 8 == 0;
        int flap = (tick / 8) % 2;
        for (int i = 0; i < parts.size(); i++) {
            var d = parts.get(i);
            d.teleport(next);
            if (flapNow && i >= DRAGON.length && i < DRAGON.length + 2) {
                d.setInterpolationDelay(0);
                d.setInterpolationDuration(8);
                d.setTransformation(wing(i - DRAGON.length, flap == 0 ? 0.75f : -0.35f));
            }
        }
        if (tick % 12 == 0) next.getWorld().spawnParticle(org.bukkit.Particle.DRAGON_BREATH, next.clone().add(0, 0.1, 0), 1, 0.1, 0.05, 0.1, 0.0);
    }

    /** Flügel: Gelenk an der Körperseite, Spannweite 0,85, nach oben/unten geklappt (Winkel in rad). */
    private static org.bukkit.util.Transformation wing(int side, float angle) {
        org.joml.Quaternionf q = new org.joml.Quaternionf();
        org.joml.Vector3f t;
        if (side == 0) { q.rotateZ(angle); t = new org.joml.Vector3f(0.15f * DS, 0.08f * DS, -0.24f * DS); }
        else { q.rotateY((float) Math.PI).rotateZ(angle); t = new org.joml.Vector3f(-0.15f * DS, 0.08f * DS, 0.24f * DS); }
        return new org.bukkit.util.Transformation(t, q, new org.joml.Vector3f(0.85f * DS, 0.025f * DS, 0.48f * DS), new org.joml.Quaternionf());
    }

    private static void prepDisplay(org.bukkit.entity.Display d) {
        d.setPersistent(false);
        d.addScoreboardTag(TAG);
        d.setTeleportDuration(2);
        d.setBrightness(new org.bukkit.entity.Display.Brightness(12, 12));
    }

    private void follow(Player p, Pet pet) {
        if (pet == Pet.DRAGON) {
            if (pets.containsKey(p.getUniqueId())) { Mob old = pets.remove(p.getUniqueId()); if (old.isValid()) old.remove(); }
            followDragon(p);
            return;
        }
        if (dragons.containsKey(p.getUniqueId())) despawn(p.getUniqueId());
        Mob m = pets.get(p.getUniqueId());
        if (m != null && (!m.isValid() || m.getType() != pet.type)) { despawn(p.getUniqueId()); m = null; }
        Location pl = p.getLocation();
        if (m == null) {
            m = spawn(p, pet, behind(pl));
            if (m == null) return;
            pets.put(p.getUniqueId(), m);
            return;
        }
        if (pet.scale > 0) { glide(p, pet, m); return; }
        double d = m.getLocation().distanceSquared(pl);
        if (d > 14 * 14) {
            m.teleport(behind(pl));
        } else if (d > 2.6 * 2.6) {
            m.getPathfinder().moveTo(pl, d > 7 * 7 ? 1.6 : 1.15);
        } else {
            m.getPathfinder().stopPathfinding();
            m.lookAt(p);
        }
        if (m instanceof Axolotl) m.setRemainingAir(m.getMaximumAir());
    }

    /** Mini-Bosse (ohne KI): gleiten seitlich hinter dem Spieler her, fliegende schweben und wippen. */
    private void glide(Player p, Pet pet, Mob m) {
        Location pl = p.getLocation();
        org.bukkit.util.Vector dir = pl.getDirection().setY(0);
        if (dir.lengthSquared() < 1e-6) dir = new org.bukkit.util.Vector(0, 0, 1);
        dir.normalize();
        org.bukkit.util.Vector side = new org.bukkit.util.Vector(-dir.getZ(), 0, dir.getX());
        Location target = pl.clone().add(dir.clone().multiply(-1.8)).add(side.multiply(1.1));
        target.setY(pl.getY() + pet.hover + (pet.hover > 0 ? Math.sin(tick / 9.0) * 0.18 : 0));
        Location cur = m.getLocation();
        if (!cur.getWorld().equals(target.getWorld()) || cur.distanceSquared(target) > 16 * 16) { m.teleport(target); return; }
        double k = 0.16;
        Location next = cur.clone().add(target.toVector().subtract(cur.toVector()).multiply(k));
        org.bukkit.util.Vector mv = next.toVector().subtract(cur.toVector());
        float yaw;
        if (mv.clone().setY(0).lengthSquared() > 0.0004) yaw = (float) Math.toDegrees(Math.atan2(-mv.getX(), mv.getZ()));
        else yaw = (float) Math.toDegrees(Math.atan2(-(pl.getX() - cur.getX()), pl.getZ() - cur.getZ()));
        if (pet == Pet.DRAGON) yaw += 180f;   // Drachenmodell schaut nach hinten
        next.setYaw(yaw);
        next.setPitch(0);
        m.teleport(next);
        m.setRotation(yaw, 0);
    }

    private static Location behind(Location pl) {
        Location l = pl.clone();
        l.add(l.getDirection().setY(0).normalize().multiply(-1.5));
        l.setPitch(0);
        return l;
    }

    private Mob spawn(Player owner, Pet pet, Location at) {
        Entity e = at.getWorld().spawnEntity(at, pet.type, org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason.CUSTOM, en -> {
            en.addScoreboardTag(TAG);
            en.setPersistent(false);
            en.setInvulnerable(true);
            en.setSilent(true);
            en.customName(Text.mm("<gold>" + owner.getName() + "s " + pet.display));
            en.setCustomNameVisible(false);
            if (en instanceof LivingEntity le) {
                le.setCollidable(false);
                le.setRemoveWhenFarAway(false);
                le.setCanPickupItems(false);
            }
            if (en instanceof Ageable a) a.setBaby();
            if (en instanceof Breedable b) b.setAgeLock(true);
            if (en instanceof Fox f) f.setFoxType(Fox.Type.RED);
            if (en instanceof Cat c) c.setCatType(Cat.Type.CALICO);
            if (en instanceof Axolotl ax) ax.setVariant(Axolotl.Variant.LUCY);
            if (en instanceof Panda pa) { pa.setMainGene(Panda.Gene.PLAYFUL); pa.setHiddenGene(Panda.Gene.PLAYFUL); }
            if (en instanceof Parrot pr) pr.setVariant(Parrot.Variant.RED);
            if (en instanceof Allay al) al.setCanDuplicate(false);
            if (pet.scale > 0 && en instanceof LivingEntity le) {
                var a = le.getAttribute(org.bukkit.attribute.Attribute.SCALE);
                if (a != null) a.setBaseValue(pet.scale);
                if (en instanceof Mob mob) mob.setAI(false);
                le.setGravity(pet.hover <= 0);
            }
            if (en instanceof org.bukkit.entity.Wither wi) { wi.setInvulnerableTicks(0); try { wi.getBossBar().setVisible(false); } catch (Throwable ignored) {} }
            if (en instanceof org.bukkit.entity.EnderDragon dr) {
                dr.setPhase(org.bukkit.entity.EnderDragon.Phase.HOVER);
                try { if (dr.getBossBar() != null) dr.getBossBar().setVisible(false); } catch (Throwable ignored) {}
            }
        });
        if (!(e instanceof Mob m)) { e.remove(); return null; }
        try { Bukkit.getMobGoals().removeAllGoals(m); } catch (Throwable ignored) {}
        m.setTarget(null);
        return m;
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (e.getEntity().getScoreboardTags().contains(TAG)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onTarget(EntityTargetEvent e) {
        if (e.getEntity().getScoreboardTags().contains(TAG)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEntityEvent e) {
        Entity en = e.getRightClicked();
        if (!en.getScoreboardTags().contains(TAG)) return;
        e.setCancelled(true);
        en.getWorld().spawnParticle(org.bukkit.Particle.HEART, en.getLocation().add(0, en.getHeight() + 0.3, 0), 3, 0.3, 0.2, 0.3, 0);
        e.getPlayer().playSound(en.getLocation(), Sound.ENTITY_CAT_PURR, 0.7f, 1.3f);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        despawn(e.getPlayer().getUniqueId());
        playback.remove(e.getPlayer().getUniqueId());
    }

    // ------------------------------------------------------------------ Musik abspielen

    private void music(Player p, int songIdx) {
        int[] st = playback.computeIfAbsent(p.getUniqueId(), k -> new int[]{songIdx, 0, 0});
        if (st[0] != songIdx) { st[0] = songIdx; st[1] = 0; st[2] = 0; }
        Song song = songs.get(songIdx);
        if (st[2] == 0) {
            Location l = p.getLocation();
            for (Track t : song.tracks()) {
                int[] notes = t.steps()[st[1] % t.steps().length];
                if (notes == null) continue;
                for (int n : notes) {
                    float pitch = (float) Math.pow(2.0, (n - 12) / 12.0);
                    p.playSound(l, t.sound(), SoundCategory.RECORDS, t.volume(), pitch);
                }
            }
        }
        if (++st[2] >= song.ticksPerStep()) {
            st[2] = 0;
            st[1] = (st[1] + 1) % song.length();
        }
    }

    /** Notenname (z. B. "C#4") → Notenblock-Stufe 0–24 (F#3 … F#5). */
    private static int note(String s) {
        String[] pcs = {"C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"};
        String name = s.substring(0, s.length() - 1);
        int oct = s.charAt(s.length() - 1) - '0';
        int pc = 0;
        for (int i = 0; i < pcs.length; i++) if (pcs[i].equals(name)) pc = i;
        return Math.max(0, Math.min(24, oct * 12 + pc - 42));
    }

    /** Spur aus Text: Schritte durch Leerzeichen, "-" = Pause, Akkorde mit "." (z. B. "C4.E4.G4"). */
    private static int[][] parse(String text) {
        String[] tok = text.trim().split("\\s+");
        int[][] out = new int[tok.length][];
        for (int i = 0; i < tok.length; i++) {
            if (tok[i].equals("-")) continue;
            String[] parts = tok[i].split("\\.");
            out[i] = new int[parts.length];
            for (int j = 0; j < parts.length; j++) out[i][j] = note(parts[j]);
        }
        return out;
    }

    /** Begleitung aus Akkorden: je Takt ein Akkord (Töne aufsteigend), Muster = Indizes in den Akkord, -1 = Pause. */
    private static int[][] accompany(String[][] chords, int[] pattern) {
        int[][] out = new int[chords.length * pattern.length][];
        for (int b = 0; b < chords.length; b++)
            for (int i = 0; i < pattern.length; i++) {
                int k = pattern[i];
                if (k < 0) continue;
                out[b * pattern.length + i] = new int[]{note(chords[b][Math.min(k, chords[b].length - 1)])};
            }
        return out;
    }

    private static int[][] pulse(int bars, int[] pattern) {
        int[][] out = new int[bars * pattern.length][];
        for (int b = 0; b < bars; b++)
            for (int i = 0; i < pattern.length; i++) if (pattern[i] > 0) out[b * pattern.length + i] = new int[]{12};
        return out;
    }

    private void add(String id, String display, String mood, Material icon, int tps, Track... tracks) {
        int len = 0;
        for (Track t : tracks) len = Math.max(len, t.steps().length);
        songs.add(new Song(id, display, mood, icon, tps, List.of(tracks), len));
    }

    private void buildSongs() {
        // C, Am, F, G, C, Em, F, G
        String[] c = {"C4", "E4", "G4", "C5", "E5"}, am = {"A3", "C4", "E4", "A4", "C5"}, f = {"F4", "A4", "C5", "F5"},
                g = {"G3", "B3", "D4", "G4", "B4"}, em = {"E4", "G4", "B4", "E5"}, dm = {"D4", "F4", "A4", "D5"},
                bb = {"A#3", "D4", "F4", "A#4", "D5"}, d = {"D4", "F#4", "A4", "D5", "F#5"};

        // 1) Sternenwalzer – ruhiger Walzer, Harfe + Glocke
        String[][] p1 = {c, am, f, g, c, em, f, g};
        add("sternenwalzer", "Sternenwalzer", "Ruhiger Walzer unter den Sternen", Material.NETHER_STAR, 5,
                new Track(Sound.BLOCK_NOTE_BLOCK_HARP, 0.28f, accompany(p1, new int[]{0, 2, 3, 4, 3, 2})),
                new Track(Sound.BLOCK_NOTE_BLOCK_BASS, 0.35f, accompany(p1, new int[]{0, -1, -1, -1, -1, -1})),
                new Track(Sound.BLOCK_NOTE_BLOCK_BELL, 0.30f, parse(
                        "E5 - D5 - C5 -   C5 - - - A4 -   A4 - C5 - F5 -   D5 - - - B4 -   "
                      + "E5 - G4 - C5 -   B4 - - - G4 -   A4 - C5 - A4 -   D5 - - - - -")));

        // 2) Kupferglocken – verspielt, Glockenspiel + Xylophon
        String[][] p2 = {am, f, c, g, am, f, c, g};
        add("kupferglocken", "Kupferglocken", "Verspieltes Glockenspiel", Material.BELL, 4,
                new Track(Sound.BLOCK_NOTE_BLOCK_XYLOPHONE, 0.22f, accompany(p2, new int[]{0, 1, 2, 1, 3, 2, 1, 2})),
                new Track(Sound.BLOCK_NOTE_BLOCK_BASS, 0.32f, accompany(p2, new int[]{0, -1, -1, -1, 0, -1, -1, -1})),
                new Track(Sound.BLOCK_NOTE_BLOCK_CHIME, 0.30f, parse(
                        "A4 - C5 - E5 - D5 C5   A4 - - - F4 - G4 A4   G4 - E4 - G4 - C5 -   B4 - - - D5 - - -   "
                      + "E5 - D5 - C5 - A4 -   C5 - A4 - F4 - A4 -   G4 - C5 - E5 - D5 -   D5 - B4 - G4 - - -")));

        // 3) Nachtwind – langsam und verträumt, Flöte + Gitarre
        String[][] p3 = {dm, bb, f, c, dm, bb, c, c};
        add("nachtwind", "Nachtwind", "Langsam und verträumt", Material.FEATHER, 6,
                new Track(Sound.BLOCK_NOTE_BLOCK_GUITAR, 0.30f, accompany(p3, new int[]{0, 1, 2, 1, 3, 2, 1, 2})),
                new Track(Sound.BLOCK_NOTE_BLOCK_BASS, 0.30f, accompany(p3, new int[]{0, -1, -1, -1, -1, -1, -1, -1})),
                new Track(Sound.BLOCK_NOTE_BLOCK_FLUTE, 0.32f, parse(
                        "D5 - - - - - C5 -   A#4 - - - A4 - F4 -   A4 - - - - - - -   G4 - - - E4 - - -   "
                      + "F4 - A4 - D5 - - -   D5 - C5 - A#4 - - -   C5 - - - E5 - D5 -   C5 - - - - - - -")));

        // 4) Arena-Groove – treibend, Bass + Schlagzeug + Chiptune
        String[][] p4 = {em, c, g, d, em, c, g, d};
        add("arena-groove", "Arena-Groove", "Treibender Kampf-Beat", Material.NETHERITE_SWORD, 3,
                new Track(Sound.BLOCK_NOTE_BLOCK_BASEDRUM, 0.32f, pulse(8, new int[]{1, 0, 0, 0, 1, 0, 1, 0})),
                new Track(Sound.BLOCK_NOTE_BLOCK_SNARE, 0.22f, pulse(8, new int[]{0, 0, 1, 0, 0, 0, 1, 0})),
                new Track(Sound.BLOCK_NOTE_BLOCK_HAT, 0.14f, pulse(8, new int[]{0, 1, 0, 1, 0, 1, 0, 1})),
                new Track(Sound.BLOCK_NOTE_BLOCK_BASS, 0.38f, accompany(p4, new int[]{0, -1, -1, 0, 0, -1, 0, -1})),
                new Track(Sound.BLOCK_NOTE_BLOCK_BIT, 0.22f, parse(
                        "E4 - G4 - B4 - G4 E4   C5 - - - G4 - E4 -   D5 - B4 - G4 - B4 D5   F#4 - A4 - D5 - - -   "
                      + "B4 - A4 - G4 - E4 -   G4 - E4 - C5 - - -   D5 - D5 - B4 - G4 -   A4 - F#4 - D4 - - -")));

        // 5) Pixelparty – schnelles Chiptune-Arpeggio
        String[][] p5 = {am, f, c, g, am, f, c, g};
        add("pixelparty", "Pixelparty", "Schnelles Chiptune", Material.SLIME_BALL, 3,
                new Track(Sound.BLOCK_NOTE_BLOCK_BIT, 0.18f, accompany(p5, new int[]{0, 1, 2, 3, 2, 1, 0, 1})),
                new Track(Sound.BLOCK_NOTE_BLOCK_BASS, 0.34f, accompany(p5, new int[]{0, -1, 0, -1, 0, -1, 0, -1})),
                new Track(Sound.BLOCK_NOTE_BLOCK_HAT, 0.12f, pulse(8, new int[]{1, 0, 1, 0, 1, 0, 1, 0})),
                new Track(Sound.BLOCK_NOTE_BLOCK_PLING, 0.24f, parse(
                        "A4 - - C5 - - E5 -   F5 - E5 - C5 - A4 -   G4 - - C5 - - E5 -   D5 - - - B4 - G4 -   "
                      + "A4 - - C5 - - E5 -   F5 - E5 - C5 - A4 -   G4 - C5 - E5 - G4 -   B4 - D5 - - - - -")));
    }

    // ------------------------------------------------------------------ Menü

    public void open(Player p) { new ExtrasMenu(p).open(); }

    /** /haustier <name|aus> bzw. /musik <name|aus>. */
    public boolean command(Player p, boolean music, String arg) {
        if (music) {
            if (arg.equalsIgnoreCase("aus")) { setSong(p, -1); return true; }
            for (int i = 0; i < songs.size(); i++) if (songs.get(i).id().equalsIgnoreCase(arg)) { setSong(p, i); return true; }
            return false;
        }
        if (arg.equalsIgnoreCase("aus")) { setPet(p, null); return true; }
        Pet pet = Pet.byId(arg);
        if (pet == null || !unlocked(p, pet)) return false;
        setPet(p, pet);
        return true;
    }

    private final class ExtrasMenu extends Menu {
        private static final int[] PET_SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23};
        private static final int NO_PET = 25;
        private static final int[] SONG_SLOTS = {38, 39, 40, 41, 42};
        private static final int MUSIC_OFF = 37;

        ExtrasMenu(Player viewer) { super(viewer, 6, Text.mm("<dark_gray>Haustier & Lobby-Musik")); }

        @Override
        public void render() {
            inventory.clear();
            for (int s = 0; s < 54; s++) inventory.setItem(s, Items.filler(Material.BLACK_STAINED_GLASS_PANE));
            int w = wins(viewer);
            Pet cur = petOf(viewer);
            inventory.setItem(4, Items.of(Material.LEAD).name("<gold><bold>Haustiere").lore("<gray>Dein Begleiter folgt dir in der Lobby.")
                    .lore("<gray>Neue Haustiere schaltest du mit Matchsiegen frei.").lore("<gray>Deine Siege: <gold>" + w).hideAll().build());
            Pet[] all = Pet.values();
            for (int i = 0; i < all.length && i < PET_SLOTS.length; i++) {
                Pet pet = all[i];
                boolean ok = unlocked(viewer, pet);
                Items it = Items.of(ok ? pet.icon : Material.GRAY_DYE).name((pet == cur ? "<green><bold>" : ok ? "<yellow>" : "<dark_gray>") + pet.display);
                if (pet == cur) it.lore("<green>✔ Aktiv");
                else if (ok) it.lore("<yellow>Klick: auswählen");
                else it.lore("<red>Gesperrt").lore("<gray>Freischalten: <gold>" + pet.wins + " Siege <gray>(" + w + "/" + pet.wins + ")");
                if (pet == cur) it.glow(true);
                inventory.setItem(PET_SLOTS[i], it.hideAll().build());
            }
            inventory.setItem(NO_PET, Items.of(Material.BARRIER).name(cur == null ? "<green><bold>Kein Haustier" : "<gray>Kein Haustier")
                    .lore(cur == null ? "<green>✔ Aktiv" : "<yellow>Klick: Haustier wegschicken").build());
            int song = songOf(viewer);
            inventory.setItem(31, Items.of(Material.JUKEBOX).name("<aqua><bold>Lobby-Musik").lore("<gray>Läuft nur in der Lobby.")
                    .lore("<gray>Lautstärke: Optionen → Musik & Geräusche → <white>Musikblöcke").build());
            inventory.setItem(MUSIC_OFF, Items.of(Material.NOTE_BLOCK).name(song < 0 ? "<green><bold>Musik aus" : "<gray>Musik aus")
                    .lore(song < 0 ? "<green>✔ Aktiv" : "<yellow>Klick: Musik ausschalten").build());
            for (int i = 0; i < songs.size() && i < SONG_SLOTS.length; i++) {
                Song s = songs.get(i);
                Items it = Items.of(s.icon()).name((i == song ? "<green><bold>♪ " : "<yellow>♪ ") + s.display()).lore("<gray>" + s.mood())
                        .lore(i == song ? "<green>✔ Läuft" : "<yellow>Klick: abspielen");
                if (i == song) it.glow(true);
                inventory.setItem(SONG_SLOTS[i], it.hideAll().build());
            }
            inventory.setItem(49, Items.of(Material.BARRIER).name("<red>Schließen").build());
        }

        @Override
        public void click(int slot, ClickType type) {
            if (slot == 49) { viewer.closeInventory(); return; }
            if (slot == NO_PET) { setPet(viewer, null); render(); return; }
            if (slot == MUSIC_OFF) { setSong(viewer, -1); render(); return; }
            Pet[] all = Pet.values();
            for (int i = 0; i < all.length && i < PET_SLOTS.length; i++) {
                if (PET_SLOTS[i] != slot) continue;
                if (!unlocked(viewer, all[i])) {
                    viewer.playSound(viewer.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.7f, 1f);
                    return;
                }
                setPet(viewer, all[i]);
                viewer.playSound(viewer.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.4f);
                render();
                return;
            }
            for (int i = 0; i < SONG_SLOTS.length && i < songs.size(); i++) {
                if (SONG_SLOTS[i] != slot) continue;
                setSong(viewer, i);
                render();
                return;
            }
        }
    }
}
