package de.marc.arena.game.mutation;

import de.marc.arena.api.Mutation;
import de.marc.arena.api.MutationKind;
import de.marc.arena.api.StatType;
import de.marc.arena.game.Keys;
import de.marc.arena.game.match.ArenaPlayer;
import de.marc.arena.game.match.Match;
import de.marc.arena.game.util.Items;
import de.marc.arena.game.util.Text;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.UseCooldown;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.ArrayList;
import java.util.List;

/** Fähigkeits-Items aktiver Mutationen: Bau, Vergabe, Aktivierung und Abklingzeiten. */
public final class AbilityService {

    private final Match match;

    public AbilityService(Match match) { this.match = match; }

    /** Baut das Fähigkeits-Item einer aktiven Mutation. */
    public static ItemStack buildItem(Mutation m) {
        String c = Text.color(m.rarity());
        Items b = Items.of(m.icon())
                .name(c + "<bold>" + m.name() + "</bold> <gray>(Rechtsklick)")
                .lore(Text.stars(m.rarity()) + " " + c + m.rarity().displayName())
                .blank()
                .lore(Text.wrap(m.description(), 36, NamedTextColor.GRAY))
                .blank()
                .lore("<yellow>⚡ Aktive Fähigkeit <dark_gray>· <gray>Abklingzeit <white>" + m.cooldownSeconds() + " s")
                .glow(true)
                .hideAll()
                .tag(Keys.ABILITY, m.id())
                .meta(meta -> meta.setMaxStackSize(1));
        ItemStack item = b.build();
        try {
            item.setData(DataComponentTypes.USE_COOLDOWN,
                    UseCooldown.useCooldown(Math.max(1, m.cooldownSeconds())).cooldownGroup(Keys.abilityCooldownGroup(m.id())).build());
        } catch (Throwable ignored) {
            // Ohne Komponente funktioniert es trotzdem, nur die Hotbar-Anzeige fällt ggf. weg.
        }
        return item;
    }

    public static boolean isAbilityItem(ItemStack item) { return Items.tag(item, Keys.ABILITY) != null; }

    /** Legt die Fähigkeits-Items in die Hotbar (Slots von rechts: 8, 7, 6 ...). */
    public void giveItems(ArenaPlayer ap, Player player) {
        PlayerInventory inv = player.getInventory();
        // vorhandene Fähigkeits-Items entfernen
        for (int i = 0; i < inv.getSize(); i++) {
            if (isAbilityItem(inv.getItem(i))) inv.setItem(i, null);
        }
        int slot = 8;
        for (Mutation m : ap.mutations()) {
            if (m.kind() != MutationKind.ACTIVE) continue;
            ItemStack item = buildItem(m);
            if (slot >= 0) {
                ItemStack existing = inv.getItem(slot);
                inv.setItem(slot, item);
                if (existing != null && !existing.getType().isAir()) relocate(inv, existing);
                slot--;
            } else {
                relocate(inv, item);
            }
            applyVisual(ap, player, m);
        }
    }

    private static void relocate(PlayerInventory inv, ItemStack item) {
        for (int i = 9; i < 36; i++) {
            ItemStack s = inv.getItem(i);
            if (s == null || s.getType().isAir()) { inv.setItem(i, item); return; }
        }
        inv.addItem(item);
    }

    public Mutation find(ArenaPlayer ap, String id) {
        for (Mutation m : ap.mutations()) if (m.id().equals(id)) return m;
        return null;
    }

    /** Rechtsklick auf ein Fähigkeits-Item. */
    public void activate(ArenaPlayer ap, Player player, String id) {
        Mutation m = find(ap, id);
        if (m == null || m.kind() != MutationKind.ACTIVE) return;
        if (!match.isFighting(player)) {
            match.context().actionBar(player, "<red>Fähigkeiten nur im Kampf!");
            return;
        }
        int remaining = remainingTicks(ap, id);
        if (remaining > 0) {
            match.context().actionBar(player, Text.color(m.rarity()) + m.name() + " <gray>– bereit in <red>" + Text.num(remaining / 20.0) + " s");
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 0.6f);
            return;
        }
        boolean used = match.hooks().activate(m);
        if (used) {
            double cdr = Math.min(0.6, Math.max(0, ap.stats().get(StatType.COOLDOWN_REDUCTION)));
            int ticks = (int) Math.round(m.cooldownSeconds() * (1 - cdr) * 20);
            if (match.manager().admin().noCooldown(player.getUniqueId())) ticks = 0;
            setCooldown(ap, player, m, ticks);
        } else {
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 1.2f);
        }
    }

    public int remainingTicks(ArenaPlayer ap, String id) {
        Integer ready = ap.cooldowns().get(id);
        return ready == null ? 0 : Math.max(0, ready - Bukkit.getCurrentTick());
    }

    public void setCooldown(ArenaPlayer ap, Player player, Mutation m, int ticks) {
        ap.cooldowns().put(m.id(), Bukkit.getCurrentTick() + Math.max(0, ticks));
        if (player != null) applyVisual(ap, player, m);
    }

    private void applyVisual(ArenaPlayer ap, Player player, Mutation m) {
        int remaining = remainingTicks(ap, m.id());
        try {
            player.setCooldown(Keys.abilityCooldownGroup(m.id()), remaining);
        } catch (Throwable t) {
            player.setCooldown(m.icon(), remaining);
        }
    }

    public void reduce(ArenaPlayer ap, Player player, String id, double seconds) {
        for (Mutation m : targets(ap, id)) {
            Integer ready = ap.cooldowns().get(m.id());
            if (ready == null) continue;
            ap.cooldowns().put(m.id(), ready - (int) Math.round(seconds * 20));
            if (player != null) applyVisual(ap, player, m);
        }
    }

    public void reset(ArenaPlayer ap, Player player, String id) {
        for (Mutation m : targets(ap, id)) {
            ap.cooldowns().remove(m.id());
            if (player != null) applyVisual(ap, player, m);
        }
    }

    private List<Mutation> targets(ArenaPlayer ap, String id) {
        List<Mutation> list = new ArrayList<>();
        for (Mutation m : ap.mutations()) {
            if (m.kind() == MutationKind.ACTIVE && (id == null || m.id().equals(id))) list.add(m);
        }
        return list;
    }

    /** Zeigt Abklingzeit in der Actionbar, wenn ein Fähigkeits-Item in der Hand ist. */
    public void showStatus(ArenaPlayer ap, Player player) {
        if (Bukkit.getCurrentTick() < ap.actionBarLockUntil()) return;
        String id = Items.tag(player.getInventory().getItemInMainHand(), Keys.ABILITY);
        if (id == null) return;
        Mutation m = find(ap, id);
        if (m == null) return;
        int remaining = remainingTicks(ap, id);
        String c = Text.color(m.rarity());
        player.sendActionBar(Text.mm(remaining > 0
                ? c + m.name() + " <dark_gray>» <red>" + Text.num(remaining / 20.0) + " s"
                : c + m.name() + " <dark_gray>» <green><bold>BEREIT</bold> <gray>(Rechtsklick)"));
    }
}
