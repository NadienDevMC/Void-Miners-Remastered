package nadiendev.voidminersremastered.expansion.nanobot;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import org.jetbrains.annotations.Nullable;

/**
 * Every effect a Nanite Spire / Nanite Tether can broadcast. Each one has its own modifier block
 * ({@code nanite_<id>_modifier}) and its own switch ({@code nanobot_effect.<id>}).
 * <p>
 * Potion effects use a vanilla {@link MobEffect}; {@link #FLIGHT}, {@link #FLIGHT_SPEED} and {@link #SATURATION}
 * are handled by hand in {@link NanobotEffectHandler}.
 */
public enum NanobotEffect {
    SPEED("speed", "Speed", "Velocidad", MobEffects.MOVEMENT_SPEED, 5, "#7CAFC6"),
    HASTE("haste", "Haste", "Prisa", MobEffects.DIG_SPEED, 5, "#D9C043"),
    STRENGTH("strength", "Strength", "Fuerza", MobEffects.DAMAGE_BOOST, 5, "#FFC700"),
    RESISTANCE("resistance", "Resistance", "Resistencia", MobEffects.DAMAGE_RESISTANCE, 5, "#9146F0"),
    REGENERATION("regeneration", "Regeneration", "Regeneración", MobEffects.REGENERATION, 5, "#CD5CAB"),
    JUMP_BOOST("jump_boost", "Jump Boost", "Salto", MobEffects.JUMP, 4, "#FDFF84"),
    NIGHT_VISION("night_vision", "Night Vision", "Visión Nocturna", MobEffects.NIGHT_VISION, 1, "#C2FF66"),
    WATER_BREATHING("water_breathing", "Water Breathing", "Respiración Acuática", MobEffects.WATER_BREATHING, 1, "#98DAC0"),
    FIRE_RESISTANCE("fire_resistance", "Fire Resistance", "Resistencia al Fuego", MobEffects.FIRE_RESISTANCE, 1, "#FF9900"),
    LUCK("luck", "Luck", "Suerte", MobEffects.LUCK, 5, "#59C106"),
    DOLPHINS_GRACE("dolphins_grace", "Dolphin's Grace", "Gracia del Delfín", MobEffects.DOLPHINS_GRACE, 1, "#88A3BE"),
    SLOW_FALLING("slow_falling", "Slow Falling", "Caída Lenta", MobEffects.SLOW_FALLING, 1, "#F3CFB9"),
    HEALTH_BOOST("health_boost", "Health Boost", "Vida Extra", MobEffects.HEALTH_BOOST, 5, "#F87D23"),
    FLIGHT("flight", "Flight", "Vuelo", null, 1, "#E0F7FF"),
    FLIGHT_SPEED("flight_speed", "Flight Speed", "Velocidad de Vuelo", null, 4, "#A0E7FF"),
    SATURATION("saturation", "Saturation", "Saturación", null, 1, "#F82423");

    public final String id;
    public final String englishName;
    public final String spanishName;
    @Nullable
    public final Holder<MobEffect> mobEffect;
    /** Default absolute max level of this effect (the config can change it). */
    public final int defaultMaxLevel;
    public final String color;

    NanobotEffect(String id, String englishName, String spanishName, @Nullable Holder<MobEffect> mobEffect, int defaultMaxLevel, String color) {
        this.id = id;
        this.englishName = englishName;
        this.spanishName = spanishName;
        this.mobEffect = mobEffect;
        this.defaultMaxLevel = defaultMaxLevel;
        this.color = color;
    }

    public String featureKey() {
        return "nanobot_effect." + id;
    }

    public String blockId() {
        return "nanite_" + id + "_modifier";
    }

    public boolean isSpecial() {
        return mobEffect == null;
    }

    @Nullable
    public static NanobotEffect byId(String id) {
        for (NanobotEffect effect : values()) {
            if (effect.id.equals(id)) return effect;
        }
        return null;
    }
}
