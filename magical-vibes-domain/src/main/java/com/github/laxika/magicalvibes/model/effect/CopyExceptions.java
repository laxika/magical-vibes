package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;

/**
 * The "except ..." of a copy effect ("becomes a copy of it, except it has flying"; "It's still a land"; "except its
 * name is Lazav, the Multifarious, it's legendary in addition to its other types"; "except it's 0/0"): values the copy
 * has instead of or beside those it copied. They become part of the copy's copiable values (CR 707.9b), so a copy of
 * the copy has them too. A copy given its power and toughness, its color or its creature types doesn't copy a
 * characteristic-defining ability that defines them (CR 707.9d).
 *
 * <p>Build them from {@link #NONE} or a factory and chain the others: {@code CopyExceptions.named("Lazav, the
 * Multifarious").alsoLegendary()}.
 *
 * @param name              the copy's name instead of the copied one ("except its name is ..."); {@code null} to copy it
 * @param cardTypes         the copy's card types instead of the copied ones ("he's a legendary Human Mercenary Villain
 *                          creature", which says no "in addition to its other types", CR 205.1a); empty to copy them
 * @param addedCardTypes    card types the copy has in addition to the copied ones ("it's still a land")
 * @param creatureTypes     the copy's creature types instead of the copied ones ("except it's a 1/1 green Frog"); empty
 *                          to copy them
 * @param addedSubtypes     subtypes the copy has in addition to the copied ones ("it's a Human Villain creature in
 *                          addition to his other types"); a creature type only while the copy is a creature or kindred
 *                          (CR 205.3d)
 * @param addedSupertypes   supertypes the copy has in addition to the copied ones ("it's legendary in addition to its
 *                          other types")
 * @param removedSupertypes supertypes the copy doesn't have though the copied values do ("except it isn't legendary")
 * @param power             the copy's power instead of the copied one ("except it's 0/0"), {@linkplain #measured
 *                          measured} as the effect resolves ("except their power is half that creature's power");
 *                          {@code null} to copy it
 * @param toughness         the copy's toughness instead of the copied one; {@code null} to copy it
 * @param keepsPowerToughness "its power and toughness are equal to this creature's": the copy keeps those it had
 *                          (CR 707.9c)
 * @param colors            the copy's colors instead of the copied ones ("it's a white Zombie"), none of them for "it's
 *                          colorless"; {@code null} to copy them
 * @param addedColors       colors the copy has in addition to the copied ones ("it's black in addition to its other
 *                          colors")
 * @param keepsColor        "except it doesn't copy that creature's color": the copy keeps the color it had (CR 707.9c)
 * @param addedKeywords     keyword abilities the copy has in addition to the copied ones ("except it has flying")
 * @param addedAbilities    abilities the copy has in addition to the copied ones ("except it has 'Whenever this creature
 *                          deals combat damage to a player, ...'"; CR 707.9a)
 * @param withoutEffects    the copied effects of these classes the copy doesn't have ("except it doesn't have this
 *                          ability")
 * @param withoutKeywords   the copied keywords the copy doesn't have ("except it loses soulbond")
 * @param noManaCost        "with no mana cost" (embalm, eternalize)
 * @param startingLoyalty   the copy's starting loyalty instead of the copied one; {@code null} to copy it
 */
public record CopyExceptions(
        String name,
        Set<CardType> cardTypes,
        Set<CardType> addedCardTypes,
        List<CardSubtype> creatureTypes,
        List<CardSubtype> addedSubtypes,
        Set<CardSupertype> addedSupertypes,
        Set<CardSupertype> removedSupertypes,
        DynamicAmount power,
        DynamicAmount toughness,
        boolean keepsPowerToughness,
        List<CardColor> colors,
        Set<CardColor> addedColors,
        boolean keepsColor,
        Set<Keyword> addedKeywords,
        List<Ability> addedAbilities,
        Set<Class<? extends CardEffect>> withoutEffects,
        Set<Keyword> withoutKeywords,
        boolean noManaCost,
        Integer startingLoyalty
) {

    /** No exceptions: the copy has exactly the copied values. */
    public static final CopyExceptions NONE = new CopyExceptions(null, Set.of(), Set.of(), List.of(), List.of(),
            Set.of(), Set.of(), null, null, false, null, Set.of(), false, Set.of(), List.of(), Set.of(), Set.of(), false, null);

    public CopyExceptions {
        cardTypes = Set.copyOf(cardTypes);
        addedCardTypes = Set.copyOf(addedCardTypes);
        creatureTypes = List.copyOf(creatureTypes);
        addedSubtypes = List.copyOf(addedSubtypes);
        addedSupertypes = Set.copyOf(addedSupertypes);
        removedSupertypes = Set.copyOf(removedSupertypes);
        colors = colors == null ? null : List.copyOf(colors);
        addedColors = Set.copyOf(addedColors);
        addedKeywords = Set.copyOf(addedKeywords);
        addedAbilities = List.copyOf(addedAbilities);
        withoutEffects = Set.copyOf(withoutEffects);
        withoutKeywords = Set.copyOf(withoutKeywords);
        if ((power == null) != (toughness == null)) {
            throw new IllegalArgumentException("A copy is given both its power and its toughness");
        }
        if (power != null && keepsPowerToughness) {
            throw new IllegalArgumentException("A copy keeps its power and toughness or is given them");
        }
        if (!creatureTypes.isEmpty() && !cardTypes.isEmpty() && !cardTypes.contains(CardType.CREATURE)) {
            throw new IllegalArgumentException("Only a creature copy is given creature types");
        }
        if (colors != null && (keepsColor || !addedColors.isEmpty())) {
            throw new IllegalArgumentException("A copy given its colors neither keeps its color nor adds to the copied ones");
        }
    }

    /** "Except its name is [name]." */
    public static CopyExceptions named(String name) {
        return NONE.alsoNamed(name);
    }

    /** "It's still a [type]": the copy keeps that card type in addition to the copied ones. */
    public static CopyExceptions stillA(CardType... types) {
        return NONE.alsoStillA(types);
    }

    /** "Except it's a [type] and it loses all other card types" (CR 205.1a). */
    public static CopyExceptions onlyA(CardType... types) {
        return NONE.alsoOnlyA(types);
    }

    /** "Except it's a [subtypes] in addition to its other types." */
    public static CopyExceptions withSubtypes(CardSubtype... subtypes) {
        return NONE.alsoWithSubtypes(subtypes);
    }

    /** "Except it isn't legendary." */
    public static CopyExceptions notLegendary() {
        return NONE.alsoNotLegendary();
    }

    /** "Except it's [power]/[toughness]." */
    public static CopyExceptions withBasePowerToughness(int power, int toughness) {
        return NONE.alsoWithBasePowerToughness(power, toughness);
    }

    /** "Except its power and toughness are equal to this creature's": the copy keeps those it had (CR 707.9c). */
    public static CopyExceptions keepingPowerToughness() {
        return NONE.alsoKeepingPowerToughness();
    }

    /** "Except it's [color]." */
    public static CopyExceptions ofColor(CardColor color) {
        return NONE.alsoOfColor(color);
    }

    /** "Except it doesn't copy that creature's color": the copy keeps the color it had (CR 707.9c). */
    public static CopyExceptions keepingColor() {
        return NONE.alsoKeepingColor();
    }

    /** "Except it has [keywords]." */
    public static CopyExceptions withKeywords(Keyword... keywords) {
        return NONE.alsoWithKeywords(keywords);
    }

    /** "Except it has [ability]" for an ability that is not a keyword (CR 707.9a). */
    public static CopyExceptions withAbilities(Ability... abilities) {
        return NONE.alsoWithAbilities(abilities);
    }

    /** "Except it doesn't have [the abilities of these effects] or [these keywords]." */
    public static CopyExceptions without(Set<Class<? extends CardEffect>> effects, Set<Keyword> keywords) {
        return NONE.alsoWithout(effects, keywords);
    }

    /** These exceptions, and "its name is [name]". */
    public CopyExceptions alsoNamed(String name) {
        return with(changed -> changed.name = name);
    }

    /** These exceptions, and "it's still a [type]" / "a [type] in addition to its other types". */
    public CopyExceptions alsoStillA(CardType... types) {
        return with(changed -> changed.addedCardTypes = and(addedCardTypes, types));
    }

    /** These exceptions, and "it's a [type]" with no "in addition to its other types" (CR 205.1a). */
    public CopyExceptions alsoOnlyA(CardType... types) {
        return with(changed -> changed.cardTypes = Set.of(types));
    }

    /**
     * These exceptions, and "it's a [creature types]": its creature types are only {@code creatureTypes}, and its card
     * types and other subtypes the copied ones.
     */
    public CopyExceptions alsoOfCreatureTypes(CardSubtype... creatureTypes) {
        return with(changed -> changed.creatureTypes = List.of(creatureTypes));
    }

    /**
     * These exceptions, and "it's a [creature types] creature" with no "in addition to its other types": the copy's
     * card types are only creature and its creature types only {@code creatureTypes} (CR 205.1a).
     */
    public CopyExceptions alsoACreatureOfTypes(CardSubtype... creatureTypes) {
        return alsoOnlyA(CardType.CREATURE).alsoOfCreatureTypes(creatureTypes);
    }

    /** These exceptions, and "it's a [subtypes] in addition to its other types". */
    public CopyExceptions alsoWithSubtypes(CardSubtype... subtypes) {
        return with(changed -> changed.addedSubtypes = List.copyOf(and(addedSubtypes, subtypes)));
    }

    /** These exceptions, and "it's [supertypes] in addition to its other types". */
    public CopyExceptions alsoWithSupertypes(CardSupertype... supertypes) {
        return with(changed -> changed.addedSupertypes = and(addedSupertypes, supertypes));
    }

    /** These exceptions, and "it's legendary in addition to its other types". */
    public CopyExceptions alsoLegendary() {
        return alsoWithSupertypes(CardSupertype.LEGENDARY);
    }

    /** These exceptions, and "it isn't legendary". */
    public CopyExceptions alsoNotLegendary() {
        return with(changed -> changed.removedSupertypes = and(removedSupertypes, CardSupertype.LEGENDARY));
    }

    /** These exceptions, and "it's [power]/[toughness]". */
    public CopyExceptions alsoWithBasePowerToughness(int power, int toughness) {
        return alsoWithBasePowerToughness(new Fixed(power), new Fixed(toughness));
    }

    /** These exceptions, and "its power is [power] and its toughness is [toughness]", read as the effect resolves. */
    public CopyExceptions alsoWithBasePowerToughness(DynamicAmount power, DynamicAmount toughness) {
        return with(changed -> {
            changed.power = power;
            changed.toughness = toughness;
        });
    }

    /** These exceptions, and "its power and toughness are equal to this creature's". */
    public CopyExceptions alsoKeepingPowerToughness() {
        return with(changed -> changed.keepsPowerToughness = true);
    }

    /** These exceptions, and "it's [color]". */
    public CopyExceptions alsoOfColor(CardColor color) {
        return with(changed -> changed.colors = List.of(color));
    }

    /** These exceptions, and "it's colorless". */
    public CopyExceptions alsoColorless() {
        return with(changed -> changed.colors = List.of());
    }

    /** These exceptions, and "it's [colors] in addition to its other colors". */
    public CopyExceptions alsoColored(CardColor... colors) {
        return with(changed -> changed.addedColors = and(addedColors, colors));
    }

    /** These exceptions, and "it doesn't copy that creature's color". */
    public CopyExceptions alsoKeepingColor() {
        return with(changed -> changed.keepsColor = true);
    }

    /** These exceptions, and the copy "has [keywords]". */
    public CopyExceptions alsoWithKeywords(Keyword... keywords) {
        return with(changed -> changed.addedKeywords = and(addedKeywords, keywords));
    }

    /** These exceptions, and "it has [ability]". */
    public CopyExceptions alsoWithAbilities(Ability... abilities) {
        List<Ability> all = new ArrayList<>(addedAbilities);
        all.addAll(List.of(abilities));
        return with(changed -> changed.addedAbilities = all);
    }

    /** These exceptions, and "it doesn't have [the abilities of these effects] or [these keywords]". */
    public CopyExceptions alsoWithout(Set<Class<? extends CardEffect>> effects, Set<Keyword> keywords) {
        return with(changed -> {
            changed.withoutEffects = effects;
            changed.withoutKeywords = keywords;
        });
    }

    /** These exceptions, and "it has no mana cost". */
    public CopyExceptions alsoWithoutManaCost() {
        return with(changed -> changed.noManaCost = true);
    }

    /** These exceptions, and "its starting loyalty is [loyalty]". */
    public CopyExceptions alsoWithStartingLoyalty(int loyalty) {
        return with(changed -> changed.startingLoyalty = loyalty);
    }

    /** These exceptions with the copy's power and toughness, if they give it any, evaluated by {@code evaluation}. */
    public CopyExceptions measured(ToIntFunction<DynamicAmount> evaluation) {
        return power == null || power instanceof Fixed && toughness instanceof Fixed ? this
                : alsoWithBasePowerToughness(evaluation.applyAsInt(power), evaluation.applyAsInt(toughness));
    }

    /** The power the copy is given, {@link #measured} by then, or {@code null} for the copied one. */
    public Integer fixedPower() {
        return fixed(power);
    }

    /** The toughness the copy is given, {@link #measured} by then, or {@code null} for the copied one. */
    public Integer fixedToughness() {
        return fixed(toughness);
    }

    /** Refuses a power and toughness read as the effect resolves, for a copy nothing {@link #measured measures}. */
    void requireFixedPowerToughness() {
        if (power != null && !(power instanceof Fixed && toughness instanceof Fixed)) {
            throw new IllegalArgumentException("Only a token copy is given a power and toughness read as it is made: "
                    + this);
        }
    }

    /** Refuses exceptions that keep a characteristic the copier had, for a token, which had none. */
    void requireNothingKept() {
        if (keepsColor || keepsPowerToughness) {
            throw new IllegalArgumentException("A token copy has no characteristics to keep: " + this);
        }
    }

    private static Integer fixed(DynamicAmount amount) {
        if (amount == null) {
            return null;
        }
        if (amount instanceof Fixed fixed) {
            return fixed.value();
        }
        throw new IllegalStateException("Measure the copy's power and toughness before it is made: " + amount);
    }

    @SafeVarargs
    private static <T> Set<T> and(Collection<T> present, T... more) {
        Set<T> all = new LinkedHashSet<>(present);
        all.addAll(List.of(more));
        return all;
    }

    private CopyExceptions with(Consumer<Changed> change) {
        Changed changed = new Changed(this);
        change.accept(changed);
        return changed.exceptions();
    }

    /** The components of some exceptions as {@link #with} changes them. */
    private static final class Changed {
        private String name;
        private Set<CardType> cardTypes;
        private Set<CardType> addedCardTypes;
        private List<CardSubtype> creatureTypes;
        private List<CardSubtype> addedSubtypes;
        private Set<CardSupertype> addedSupertypes;
        private Set<CardSupertype> removedSupertypes;
        private DynamicAmount power;
        private DynamicAmount toughness;
        private boolean keepsPowerToughness;
        private List<CardColor> colors;
        private Set<CardColor> addedColors;
        private boolean keepsColor;
        private Set<Keyword> addedKeywords;
        private List<Ability> addedAbilities;
        private Set<Class<? extends CardEffect>> withoutEffects;
        private Set<Keyword> withoutKeywords;
        private boolean noManaCost;
        private Integer startingLoyalty;

        private Changed(CopyExceptions from) {
            name = from.name;
            cardTypes = from.cardTypes;
            addedCardTypes = from.addedCardTypes;
            creatureTypes = from.creatureTypes;
            addedSubtypes = from.addedSubtypes;
            addedSupertypes = from.addedSupertypes;
            removedSupertypes = from.removedSupertypes;
            power = from.power;
            toughness = from.toughness;
            keepsPowerToughness = from.keepsPowerToughness;
            colors = from.colors;
            addedColors = from.addedColors;
            keepsColor = from.keepsColor;
            addedKeywords = from.addedKeywords;
            addedAbilities = from.addedAbilities;
            withoutEffects = from.withoutEffects;
            withoutKeywords = from.withoutKeywords;
            noManaCost = from.noManaCost;
            startingLoyalty = from.startingLoyalty;
        }

        private CopyExceptions exceptions() {
            return new CopyExceptions(name, cardTypes, addedCardTypes, creatureTypes, addedSubtypes, addedSupertypes,
                    removedSupertypes, power, toughness, keepsPowerToughness, colors, addedColors, keepsColor,
                    addedKeywords, addedAbilities, withoutEffects, withoutKeywords, noManaCost, startingLoyalty);
        }
    }
}
