package nadiendev.voidminersremastered.datagen;

import net.minecraft.core.Holder;
import net.minecraft.data.tags.TagAppender;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;

import java.util.function.Function;

/**
 * 26.2: tag providers only accept registry keys ({@code TagAppender#add(ResourceKey)}), not the elements. This thin
 * wrapper keeps the datagen code of 26.1.2 ({@code tag(key).add(block, ...)}) by resolving each element's key.
 */
public final class ElementTagAppender<T> {
    private final TagAppender<T> appender;
    private final Function<T, Holder.Reference<T>> holderOf;

    public ElementTagAppender(TagAppender<T> appender, Function<T, Holder.Reference<T>> holderOf) {
        this.appender = appender;
        this.holderOf = holderOf;
    }

    @SafeVarargs
    public final ElementTagAppender<T> add(T... elements) {
        for (T element : elements) {
            ResourceKey<T> key = holderOf.apply(element).key();
            appender.add(key);
        }
        return this;
    }

    public ElementTagAppender<T> addTag(TagKey<T> tag) {
        appender.addTag(tag);
        return this;
    }
}
