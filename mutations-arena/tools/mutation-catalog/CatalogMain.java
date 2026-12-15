import de.marc.arena.api.ArenaMode;
import de.marc.arena.api.Mutation;
import de.marc.arena.api.MutationKind;
import de.marc.arena.api.MutationRegistry;
import de.marc.arena.api.Rarity;
import de.marc.arena.mutation.MutationCatalog;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.TreeMap;

/** Erzeugt docs/MUTATIONEN.md direkt aus MutationCatalog.registerAll (ohne Server). */
public final class CatalogMain {

    public static void main(String[] args) throws Exception {
        MutationRegistry registry = new MutationRegistry();
        MutationCatalog.registerAll(registry);
        Path out = Path.of(args.length > 0 ? args[0] : "docs/MUTATIONEN.md");

        StringBuilder sb = new StringBuilder();
        sb.append("# Mutationen – Katalog\n\n");
        sb.append("Automatisch erzeugt aus `MutationCatalog.registerAll` (`tools/mutation-catalog/generate.sh`). Nicht von Hand bearbeiten.\n\n");
        sb.append("| Seltenheit | Gesamt | Aktiv | Passiv | nur 2v2 |\n|---|---:|---:|---:|---:|\n");
        int total = 0, totalActive = 0;
        for (Rarity r : Rarity.values()) {
            List<Mutation> list = registry.byRarity(r);
            long active = list.stream().filter(m -> m.kind() == MutationKind.ACTIVE).count();
            long team = list.stream().filter(m -> !m.availableIn(ArenaMode.FFA)).count();
            sb.append("| ").append(stars(r)).append(' ').append(r.displayName()).append(" | ").append(list.size())
              .append(" | ").append(active).append(" | ").append(list.size() - active).append(" | ").append(team).append(" |\n");
            total += list.size();
            totalActive += (int) active;
        }
        sb.append("| **Summe** | **").append(total).append("** | **").append(totalActive).append("** | **")
          .append(total - totalActive).append("** | |\n\n");

        TreeMap<String, Integer> tags = new TreeMap<>();
        for (Mutation m : registry.all()) for (String t : m.tags()) tags.merge(t, 1, Integer::sum);
        sb.append("Tags: ");
        tags.forEach((t, n) -> sb.append('`').append(t).append("` ").append(n).append(" · "));
        sb.setLength(sb.length() - 3);
        sb.append("\n\n");

        for (Rarity r : Rarity.values()) {
            List<Mutation> list = registry.byRarity(r);
            sb.append("## ").append(stars(r)).append(' ').append(r.displayName()).append(" (").append(list.size()).append(")\n\n");
            sb.append("| Name | ID | Art | Beschreibung | Tags |\n|---|---|---|---|---|\n");
            for (Mutation m : list) {
                String art = m.kind() == MutationKind.ACTIVE ? "Aktiv · " + m.cooldownSeconds() + " s" : "Passiv";
                if (!m.availableIn(ArenaMode.FFA)) art += " · nur 2v2";
                sb.append("| **").append(m.name()).append("** | `").append(m.id()).append("` | ").append(art).append(" | ")
                  .append(plain(m.description())).append(" | ").append(String.join(", ", new java.util.TreeSet<>(m.tags()))).append(" |\n");
            }
            sb.append('\n');
        }
        Files.createDirectories(out.toAbsolutePath().getParent());
        Files.writeString(out, sb.toString(), StandardCharsets.UTF_8);
        System.out.println("Geschrieben: " + out + " (" + total + " Mutationen)");
    }

    private static String stars(Rarity r) { return "★".repeat(r.tier()); }

    private static String plain(String mini) {
        return mini.replaceAll("<[^>]+>", "").replace("|", "\\|").replace("\n", " ");
    }
}
