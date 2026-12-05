package com.github.laxika.magicalvibes.model.amount;

import com.github.laxika.magicalvibes.model.ManaColor;

import java.util.Objects;

/**
 * A count read off the permanent the amount is read against ({@code AmountContext.sourcePermanent}): the effect's
 * source, or, for an amount read once for each permanent of a set, that permanent ("each creature you control gets
 * +1/+1 for each of its colors": a static boost with {@code DynamicStaticBoostEffect.amountsFromTarget}, or
 * {@code BoostEffect.perBoosted}). The permanent is read as it is now, with every continuous effect applied; 0 without
 * one.
 *
 * @param characteristic what is counted
 * @param manaColor      the color whose mana symbols {@link Characteristic#MANA_SYMBOLS} counts; {@code null} otherwise
 */
public record SourceCharacteristicCount(Characteristic characteristic, ManaColor manaColor) implements DynamicAmount {

    /** What {@link SourceCharacteristicCount} counts. */
    public enum Characteristic {
        /** "For each of its colors" (Knight of New Alara). */
        COLORS,
        /**
         * "For each of its creature types" (Diligent Zookeeper): a permanent with changeling has every creature type.
         */
        CREATURE_TYPES,
        /**
         * "For each white mana symbol in its mana cost" (chroma, Light from Within): hybrid and Phyrexian symbols of
         * the color count; a face-down permanent has no mana cost.
         */
        MANA_SYMBOLS,
        /**
         * "For each point of bushido it has" (Takeno, Samurai General): the total N of its bushido abilities, one it
         * has lost (a printed ability removed) not counted.
         */
        BUSHIDO
    }

    public SourceCharacteristicCount {
        Objects.requireNonNull(characteristic, "characteristic");
        if ((characteristic == Characteristic.MANA_SYMBOLS) != (manaColor != null)) {
            throw new IllegalArgumentException("Only a mana-symbol count names a color: " + characteristic);
        }
    }

    /** "For each of its colors". */
    public static SourceCharacteristicCount colors() {
        return new SourceCharacteristicCount(Characteristic.COLORS, null);
    }

    /** "For each of its creature types". */
    public static SourceCharacteristicCount creatureTypes() {
        return new SourceCharacteristicCount(Characteristic.CREATURE_TYPES, null);
    }

    /** "For each {@code color} mana symbol in its mana cost". */
    public static SourceCharacteristicCount manaSymbols(ManaColor color) {
        return new SourceCharacteristicCount(Characteristic.MANA_SYMBOLS, Objects.requireNonNull(color, "color"));
    }

    /** "For each point of bushido it has". */
    public static SourceCharacteristicCount bushido() {
        return new SourceCharacteristicCount(Characteristic.BUSHIDO, null);
    }
}
