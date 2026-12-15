package de.marc.arena.mutation.cards;

import de.marc.arena.api.DamageInfo;
import de.marc.arena.api.MutationRegistry;
import de.marc.arena.api.StatType;
import de.marc.arena.mutation.core.ActiveMutation;
import de.marc.arena.mutation.core.ArenaMutation;
import de.marc.arena.mutation.core.Checks;
import de.marc.arena.mutation.core.Fx;
import de.marc.arena.mutation.core.Missile;
import de.marc.arena.mutation.core.Motion;
import de.marc.arena.mutation.core.StatMutation;
import de.marc.arena.mutation.core.Summons;
import de.marc.arena.mutation.core.Targeting;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.entity.IronGolem;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static de.marc.arena.api.Rarity.MYTHIC;

/** Mythisch: absurd und kampfentscheidend – immer mit Nachteil oder Bedingung. */
public final class MythicCards {

    private MythicCards() {}

    public static void register(MutationRegistry r) {
        r.register(() -> new StatMutation("riese", "Riese", MYTHIC, Material.IRON_GOLEM_SPAWN_EGG,
                "<gray>Du wirst <gold>doppelt so groß</gold>: +16 Max. Leben, +40 % Nahkampfschaden, kein Rückstoß. <red>Nachteil:</red> −15 % Tempo, kein Ausweichen, riesige Trefferfläche.", "kampf", "verteidigung", "chaos")
                .with(StatType.SIZE, 1.0).with(StatType.MAX_HEALTH, 16).with(StatType.MELEE_DAMAGE, 0.40)
                .with(StatType.KNOCKBACK_RESIST, 1.0).with(StatType.MOVE_SPEED, -0.15).with(StatType.DODGE_CHANCE, -1.0));
        r.register(() -> new StatMutation("alles-oder-nichts", "Alles oder Nichts", MYTHIC, Material.END_CRYSTAL,
                "<gray>Du verursachst <red>doppelten Schaden</red>. <red>Nachteil:</red> −10 Max. Leben.", "kampf")
                .with(StatType.DAMAGE, 1.0).with(StatType.MAX_HEALTH, -10));
        r.register(Mondgravitation::new);
        r.register(Blutmond::new);
        r.register(Seuchentraeger::new);
        r.register(Doppelgaenger::new);
        r.register(Zeitherrscher::new);
        r.register(Maertyrer::new);
        // aktiv
        r.register(Gottmodus::new);
        r.register(Kaefigkampf::new);
        r.register(Zeitstillstand::new);
        r.register(Apokalypse::new);
        r.register(Chaoswuerfel::new);
        r.register(SchwarzesLoch::new);
        r.register(Drachenschwingen::new);
    }

    // =====================================================================================
    // Passiv
    // =====================================================================================

    static final class Mondgravitation extends ArenaMutation {
        Mondgravitation() {
            super("mondgravitation", "Mondgravitation", MYTHIC, Material.END_STONE,
                    "<gray>In deinen Kämpfen haben <light_purple>alle Spieler</light_purple> 60 % weniger Schwerkraft. Du erhältst +60 % Rückstoß und keinen Fallschaden. <red>Nachteil:</red> Du schwebst genauso.", "chaos", "kontrolle", "bewegung");
        }
        @Override public void onAcquire() { stat(StatType.ATTACK_KNOCKBACK, 0.6); refresh(); }
        @Override public void onRoundStart() {
            whenCombat(() -> {
                tempAttribute(owner, Attribute.GRAVITY, -0.6, AttributeModifier.Operation.ADD_SCALAR, 0);
                tempAttribute(owner, Attribute.FALL_DAMAGE_MULTIPLIER, -1, AttributeModifier.Operation.ADD_SCALAR, 0);
                for (LivingEntity p : enemies()) tempAttribute(p, Attribute.GRAVITY, -0.6, AttributeModifier.Operation.ADD_SCALAR, 0);
                for (Player p : allies()) tempAttribute(p, Attribute.GRAVITY, -0.6, AttributeModifier.Operation.ADD_SCALAR, 0);
                Fx.sound(loc(), Sound.BLOCK_END_PORTAL_SPAWN, 0.6f, 1.6f);
                for (LivingEntity p : enemies()) tell(p, "<light_purple>Mondgravitation! (" + owner.getName() + ")");
            });
        }
        @Override public void onTick(int tick) {
            if (tick % 20 == 0) Fx.particle(loc().add(0, 0.2, 0), Particle.END_ROD, 3, 0.6, 0.01);
        }
    }

    static final class Blutmond extends ArenaMutation {
        Blutmond() {
            super("blutmond", "Blutmond", MYTHIC, Material.RED_CANDLE,
                    "<gray><red>+40 %</red> Lebensraub und +15 % Schaden. <red>Nachteil:</red> Im Kampf verlierst du 0,5 Leben pro Sekunde (nie unter 1).", "heilung", "kampf");
        }
        @Override public void onAcquire() { stat(StatType.LIFESTEAL, 0.40); stat(StatType.DAMAGE, 0.15); }
        @Override public void onTick(int tick) {
            if (tick < 60 || tick % 20 != 0) return;
            if (owner.getHealth() > 1.5) owner.setHealth(Math.max(1, owner.getHealth() - 0.5));
            Fx.dust(Fx.center(owner), Color.fromRGB(0x7A0000), 1f, 4, 0.3);
        }
    }

    static final class Seuchentraeger extends ArenaMutation {
        private final Map<UUID, LivingEntity> infected = new HashMap<>();
        Seuchentraeger() {
            super("seuchentraeger", "Seuchenträger", MYTHIC, Material.ROTTEN_FLESH,
                    "<gray>Deine Treffer <dark_green>infizieren</dark_green>: Infizierte verlieren 1 Leben pro Sekunde, können nicht geheilt werden und stecken Gegner in 3 Blöcken an – bis sie dich treffen. <red>Nachteil:</red> −4 Max. Leben.", "kampf", "kontrolle", "chaos");
        }
        @Override public void onAcquire() { stat(StatType.MAX_HEALTH, -4); refresh(); }
        @Override public void onRoundStart() { infected.clear(); }
        @Override public void onAttack(DamageInfo info) {
            LivingEntity v = info.victim();
            if (ctx.isEnemyTarget(owner, v) && !infected.containsKey(v.getUniqueId())) {
                infected.put(v.getUniqueId(), v);
                tell(v, "<dark_green>Du bist infiziert! Triff " + owner.getName() + ", um dich zu heilen.");
                Fx.sound(v.getLocation(), Sound.ENTITY_ZOMBIE_VILLAGER_CURE, 0.6f, 1.6f);
            }
        }
        @Override public void onDamaged(DamageInfo info) {
            Player a = info.attacker();
            if (a != null && infected.remove(a.getUniqueId()) != null) ctx.actionBar(a, "<green>Infektion abgeschüttelt!");
        }
        @Override public void onTick(int tick) {
            if (infected.isEmpty()) return;
            List<LivingEntity> foes = enemies();
            infected.values().removeIf(p -> !foes.contains(p));
            Set<LivingEntity> spread = new HashSet<>();
            for (LivingEntity p : infected.values()) {
                Fx.dust(Fx.center(p), Color.fromRGB(0x3F6E1F), 1.2f, 4, 0.35);
                if (p instanceof Player pl) ctx.blockHealing(pl, 10);
                if (tick % 20 == 0) hurtTrue(p, 1);
                for (LivingEntity o : Targeting.inRadius(foes, p.getLocation(), 3)) if (!infected.containsKey(o.getUniqueId())) spread.add(o);
            }
            for (LivingEntity o : spread) {
                infected.put(o.getUniqueId(), o);
                tell(o, "<dark_green>Du wurdest angesteckt!");
            }
        }
    }

    static final class Doppelgaenger extends ArenaMutation {
        Doppelgaenger() {
            super("doppelgaenger", "Doppelgänger", MYTHIC, Material.PLAYER_HEAD,
                    "<gray>Zu jedem Rundenbeginn kämpft ein <white>Klon</white> mit deiner Ausrüstung an deiner Seite (20 Leben, 5 Schaden). <red>Nachteil:</red> −4 Max. Leben (geteilte Seele).", "beschwoerung", "chaos");
        }
        @Override public void onAcquire() { stat(StatType.MAX_HEALTH, -4); refresh(); }
        @Override public void onRoundStart() {
            whenCombat(() -> {
                Location at = Targeting.blinkTarget(owner, 1.5);
                Summons.clone(ctx, owner, at, 20, 5, 0);
                Fx.particle(at.clone().add(0, 1, 0), Particle.WITCH, 40, 0.5, 0.1);
                Fx.sound(at, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 1f, 0.8f);
            });
        }
    }

    static final class Zeitherrscher extends ArenaMutation {
        Zeitherrscher() {
            super("zeitherrscher", "Zeitherrscher", MYTHIC, Material.CLOCK,
                    "<gray><aqua>+60 %</aqua> Abklingzeit-Verkürzung (Maximum) und alle Fähigkeiten sind zu Rundenbeginn bereit. <red>Nachteil:</red> −20 % Schaden mit Waffen und Projektilen.", "kampf");
        }
        @Override public void onAcquire() { stat(StatType.COOLDOWN_REDUCTION, 0.60); }
        @Override public void onRoundStart() { ctx.resetCooldown(owner, null); }
        @Override public void onAttack(DamageInfo info) { if (!info.isSummon()) info.multiplyDamage(0.8); }
    }

    static final class Maertyrer extends ArenaMutation {
        private Location last;
        Maertyrer() {
            super("maertyrer", "Märtyrer", MYTHIC, Material.TNT_MINECART,
                    "<gray>Wenn du fällst, explodierst du gewaltig: <red>10</red> Schaden (Radius 6), und dein Verbündeter wird voll geheilt. <red>Nachteil:</red> −4 Max. Leben.", "kampf", "team");
        }
        @Override public void onAcquire() { stat(StatType.MAX_HEALTH, -4); refresh(); }
        @Override public void onTick(int tick) { last = loc(); }
        @Override public void onDeath(Player killer) {
            Location c = last != null ? last.clone().add(0, 1, 0) : loc().add(0, 1, 0);
            Fx.particle(c, Particle.EXPLOSION_EMITTER, 3, 1, 0);
            Fx.particle(c, Particle.FLAME, 150, 3, 0.2);
            Fx.sound(c, Sound.ENTITY_GENERIC_EXPLODE, 2f, 0.5f);
            Fx.sound(c, Sound.ENTITY_WITHER_DEATH, 0.6f, 1.4f);
            List<LivingEntity> foes = ctx.enemyTargets(owner);
            if (foes.isEmpty()) { // Fallback, falls der Kern Tote keiner Arena mehr zuordnet
                foes = new java.util.ArrayList<>();
                for (org.bukkit.entity.Entity e : c.getWorld().getNearbyEntities(c, 6, 6, 6))
                    if (e instanceof LivingEntity le && e != owner && ctx.isEnemyTarget(owner, e) && inFight(le)) foes.add(le);
            }
            for (LivingEntity p : Targeting.inRadius(foes, c, 6)) {
                ArenaMutation.deal(ctx, owner, p, 10, false, name());
                Motion.knockAway(p, c, 1.6, 0.8);
            }
            for (Player a : ctx.allies(owner)) {
                ctx.heal(a, Fx.maxHealth(a));
                Fx.particle(a.getLocation().add(0, 1, 0), Particle.TOTEM_OF_UNDYING, 40, 0.5, 0.3);
            }
        }
    }

    // =====================================================================================
    // Aktiv
    // =====================================================================================

    static final class Gottmodus extends ActiveMutation {
        private long until;
        Gottmodus() {
            super("gottmodus", "Gottmodus", MYTHIC, Material.TOTEM_OF_UNDYING,
                    "<gray><gold>5 s unverwundbar</gold> mit +30 % Schaden. <red>Nachteil:</red> Danach 5 s lang 30 % langsamer und keine Heilung.", 60, "verteidigung", "kampf");
        }
        @Override public void onRoundStart() { until = 0; }
        @Override protected boolean activate() {
            until = System.currentTimeMillis() + 5000;
            buff(StatType.DAMAGE, 0.3, 100);
            Fx.sound(loc(), Sound.BLOCK_BEACON_ACTIVATE, 1.5f, 1.5f);
            Fx.sound(loc(), Sound.ITEM_TOTEM_USE, 0.8f, 1.5f);
            owner.getWorld().strikeLightningEffect(loc());
            repeat(0, 2, 50, i -> {
                Fx.ring(loc().add(0, 2.3, 0), 0.4, 10, l -> Fx.dust(l, Color.fromRGB(0xFFD700), 1f, 1, 0));
                Fx.particle(Fx.center(owner), Particle.END_ROD, 2, 0.5, 0.02);
            });
            later(100, () -> {
                if (!fighting()) return;
                buff("after", StatType.MOVE_SPEED, -0.3, 100);
                ctx.blockHealing(owner, 100);
                Fx.sound(loc(), Sound.BLOCK_BEACON_DEACTIVATE, 1f, 0.8f);
                bar("<gray>Die göttliche Kraft schwindet …");
            });
            return true;
        }
        @Override public void onDamaged(DamageInfo info) {
            if (System.currentTimeMillis() < until) {
                info.setCancelled(true);
                Fx.particle(Fx.center(owner), Particle.ENCHANTED_HIT, 6, 0.4, 0.1);
            }
        }
    }

    static final class Kaefigkampf extends ActiveMutation {
        private long until;
        private Location center;
        Kaefigkampf() {
            super("kaefigkampf", "Käfigkampf", MYTHIC, Material.POLISHED_BLACKSTONE_BRICKS,
                    "<gray>Reißt für 8 s eine <dark_gray>Steinmauer</dark_gray> (Radius 7, 4 hoch) um dich aus dem Boden. Im Käfig verursachst du +20 % Schaden. <red>Bedingung:</red> Gegner in 7 Blöcken.", 60, "kontrolle", "chaos");
        }
        @Override protected boolean activate() {
            if (Targeting.inRadius(enemies(), loc(), 7).isEmpty()) return noTarget();
            Location c = loc().getBlock().getLocation().add(0.5, 0, 0.5);
            center = c;
            until = System.currentTimeMillis() + 8000;
            Fx.sound(c, Sound.ENTITY_WARDEN_EMERGE, 1.5f, 0.8f);
            Fx.sound(c, Sound.BLOCK_DEEPSLATE_BRICKS_PLACE, 1.5f, 0.5f);
            Set<Block> done = new HashSet<>();
            for (int y = -1; y <= 4; y++) {
                int yy = y;
                later(1 + (y + 1) * 2L, () -> {
                    for (int i = 0; i < 90; i++) {
                        double a = Math.PI * 2 * i / 90;
                        Block b = c.clone().add(Math.cos(a) * 7, yy, Math.sin(a) * 7).getBlock();
                        if (!done.add(b)) continue;
                        Material m = yy == 4 ? Material.POLISHED_BLACKSTONE_BRICK_WALL : (i % 9 == 0 ? Material.GILDED_BLACKSTONE : Material.POLISHED_BLACKSTONE_BRICKS);
                        if (placeTemp(b, m, 160 - (yy + 1) * 2L) && yy == 0 && i % 6 == 0)
                            Fx.blockDust(b.getLocation().add(0.5, 0.5, 0.5), Material.POLISHED_BLACKSTONE_BRICKS, 6, 0.4);
                    }
                });
            }
            repeat(10, 10, 15, true, i -> Fx.ring(c.clone().add(0, 0.2, 0), 6.6, 50, l -> Fx.particle(l, Particle.SOUL_FIRE_FLAME, 1, 0, 0.01)));
            later(160, () -> Fx.sound(c, Sound.BLOCK_DEEPSLATE_BRICKS_BREAK, 1.5f, 0.6f));
            return true;
        }
        @Override public void onAttack(DamageInfo info) {
            if (center != null && System.currentTimeMillis() < until && center.getWorld() == loc().getWorld()
                    && Targeting.flatDistance(loc(), center) < 7) info.multiplyDamage(1.2);
        }
    }

    static final class Zeitstillstand extends ActiveMutation {
        private final Set<UUID> frozen = new HashSet<>();
        private long until;
        Zeitstillstand() {
            super("zeitstillstand", "Zeitstillstand", MYTHIC, Material.LIGHT_GRAY_STAINED_GLASS,
                    "<gray><white>Hält die Zeit an:</white> Alle Gegner in 12 Blöcken sind 3 s eingefroren und richten keinen Schaden an. <red>Bedingung:</red> mind. ein Gegner in Reichweite.", 60, "kontrolle");
        }
        @Override protected boolean activate() {
            List<LivingEntity> hit = Targeting.inRadius(enemies(), loc(), 12);
            if (hit.isEmpty()) return noTarget();
            frozen.clear();
            until = System.currentTimeMillis() + 3000;
            Fx.sound(loc(), Sound.BLOCK_BELL_USE, 2f, 0.5f);
            Fx.sound(loc(), Sound.BLOCK_BEACON_DEACTIVATE, 1.5f, 0.5f);
            Fx.sphere(loc().add(0, 1, 0), 12, 200, l -> Fx.dust(l, Color.fromRGB(0xDDDDDD), 1.2f, 1, 0));
            for (LivingEntity p : hit) {
                frozen.add(p.getUniqueId());
                freeze(p, 60);
                Fx.potion(p, PotionEffectType.WEAKNESS, 60, 9);
                Fx.potion(p, PotionEffectType.MINING_FATIGUE, 60, 4);
                tell(p, "<gray>Die Zeit steht still …");
            }
            repeat(0, 4, 15, true, i -> {
                for (LivingEntity p : hit) if (Checks.alive(p)) Fx.particle(Fx.center(p), Particle.WHITE_ASH, 6, 0.4, 0);
            });
            return true;
        }
        @Override public void onDamaged(DamageInfo info) {
            Player a = info.attacker();
            if (a != null && System.currentTimeMillis() < until && frozen.contains(a.getUniqueId())) info.setCancelled(true);
        }
    }

    static final class Apokalypse extends ActiveMutation {
        Apokalypse() {
            super("apokalypse", "Apokalypse", MYTHIC, Material.FIRE_CORAL_BLOCK,
                    "<gray>6 s lang stürzt jede Sekunde ein Meteor auf jeden Gegner in 25 Blöcken (Warnung 0,75 s): je <red>4</red> Schaden, Radius 2,5. <red>Bedingung:</red> Gegner in Reichweite.", 60, "kampf", "chaos");
        }
        @Override protected boolean activate() {
            if (Targeting.inRadius(enemies(), loc(), 25).isEmpty()) return noTarget();
            Fx.sound(loc(), Sound.ENTITY_WITHER_SPAWN, 1f, 0.7f);
            repeat(0, 20, 6, true, i -> {
                for (LivingEntity p : Targeting.inRadius(enemies(), loc(), 25)) {
                    Location target = Targeting.groundBelow(p.getLocation(), 8);
                    Fx.ring(target.clone().add(0, 0.1, 0), 2.5, 24, l -> Fx.dust(l, Color.fromRGB(0xFF3300), 1.2f, 1, 0));
                    Location start = target.clone().add(ctx.random().nextDouble() * 6 - 3, 18, ctx.random().nextDouble() * 6 - 3);
                    Vector v = target.toVector().subtract(start.toVector()).multiply(1.0 / 15);
                    Missile.of(ctx, owner, start, v).life(16).radius(0.1).passBlocks().item(Material.MAGMA_BLOCK, 1.2f)
                            .trail(l -> Fx.particle(l, Particle.FLAME, 6, 0.3, 0.03))
                            .onEnd(c -> {
                                Fx.particle(c, Particle.EXPLOSION, 3, 0.6, 0);
                                Fx.particle(c, Particle.LAVA, 10, 1, 0);
                                Fx.sound(c, Sound.ENTITY_GENERIC_EXPLODE, 1f, 1.1f);
                                for (LivingEntity e : Targeting.inRadius(enemies(), c, 2.5)) {
                                    hurt(e, 4);
                                    e.setFireTicks(Math.max(e.getFireTicks(), 40));
                                }
                            }).launch();
                }
            });
            return true;
        }
    }

    static final class Chaoswuerfel extends ActiveMutation {
        Chaoswuerfel() {
            super("chaoswuerfel", "Chaoswürfel", MYTHIC, Material.TARGET,
                    "<gray>Würfle! Zufällig: Gegner fliegen 12 Blöcke hoch · volle Heilung · Gegner blind und benommen · <gold>+250 Gold</gold> · 2 Eisengolems · <red>Pech:</red> du schrumpfst und machst −30 % Schaden.", 40, "chaos");
        }
        @Override protected boolean activate() {
            int roll = ctx.random().nextInt(6);
            Fx.sound(loc(), Sound.BLOCK_NOTE_BLOCK_CHIME, 1f, 0.5f + roll * 0.25f);
            Fx.particle(loc().add(0, 2.2, 0), Particle.FIREWORK, 30, 0.3, 0.1);
            List<LivingEntity> near = Targeting.inRadius(enemies(), loc(), 15);
            switch (roll) {
                case 0 -> {
                    bar("<light_purple>⚄ 1 – Abflug!");
                    for (LivingEntity p : near) { Motion.launchUp(p, Motion.upFor(12)); Fx.particle(p.getLocation(), Particle.GUST_EMITTER_SMALL, 1, 0, 0); }
                    Fx.sound(loc(), Sound.ENTITY_WIND_CHARGE_WIND_BURST, 1.5f, 0.6f);
                }
                case 1 -> {
                    bar("<green>⚄ 2 – Volle Heilung!");
                    heal(maxHealth());
                    Fx.particle(loc().add(0, 1, 0), Particle.HEART, 10, 0.6, 0);
                }
                case 2 -> {
                    bar("<dark_gray>⚄ 3 – Finsternis!");
                    for (LivingEntity p : near) {
                        Fx.potion(p, PotionEffectType.BLINDNESS, 80, 0);
                        Fx.potion(p, PotionEffectType.NAUSEA, 120, 0);
                    }
                }
                case 3 -> {
                    bar("<gold>⚄ 4 – Goldregen! +250 Gold");
                    ctx.addGold(owner, 250, name(), false);
                    Fx.item(loc().add(0, 2.5, 0), Material.GOLD_INGOT, 40, 0.8, 0.15);
                    Fx.sound(loc(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);
                }
                case 4 -> {
                    bar("<white>⚄ 5 – Eiserne Freunde!");
                    for (int i = 0; i < 2; i++) Summons.spawn(ctx, owner, Targeting.blinkTarget(owner, 2), IronGolem.class, "Chaosgolem", 30, 5, 200, x -> x.setPlayerCreated(true));
                }
                default -> {
                    bar("<red>⚄ 6 – Pech gehabt!");
                    buff(StatType.SIZE, -0.4, 120);
                    buff(StatType.DAMAGE, -0.3, 120);
                    buff(StatType.MOVE_SPEED, 0.3, 120);
                    Fx.sound(loc(), Sound.ENTITY_VILLAGER_NO, 1f, 1.4f);
                }
            }
            return true;
        }
    }

    static final class SchwarzesLoch extends ActiveMutation {
        SchwarzesLoch() {
            super("schwarzes-loch", "Schwarzes Loch", MYTHIC, Material.BLACK_CONCRETE,
                    "<gray>Öffnet am Zielort (25 Blöcke) 4 s eine Singularität, die <light_purple>alle Spieler</light_purple> im Radius 10 anzieht. Gegner im Kern erleiden <red>2</red> wahren Schaden pro 0,5 s, am Ende explodiert sie (<red>6</red> Schaden, Radius 4). <red>Nachteil:</red> zieht auch dich und Verbündete an.", 60, "kontrolle", "chaos");
        }
        @Override protected boolean activate() {
            Location target = Targeting.lookedGround(owner, 25);
            if (target == null) return fail("Kein Zielort!");
            Location c = target.add(0, 1.5, 0);
            Fx.sound(c, Sound.BLOCK_END_PORTAL_SPAWN, 1f, 0.5f);
            repeat(0, 2, 40, true, i -> {
                Fx.sphere(c, 0.8, 30, l -> Fx.dust(l, Color.BLACK, 1.8f, 1, 0));
                for (int k = 0; k < 3; k++) {
                    double a = ctx.random().nextDouble() * Math.PI * 2, r = 4 + ctx.random().nextDouble() * 6;
                    Location from = c.clone().add(Math.cos(a) * r, ctx.random().nextDouble() * 3 - 1, Math.sin(a) * r);
                    Vector to = c.toVector().subtract(from.toVector()).normalize();
                    c.getWorld().spawnParticle(Particle.REVERSE_PORTAL, from, 0, to.getX(), to.getY(), to.getZ(), 0.8);
                }
                if (i % 10 == 0) Fx.sound(c, Sound.BLOCK_RESPAWN_ANCHOR_AMBIENT, 1.5f, 0.5f);
                List<LivingEntity> pulled = new java.util.ArrayList<>(Targeting.inRadius(enemies(), c, 10));
                pulled.addAll(Targeting.inRadius(allies(), c, 10));
                if (fighting() && loc().distanceSquared(c) < 100) pulled.add(owner);
                for (LivingEntity p : pulled) Motion.suck(p, c, 0.18);
                if (i % 10 == 0) for (LivingEntity p : Targeting.inRadius(enemies(), c, 2)) hurtTrue(p, 2);
                if (i == 39) {
                    Fx.particle(c, Particle.EXPLOSION_EMITTER, 2, 0.5, 0);
                    Fx.particle(c, Particle.REVERSE_PORTAL, 200, 1, 0.8);
                    Fx.sound(c, Sound.ENTITY_GENERIC_EXPLODE, 2f, 0.6f);
                    for (LivingEntity p : Targeting.inRadius(enemies(), c, 4)) {
                        hurt(p, 6);
                        Motion.knockAway(p, c, 1.4, 0.6);
                    }
                }
            });
            return true;
        }
    }

    static final class Drachenschwingen extends ActiveMutation {
        private boolean flying;
        private boolean hadFlight;
        Drachenschwingen() {
            super("drachenschwingen", "Drachenschwingen", MYTHIC, Material.DRAGON_EGG,
                    "<gray>8 s lang kannst du <gold>fliegen</gold> und spuckst jede Sekunde Feuer auf den nächsten Gegner (20 Blöcke): <red>3</red> Schaden + Brand. Danach gleitest du sanft zu Boden.", 60, "bewegung", "fernkampf");
        }
        @Override protected boolean activate() {
            hadFlight = owner.getAllowFlight();
            flying = true;
            owner.setAllowFlight(true);
            owner.setVelocity(new Vector(0, 0.8, 0));
            later(3, () -> { if (flying) owner.setFlying(true); });
            Fx.sound(loc(), Sound.ENTITY_ENDER_DRAGON_FLAP, 1.5f, 0.8f);
            Fx.sound(loc(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.8f, 1.4f);
            repeat(0, 5, 32, i -> {
                owner.getWorld().spawnParticle(Particle.DRAGON_BREATH, loc().add(0, 1, 0), 3, 0.3, 0.2, 0.3, 0.01, 1.0f);
                Location back = loc().add(0, 1.2, 0).subtract(loc().getDirection().setY(0).normalize().multiply(0.4));
                Vector side = loc().getDirection().setY(0).normalize().rotateAroundY(Math.PI / 2);
                for (double s = 0.3; s <= 1.5; s += 0.3) {
                    Fx.dust(back.clone().add(side.clone().multiply(s)).add(0, s * 0.3, 0), Color.fromRGB(0x2B0A3D), 1f, 1, 0);
                    Fx.dust(back.clone().add(side.clone().multiply(-s)).add(0, s * 0.3, 0), Color.fromRGB(0x2B0A3D), 1f, 1, 0);
                }
                if (i % 4 == 0) {
                    if (i % 8 == 0) Fx.sound(loc(), Sound.ENTITY_ENDER_DRAGON_FLAP, 0.8f, 1f);
                    LivingEntity t = nearest(20);
                    if (t != null) {
                        Vector v = Fx.center(t).toVector().subtract(eye().toVector()).normalize().multiply(1.4);
                        Missile.of(ctx, owner, eye(), v).life(25).radius(0.6).homing(t, 0.12).item(Material.FIRE_CHARGE, 0.6f)
                                .trail(l -> Fx.particle(l, Particle.FLAME, 3, 0.1, 0.01))
                                .onHit((l, p) -> {
                                    Fx.particle(l, Particle.FLAME, 20, 0.4, 0.05);
                                    if (p != null) { hurt(p, 3); p.setFireTicks(Math.max(p.getFireTicks(), 60)); }
                                }).launch();
                    }
                }
            });
            later(160, this::land);
            return true;
        }
        private void land() {
            if (!flying) return;
            flying = false;
            owner.setFlying(false);
            owner.setAllowFlight(hadFlight);
            owner.setFallDistance(0);
            if (fighting()) Fx.potion(owner, PotionEffectType.SLOW_FALLING, 100, 0);
        }
        @Override protected void roundEnd(boolean won) { land(); }
    }
}
