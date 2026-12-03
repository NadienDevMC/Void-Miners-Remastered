package nadiendev.voidminersremastered.expansion.creative;

import nadiendev.voidminersremastered.expansion.ExpansionModule;

import java.util.function.BiConsumer;

/** Creative tab sub-categories (Fractal sub-tabs). */
public class CreativeModule implements ExpansionModule {
    @Override
    public String id() {
        return "creative";
    }

    @Override
    public void commonSetup() {
        FractalSubTabs.register();
    }

    @Override
    public void addTranslations(String lang, BiConsumer<String, String> add) {
        boolean es = lang.equals("es");
        for (CreativeCategory category : CreativeCategory.values()) {
            add.accept(category.langKey(), es ? category.nameEs : category.nameEn);
        }
    }
}
