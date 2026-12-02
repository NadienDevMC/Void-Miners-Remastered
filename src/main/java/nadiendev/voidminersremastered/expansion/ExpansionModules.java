package nadiendev.voidminersremastered.expansion;

import nadiendev.voidminersremastered.expansion.creative.CreativeModule;
import nadiendev.voidminersremastered.expansion.energy.EnergyModule;
import nadiendev.voidminersremastered.expansion.mining.MiningModule;
import nadiendev.voidminersremastered.expansion.nanobot.NanobotModule;

import java.util.List;
import java.util.function.Consumer;

public final class ExpansionModules {
    public static final List<ExpansionModule> ALL = List.of(
            new EnergyModule(),
            new NanobotModule(),
            new MiningModule(),
            new CreativeModule()
    );

    private ExpansionModules() {}

    public static void forEach(Consumer<ExpansionModule> action) {
        ALL.forEach(action);
    }
}
