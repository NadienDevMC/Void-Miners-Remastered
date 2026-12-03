package nadiendev.voidminersremastered.expansion.energy.datagen;

import nadiendev.voidminersremastered.VoidMinersRemastered;
import nadiendev.voidminersremastered.expansion.energy.block.MachineKind;
import nadiendev.voidminersremastered.expansion.energy.block.TempestModifierBlock;
import nadiendev.voidminersremastered.expansion.energy.common.EnergyUtil;
import nadiendev.voidminersremastered.expansion.energy.heat.CoolingBlock;

import java.util.function.BiConsumer;

/** English ("en") and Spanish ("es") texts of the energy module. */
public final class EnergyLang {
    private EnergyLang() {}

    private static final String BLOCK = "block." + VoidMinersRemastered.MODID + ".";

    public static void add(String lang, BiConsumer<String, String> add) {
        boolean es = "es".equals(lang);

        // ---------------------------------------------------------------- tiered blocks
        for (String tier : VoidMinersRemastered.TIERS) {
            String tierName = EnergyUtil.tierDisplayName(tier);
            boolean ultimate = "ultimate".equals(tier);
            for (MachineKind kind : MachineKind.values()) {
                add.accept(BLOCK + kind.blockId(tier), es && kind != MachineKind.VOID_RESERVOIR ? spanish(kind.nameEs, tierName, ultimate) : tierName + " " + kind.nameEn);
            }
            for (TempestModifierBlock.Type type : TempestModifierBlock.Type.values()) {
                add.accept(BLOCK + tier + "_" + type.suffix, es ? spanish(type.nameEs, tierName, ultimate) : tierName + " " + type.nameEn);
            }
        }
        for (CoolingBlock.Grade grade : CoolingBlock.Grade.values()) {
            add.accept(BLOCK + grade.blockId(), es ? grade.nameEs : grade.nameEn);
        }

        if (es) spanish(add);
        else english(add);
        battery(add, es);
    }

    /** Void Battery: part, hover/status texts and GUI texts. */
    private static void battery(BiConsumer<String, String> add, boolean es) {
        String[][] pairs = {
                {BLOCK + "void_cell", "Void Cell", "Celda del Vacío"},
                {"tooltip.voidminersremastered.energy.part.void_cell", "Storage core of the Void Battery.", "Núcleo de almacenamiento de la Void Battery."},
                {"tooltip.voidminersremastered.energy.hover.void_reservoir", "Multiblock battery. Right-click for its GUI. Any exterior face of the structure works as input, output or both, set per side in the GUI or with the Face Configurator.",
                        "Batería multibloque. Clic derecho para abrir su GUI. Cualquier cara exterior de la estructura funciona como entrada, salida o ambas, según el lado, en la GUI o con el Configurador de Caras."},
                {"tooltip.voidminersremastered.energy.hover.transfer", "Transfer: %s/t", "Transferencia: %s/t"},
                {"client_message.voidminersremastered.energy.face", "%s face: %s", "Cara %s: %s"},
                {"tooltip.voidminersremastered.energy.face.input", "Input", "Entrada"},
                {"tooltip.voidminersremastered.energy.face.output", "Output", "Salida"},
                {"tooltip.voidminersremastered.energy.face.both", "In/Out", "Entrada/Salida"},
                {"tooltip.voidminersremastered.energy.face.none", "Closed", "Cerrada"},
                {"tooltip.voidminersremastered.energy.faces", "⇄ FACES:", "⇄ CARAS:"},
                {"tooltip.voidminersremastered.energy.transfer", "Max transfer: %s", "Transferencia máxima: %s"},
                {"tooltip.voidminersremastered.energy.io", "In: %s  Out: %s", "Entra: %s  Sale: %s"},

                {"gui.voidminersremastered.battery.stored", "STORED", "ALMACENADO"},
                {"gui.voidminersremastered.battery.capacity", "CAPACITY", "CAPACIDAD"},
                {"gui.voidminersremastered.battery.charge", "CHARGE", "CARGA"},
                {"gui.voidminersremastered.battery.flow", "NET FLOW (20 ticks)", "FLUJO NETO (20 ticks)"},
                {"gui.voidminersremastered.battery.time_full", "Full in %s", "Llena en %s"},
                {"gui.voidminersremastered.battery.time_empty", "Empty in %s", "Vacía en %s"},
                {"gui.voidminersremastered.battery.stable", "Stable", "Estable"},
                {"gui.voidminersremastered.battery.is_full", "Full", "Llena"},
                {"gui.voidminersremastered.battery.structure_ok", "Structure complete", "Estructura completa"},
                {"gui.voidminersremastered.battery.structure_missing", "Incomplete: %s blocks missing", "Incompleta: faltan %s bloques"},
                {"gui.voidminersremastered.battery.heat", "Heat %s%%  Cooling %s", "Calor %s%%  Refrigeración %s"},
                {"gui.voidminersremastered.battery.faces", "FACE CONFIGURATION", "CONFIGURACIÓN DE CARAS"},
                {"gui.voidminersremastered.battery.quick", "Quick set", "Ajuste rápido"},
                {"gui.voidminersremastered.battery.transfer", "Max transfer", "Transferencia máx."},
                {"gui.voidminersremastered.battery.transfer_value", "%s/t", "%s/t"},
                {"gui.voidminersremastered.battery.bar_title", "Stored energy", "Energía almacenada"},
                {"gui.voidminersremastered.battery.face_tip", "Click to cycle: Input, Output, In/Out, Closed", "Clic para alternar: Entrada, Salida, Entrada/Salida, Cerrada"},
                {"gui.voidminersremastered.battery.face_whole", "Applies to every block of that side of the structure: cables and pipes can connect to any exterior block.",
                        "Se aplica a todos los bloques de ese lado de la estructura: cables y tuberías pueden conectarse a cualquier bloque exterior."},
                {"gui.voidminersremastered.battery.face.top", "Top", "Arriba"},
                {"gui.voidminersremastered.battery.face.bottom", "Bottom", "Abajo"},
                {"gui.voidminersremastered.battery.face.front", "Front", "Frente"},
                {"gui.voidminersremastered.battery.face.back", "Back", "Atrás"},
                {"gui.voidminersremastered.battery.face.left", "Left", "Izquierda"},
                {"gui.voidminersremastered.battery.face.right", "Right", "Derecha"},
                {"gui.voidminersremastered.battery.mode.input", "Input (accepts energy)", "Entrada (acepta energía)"},
                {"gui.voidminersremastered.battery.mode.output", "Output (sends energy out)", "Salida (envía energía)"},
                {"gui.voidminersremastered.battery.mode.both", "In/Out (passive both ways)", "Entrada/Salida (pasiva en ambos sentidos)"},
                {"gui.voidminersremastered.battery.mode.none", "Closed", "Cerrada"},
                {"gui.voidminersremastered.battery.all_closed", "Close all faces", "Cerrar todas las caras"},
                {"gui.voidminersremastered.battery.all_in", "Set all faces to input", "Todas las caras como entrada"},
                {"gui.voidminersremastered.battery.all_out", "Set all faces to output", "Todas las caras como salida"},
                {"gui.voidminersremastered.battery.all_closed.short", "Off", "Off"},
                {"gui.voidminersremastered.battery.all_in.short", "In", "Ent"},
                {"item.voidminersremastered.infinite_range_card", "Infinite Range Card", "Tarjeta de Alcance Infinito"},
                {"item.voidminersremastered.dimensional_card", "Dimensional Card", "Tarjeta Dimensional"},
                {"tooltip.voidminersremastered.energy.card.infinite_range_card", "Void Battery upgrade: wireless charging works at any distance in the same dimension.",
                        "Mejora de la Void Battery: la carga inalámbrica funciona a cualquier distancia en la misma dimensión."},
                {"tooltip.voidminersremastered.energy.card.dimensional_card", "Void Battery upgrade: wireless charging works across dimensions (includes infinite range).",
                        "Mejora de la Void Battery: la carga inalámbrica funciona entre dimensiones (incluye alcance infinito)."},
                {"tooltip.voidminersremastered.energy.card.usage", "Place it in a card slot of the Void Battery. It also keeps the battery chunk loaded.",
                        "Colócala en una ranura de tarjeta de la Void Battery. También mantiene cargado el chunk de la batería."},

                {"gui.voidminersremastered.battery.tab_energy", "Energy", "Energía"},
                {"gui.voidminersremastered.battery.tab_wireless", "Wireless", "Inalámbrico"},
                {"gui.voidminersremastered.battery.tab_energy_tip", "Energy, history and face configuration", "Energía, historial y configuración de caras"},
                {"gui.voidminersremastered.battery.tab_wireless_tip", "Wireless player charging and upgrade cards", "Carga inalámbrica de jugadores y tarjetas de mejora"},
                {"gui.voidminersremastered.battery.wireless_caption", "WIRELESS CHARGING", "CARGA INALÁMBRICA"},
                {"gui.voidminersremastered.battery.you", "for you", "para ti"},
                {"gui.voidminersremastered.battery.on", "ON", "SÍ"},
                {"gui.voidminersremastered.battery.off", "OFF", "NO"},
                {"gui.voidminersremastered.battery.wireless_disabled", "OFF (config)", "OFF (config)"},
                {"gui.voidminersremastered.battery.wireless_disabled_tip", "Wireless charging is disabled in the config.", "La carga inalámbrica está desactivada en la configuración."},
                {"gui.voidminersremastered.battery.toggle_on_tip", "You are being charged by this battery.", "Esta batería te está cargando."},
                {"gui.voidminersremastered.battery.toggle_off_tip", "You are not subscribed to this battery.", "No estás suscrito a esta batería."},
                {"gui.voidminersremastered.battery.toggle_tip", "Click to turn it on or off, only for you.", "Haz clic para activarlo o desactivarlo, solo para ti."},
                {"gui.voidminersremastered.battery.what_charged", "Charges every energy item you carry: inventory, hotbar, armor, offhand and Curios.",
                        "Carga todos los objetos con energía que llevas: inventario, hotbar, armadura, mano secundaria y Curios."},
                {"gui.voidminersremastered.battery.range_dimensional", "Dimensional", "Dimensional"},
                {"gui.voidminersremastered.battery.range_infinite", "Infinite range", "Alcance infinito"},
                {"gui.voidminersremastered.battery.range_local", "Local: %s chunks", "Local: %s chunks"},
                {"gui.voidminersremastered.battery.chunk_needs_card", "Needs a card", "Necesita tarjeta"},
                {"gui.voidminersremastered.battery.chunk_config_off", "Off (config)", "Off (config)"},
                {"gui.voidminersremastered.battery.row_range", "Range", "Alcance"},
                {"gui.voidminersremastered.battery.row_chunks", "Chunk loading", "Carga de chunks"},
                {"gui.voidminersremastered.battery.row_subscribed", "Subscribed", "Suscritos"},
                {"gui.voidminersremastered.battery.row_output", "To players", "A jugadores"},
                {"gui.voidminersremastered.battery.status_title", "Wireless status", "Estado inalámbrico"},
                {"gui.voidminersremastered.battery.status_range", "Without cards: %s chunks, same dimension, only while this chunk is loaded.",
                        "Sin tarjetas: %s chunks, misma dimensión, solo mientras este chunk esté cargado."},
                {"gui.voidminersremastered.battery.status_output", "Sending %s FE/t to players", "Enviando %s FE/t a jugadores"},
                {"gui.voidminersremastered.battery.cards", "UPGRADE CARDS", "TARJETAS DE MEJORA"},
                {"gui.voidminersremastered.battery.card_infinite", "INFINITE", "INFINITO"},
                {"gui.voidminersremastered.battery.card_dimensional", "DIMENSIONAL", "DIMENSIONAL"},
                {"gui.voidminersremastered.battery.cards_hint", "Cards extend the range and keep this chunk loaded.", "Las tarjetas amplían el alcance y mantienen este chunk cargado."},
                {"gui.voidminersremastered.battery.slot_empty", "Empty card slot", "Ranura de tarjeta vacía"},

                {"gui.voidminersremastered.battery.graph_stored", "STORED", "ALMAC."},
                {"gui.voidminersremastered.battery.graph_flow", "FLOW", "FLUJO"},
                {"gui.voidminersremastered.battery.graph_tip", "History of the last %s seconds", "Historial de los últimos %s segundos"},
                {"gui.voidminersremastered.battery.structure_tip", "Sneak + right-click the controller for a guide.", "Agáchate y haz clic derecho en el controlador para ver una guía."},
                {"gui.voidminersremastered.battery.face_short.top", "TOP", "SUP"},
                {"gui.voidminersremastered.battery.face_short.bottom", "BOT", "INF"},
                {"gui.voidminersremastered.battery.face_short.front", "FRT", "FRE"},
                {"gui.voidminersremastered.battery.face_short.back", "BCK", "ATR"},
                {"gui.voidminersremastered.battery.face_short.left", "LFT", "IZQ"},
                {"gui.voidminersremastered.battery.face_short.right", "RGT", "DER"},
                {"gui.voidminersremastered.battery.all_out.short", "Out", "Sal"},
        };
        for (String[] pair : pairs) add.accept(pair[0], es ? pair[2] : pair[1]);
    }

    private static String spanish(String name, String tierName, boolean ultimate) {
        return ultimate ? name + " Definitivo" : name + " de " + tierName;
    }

    private static void english(BiConsumer<String, String> add) {
        add.accept(BLOCK + "storm_conduit", "Storm Conduit");
        add.accept(BLOCK + "storm_spire", "Storm Spire");

        add.accept("tooltip.voidminersremastered.energy.part.storm_conduit", "Mast of the Tempest Collector.");
        add.accept("tooltip.voidminersremastered.energy.part.storm_spire", "Tip of the Tempest Collector, lightning lands here.");

        add.accept("tooltip.voidminersremastered.energy.rainfall_condenser", "+%s/t while it rains on the Tempest Collector");
        add.accept("tooltip.voidminersremastered.energy.ion_siphon", "+%s/t in any weather while installed in a Tempest Collector");
        add.accept("tooltip.voidminersremastered.energy.tempest_slot", "Goes in a modifier slot of a Tempest Collector.");
        add.accept("tooltip.voidminersremastered.cooling.power", "Cooling power: %s");
        add.accept("tooltip.voidminersremastered.cooling.slot", "Goes in any modifier slot (miners, solar panels, generators, beacons).");

        add.accept("tooltip.voidminersremastered.heat", "🔥 HEAT: ");
        add.accept("tooltip.voidminersremastered.heat.cooling", "❄ COOLING: ");
        add.accept("tooltip.voidminersremastered.heat.penalty", "Overheating! Output reduced to %s. Add coolant vents.");

        add.accept("tooltip.voidminersremastered.energy.status.working", "WORKING");
        add.accept("tooltip.voidminersremastered.energy.status.waiting", "WAITING FOR A SOURCE");
        add.accept("tooltip.voidminersremastered.energy.status.power_full", "POWER BUFFER FULL");
        add.accept("tooltip.voidminersremastered.energy.status.structure_incomplete", "STRUCTURE INCOMPLETE");
        add.accept("tooltip.voidminersremastered.energy.status.disabled", "DISABLED IN THE CONFIG");
        add.accept("tooltip.voidminersremastered.energy.missing", "Missing blocks (sneak + right-click the controller for a guide, or use the Structure Builder):");
        add.accept("tooltip.voidminersremastered.energy.slot", "Modifier slot (Null Modifier, coolant vent...)");
        add.accept("client_message.voidminersremastered.energy.guide_on", "Structure guide shown");
        add.accept("client_message.voidminersremastered.energy.guide_off", "Structure guide hidden");


        add.accept("tooltip.voidminersremastered.energy.weather.clear", "Weather: clear");
        add.accept("tooltip.voidminersremastered.energy.weather.rain", "Weather: rain");
        add.accept("tooltip.voidminersremastered.energy.weather.thunder", "Weather: thunderstorm ⚡");
        add.accept("tooltip.voidminersremastered.energy.per_strike", "Per strike: %s");
        add.accept("tooltip.voidminersremastered.energy.strikes", "Strikes captured: %s");
        add.accept("tooltip.voidminersremastered.energy.capture_radius", "Capture radius: %s blocks");
        add.accept("tooltip.voidminersremastered.energy.passive", "Passive: rain %s/t, ion %s/t");

        add.accept("tooltip.voidminersremastered.energy.hover.per_strike", "Per lightning strike: %s");
        add.accept("tooltip.voidminersremastered.energy.hover.capacity", "Capacity: %s");
        add.accept("tooltip.voidminersremastered.energy.hover.generation", "Generation: %s/t");
        add.accept("tooltip.voidminersremastered.energy.hover.tempest_collector", "Pulls lightning onto its Storm Spire during thunderstorms.");

    }

    private static void spanish(BiConsumer<String, String> add) {
        add.accept(BLOCK + "storm_conduit", "Conducto de Tormenta");
        add.accept(BLOCK + "storm_spire", "Aguja de Tormenta");

        add.accept("tooltip.voidminersremastered.energy.part.storm_conduit", "Mástil del Colector de Tempestades.");
        add.accept("tooltip.voidminersremastered.energy.part.storm_spire", "Punta del Colector de Tempestades, los rayos caen aquí.");

        add.accept("tooltip.voidminersremastered.energy.rainfall_condenser", "+%s/t mientras llueve sobre el Colector de Tempestades");
        add.accept("tooltip.voidminersremastered.energy.ion_siphon", "+%s/t con cualquier clima mientras está en un Colector de Tempestades");
        add.accept("tooltip.voidminersremastered.energy.tempest_slot", "Va en una ranura de modificador de un Colector de Tempestades.");
        add.accept("tooltip.voidminersremastered.cooling.power", "Potencia de refrigeración: %s");
        add.accept("tooltip.voidminersremastered.cooling.slot", "Va en cualquier ranura de modificador (mineros, paneles solares, generadores, balizas).");

        add.accept("tooltip.voidminersremastered.heat", "🔥 CALOR: ");
        add.accept("tooltip.voidminersremastered.heat.cooling", "❄ REFRIGERACIÓN: ");
        add.accept("tooltip.voidminersremastered.heat.penalty", "¡Sobrecalentamiento! Producción reducida al %s. Añade ventilas refrigerantes.");

        add.accept("tooltip.voidminersremastered.energy.status.working", "FUNCIONANDO");
        add.accept("tooltip.voidminersremastered.energy.status.waiting", "ESPERANDO UNA FUENTE");
        add.accept("tooltip.voidminersremastered.energy.status.power_full", "BÚFER DE ENERGÍA LLENO");
        add.accept("tooltip.voidminersremastered.energy.status.structure_incomplete", "ESTRUCTURA INCOMPLETA");
        add.accept("tooltip.voidminersremastered.energy.status.disabled", "DESACTIVADO EN LA CONFIGURACIÓN");
        add.accept("tooltip.voidminersremastered.energy.missing", "Bloques que faltan (agachado + clic derecho en el controlador para ver una guía, o usa el Constructor de Estructuras):");
        add.accept("tooltip.voidminersremastered.energy.slot", "Ranura de modificador (Modificador Nulo, ventila refrigerante...)");
        add.accept("client_message.voidminersremastered.energy.guide_on", "Guía de la estructura visible");
        add.accept("client_message.voidminersremastered.energy.guide_off", "Guía de la estructura oculta");


        add.accept("tooltip.voidminersremastered.energy.weather.clear", "Clima: despejado");
        add.accept("tooltip.voidminersremastered.energy.weather.rain", "Clima: lluvia");
        add.accept("tooltip.voidminersremastered.energy.weather.thunder", "Clima: tormenta eléctrica ⚡");
        add.accept("tooltip.voidminersremastered.energy.per_strike", "Por rayo: %s");
        add.accept("tooltip.voidminersremastered.energy.strikes", "Rayos capturados: %s");
        add.accept("tooltip.voidminersremastered.energy.capture_radius", "Radio de captura: %s bloques");
        add.accept("tooltip.voidminersremastered.energy.passive", "Pasiva: lluvia %s/t, iones %s/t");

        add.accept("tooltip.voidminersremastered.energy.hover.per_strike", "Por rayo: %s");
        add.accept("tooltip.voidminersremastered.energy.hover.capacity", "Capacidad: %s");
        add.accept("tooltip.voidminersremastered.energy.hover.generation", "Generación: %s/t");
        add.accept("tooltip.voidminersremastered.energy.hover.tempest_collector", "Atrae los rayos a su Aguja de Tormenta durante las tormentas eléctricas.");

    }
}
