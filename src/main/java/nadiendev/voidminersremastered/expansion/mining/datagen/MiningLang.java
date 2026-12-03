package nadiendev.voidminersremastered.expansion.mining.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;

import java.util.Map;
import java.util.function.BiConsumer;

/**
 * en_us / es_* texts of the mining module (called from ModLanguageProvider through MiningModule#addTranslations).
 * Names of blocks and machines are the same English text in every language.
 */
public final class MiningLang {
    private MiningLang() {}

    private static final String B = "block." + VoidMinersRemastered.MODID + ".";
    private static final String I = "item." + VoidMinersRemastered.MODID + ".";

    private static final Map<String, String[]> RESONATORS = Map.of(
            "diamond_resonator", new String[]{"Diamond Void Resonator", "Resonador del Vacío de Diamante"},
            "emerald_resonator", new String[]{"Emerald Void Resonator", "Resonador del Vacío de Esmeralda"},
            "debris_resonator", new String[]{"Debris Void Resonator", "Resonador del Vacío de Escombros Ancestrales"},
            "umbraline_resonator", new String[]{"Umbraline Void Resonator", "Resonador del Vacío de Umbralina"},
            "star_resonator", new String[]{"Stellar Void Resonator", "Resonador del Vacío Estelar"}
    );

    public static void add(String lang, BiConsumer<String, String> add) {
        boolean es = lang.equals("es");

        for (String tier : VoidMinersRemastered.TIERS) {
            String name = Character.toUpperCase(tier.charAt(0)) + tier.substring(1);
            add.accept(B + tier + "_void_resourceful_laser", name + " Void Resourceful Laser");
        }
        add.accept(B + "stone_modifier", "Stone Modifier");
        add.accept(B + "botanic_modifier", "Botanic Modifier");
        add.accept(B + "mob_drops_modifier", "Mob Drops Modifier");

        add.accept(I + "umbraline_shard", es ? "Fragmento de Umbralina" : "Umbraline Shard");
        add.accept(I + "yield_oracle", es ? "Oráculo de Rendimiento" : "Yield Oracle");
        RESONATORS.forEach((id, names) -> add.accept(I + id, names[es ? 1 : 0]));

        String t = "tooltip.voidminersremastered.mining.";
        add.accept(t + "resonator.guaranteed", es ? "Cada ciclo da: %s (si el minero lo puede producir ahí)" : "Every cycle outputs: %s (if the miner can produce it there)");
        add.accept(t + "resonator.boost", es ? "Peso de %s ×%s" : "%s weight ×%s");
        add.accept(t + "resonator.charges", es ? "%s ciclos por objeto" : "%s cycles per item");
        add.accept(t + "resonator.usage", es ? "Clic derecho en un controlador de minero para cargarlo (un tipo a la vez). Se gasta un ciclo cada vez que actúa."
                : "Right-click a miner controller to load it (one type at a time). One charge is used each time it acts.");
        add.accept(t + "yield_oracle", es ? "Muestra la probabilidad exacta de cada salida de los mineros. Clic derecho: explorador. Clic derecho en un minero: con su nivel y dimensión."
                : "Shows the exact chance of every miner output. Right-click: browser. Right-click a miner: opens with its tier and dimension.");
        add.accept(t + "kind.laser", "VOID RESOURCEFUL LASER");
        add.accept(t + "kind_desc.laser", es ? "Mina lo que indiquen sus modificadores de tipo: Piedra, Botánico y Botín de Criaturas. Sin ninguno instalado no hace nada."
                : "Mines whatever its kind modifiers say: Stone, Botanic and Mob Drops. Does nothing without one installed.");
        add.accept(t + "kind_desc.resource", es ? "Añade piedras, arena, grava, arcilla, obsidiana... y Umbralina." : "Adds stone, sand, gravel, clay, obsidian... and Umbraline.");
        add.accept(t + "kind_desc.botanic", es ? "Añade troncos, hojas, brotes, flores, semillas, cultivos y tintes." : "Adds logs, leaves, saplings, flowers, seeds, crops and dyes.");
        add.accept(t + "kind_desc.mob", es ? "Añade botín de criaturas sin generarlas (consume mucha energía)." : "Adds mob drops without spawning mobs (uses a lot of energy).");
        add.accept(t + "kind_modifier.usage", es ? "Ponlo en un hueco de modificador de un Void Resourceful Laser o tocando su controlador. Se suman los tipos instalados."
                : "Place it in a modifier slot of a Void Resourceful Laser or touching its controller. Installed kinds add up.");
        add.accept(t + "laser.no_kind", es ? "SIN MODIFICADOR DE TIPO" : "NO KIND MODIFIER");
        add.accept(t + "laser.install_kind", es ? "Instala un Stone, Botanic o Mob Drops Modifier en un hueco de modificador o tocando el controlador."
                : "Install a Stone, Botanic or Mob Drops Modifier in a modifier slot or touching the controller.");
        add.accept(t + "controller.resonator", es ? "✦ RESONADOR: " : "✦ RESONATOR: ");

        String c = "client_message.voidminersremastered.mining.";
        add.accept(c + "resonator_rejected", es ? "No se puede cargar: hay otro resonador cargado o está lleno" : "Can't load: another resonator is loaded or it is full");
        add.accept(c + "resonator_loaded", es ? "Resonador cargado (%s cargas)" : "Resonator loaded (%s charges)");

        String g = "gui.voidminersremastered.mining.";
        add.accept(g + "kind.ore", "Void Miner");
        add.accept(g + "kind.resource", "Stone");
        add.accept(g + "kind.botanic", "Botanic");
        add.accept(g + "kind.mob", "Mob Drops");
        add.accept(g + "yield_oracle.title", es ? "Oráculo de Rendimiento" : "Yield Oracle");
        add.accept(g + "yield_oracle.tier", es ? "Nivel %s (%s)" : "Tier %s (%s)");
        add.accept(g + "yield_oracle.empty", es ? "No hay salidas aquí" : "No outputs here");
        add.accept(g + "yield_oracle.footer", es ? "%s salidas · %s-%s" : "%s outputs · %s-%s");
        add.accept(g + "yield_oracle.hint", es ? "Rueda para desplazar. Pasa el ratón por una fila para ver detalles." : "Scroll for more. Hover a row for details.");
        add.accept(g + "yield_oracle.chance", es ? "Probabilidad: %s" : "Chance: %s");
        add.accept(g + "yield_oracle.weight", es ? "Peso: %s → %s" : "Weight: %s → %s");
        add.accept(g + "yield_oracle.boosted", es ? "Potenciado" : "Boosted");
        add.accept(g + "jei.resource", "Tier %d Void Resourceful Laser - Stone");
        add.accept(g + "jei.botanic", "Tier %d Void Resourceful Laser - Botanic");
        add.accept(g + "jei.mob", "Tier %d Void Resourceful Laser - Mob Drops");
        add.accept(g + "jei.weight", es ? "Peso: %s" : "Weight: %s");

        String j = "jade.voidminersremastered.mining.";
        add.accept(j + "resonator", es ? "Resonador: %s (%s)" : "Resonator: %s (%s)");
        add.accept(j + "heat", es ? "Calor: %s%%" : "Heat: %s%%");
        add.accept(j + "needs_kind", es ? "Instala un modificador de tipo" : "Install a kind modifier");
        add.accept(j + "kinds", es ? "Tipos: %s" : "Kinds: %s");
    }
}
