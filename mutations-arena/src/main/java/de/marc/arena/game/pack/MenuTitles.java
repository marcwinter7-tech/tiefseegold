package de.marc.arena.game.pack;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Menütitel ohne Flackern ändern. Minecraft kennt keine "Titel ändern"-Nachricht: das Menü wird neu
 * geöffnet und danach der Inhalt geschickt. Kommen beide Pakete in verschiedenen Bildern beim Client an,
 * ist das Menü ein Bild lang leer – Tooltips (Kartenbeschreibungen) blinken dann bei jeder Animation.
 * Hier werden Öffnen und Inhalt als ein Paket-Bündel geschickt; der Client verarbeitet beides zusammen.
 * Fällt bei einer anderen Serverversion etwas weg, wird auf {@code InventoryView#setTitle} zurückgegriffen.
 */
public final class MenuTitles {

    private static boolean ready, failed;
    private static Method getHandle, asVanilla, send, getType, getItems, getCarried, incrementStateId, menuSetTitle;
    private static Field containerMenu, connection, containerId;
    private static Constructor<?> openScreen, setContent, bundle;

    private MenuTitles() {}

    public static void set(Player p, String legacyTitle) {
        if (!failed) {
            try {
                if (!ready) init(p);
                Object handle = getHandle.invoke(p);
                Object menu = containerMenu.get(handle);
                int id = containerId.getInt(menu);
                if (id != 0) {
                    Object title = asVanilla.invoke(null, LegacyComponentSerializer.legacySection().deserialize(legacyTitle));
                    try { menuSetTitle.invoke(menu, title); } catch (Throwable ignored) { /* nur für spätere Neuöffnungen */ }
                    Object open = openScreen.newInstance(id, getType.invoke(menu), title);
                    List<Object> items = new ArrayList<>((List<?>) getItems.invoke(menu));
                    int state = (int) incrementStateId.invoke(menu);
                    Object content = setContent.newInstance(id, state, items, getCarried.invoke(menu));
                    Object packet = bundle.newInstance(List.of(open, content));
                    send.invoke(connection.get(handle), packet);
                    return;
                }
            } catch (Throwable t) {
                failed = true;
                org.bukkit.Bukkit.getLogger().warning("[MutationsArena] Menütitel-Bündel nicht verfügbar, nutze setTitle: " + t);
            }
        }
        try { p.getOpenInventory().setTitle(legacyTitle); } catch (Throwable ignored) {}
    }

    private static void init(Player p) throws ReflectiveOperationException {
        getHandle = p.getClass().getMethod("getHandle");
        Object handle = getHandle.invoke(p);
        containerMenu = findField(handle.getClass(), "containerMenu");
        connection = findField(handle.getClass(), "connection");
        Object menu = containerMenu.get(handle);
        Class<?> menuClass = Class.forName("net.minecraft.world.inventory.AbstractContainerMenu");
        containerId = menuClass.getField("containerId");
        getType = menuClass.getMethod("getType");
        getItems = menuClass.getMethod("getItems");
        getCarried = menuClass.getMethod("getCarried");
        incrementStateId = menuClass.getMethod("incrementStateId");
        Class<?> vanillaComponent = Class.forName("net.minecraft.network.chat.Component");
        menuSetTitle = menuClass.getMethod("setTitle", vanillaComponent);
        asVanilla = Class.forName("io.papermc.paper.adventure.PaperAdventure").getMethod("asVanilla", net.kyori.adventure.text.Component.class);
        Class<?> packet = Class.forName("net.minecraft.network.protocol.Packet");
        send = connection.get(handle).getClass().getMethod("send", packet);
        Class<?> menuType = Class.forName("net.minecraft.world.inventory.MenuType");
        Class<?> itemStack = Class.forName("net.minecraft.world.item.ItemStack");
        openScreen = Class.forName("net.minecraft.network.protocol.game.ClientboundOpenScreenPacket").getConstructor(int.class, menuType, vanillaComponent);
        setContent = Class.forName("net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket").getConstructor(int.class, int.class, List.class, itemStack);
        bundle = Class.forName("net.minecraft.network.protocol.game.ClientboundBundlePacket").getConstructor(Iterable.class);
        if (menu == null) throw new IllegalStateException("kein Menü");
        ready = true;
    }

    private static Field findField(Class<?> c, String name) throws NoSuchFieldException {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            try { Field f = k.getDeclaredField(name); f.setAccessible(true); return f; } catch (NoSuchFieldException ignored) {}
        }
        throw new NoSuchFieldException(name);
    }
}
