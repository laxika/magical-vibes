package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SpellCastingAbilityGrantingEffect;
import lombok.With;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What has perpetually changed about one physical card, and its intensity (digital only). A perpetual change is made to
 * the card, so it stays with it in every zone for the rest of the game, and is no copiable value (CR 707.2): what copies
 * the card copies its printed values. {@link GameData#perpetual} gives those of a card and {@link GameData#changePerpetually}
 * changes them; the values never change, so the copies of a game share them.
 *
 * @param intensity              the card's intensity, or {@code null} while it has only its starting one
 * @param powerToughnessModifier what the card's power and toughness are changed by, or {@code null}
 * @param basePowerToughness     the base power and toughness the card has in place of its own, or {@code null}
 * @param battlefieldEffects     the continuous effects that apply to the card while it is on the battlefield
 * @param spellCastingAbilities  the spell-casting abilities with a value (convoke, affinity) it gained
 * @param toxicValue             the total toxic value it gained
 * @param genericCostIncrease    how much more generic mana the card costs to cast, negative for less
 * @param manaCostIncrease       the mana it incorporated into its mana cost, or {@code null}
 * @param noncombatDamageBonuses the bonuses to its noncombat damage, one for each grant
 * @param castWithManaOfAnyColor whether its controller may spend mana as though it were of any color to cast it
 * @param exiledInsteadOfDying   whether it is exiled instead of dying
 * @param lostTriggeredEffects   the effects of the printed triggered abilities it lost, in every zone
 * @param abilities              the abilities of every kind it gained, in grant order: part of the card in every zone
 * @param cardTypes              the card types it gained
 * @param subtypes               the subtypes it gained
 * @param supertypes             the supertypes it gained
 * @param colors                 the colors it became, or {@code null} while it has its own
 * @param manaCost               the mana cost it became, or {@code null}
 * @param creatureTypesReplaced  whether its printed creature types no longer apply
 * @param alternateCasts         the alternative costs it gained, in grant order
 * @param keywords               the keywords it gained
 * @param lostKeywords           the keywords it lost, whether printed or gained
 * @param extraKeywordInstances  how many more instances it gained of keywords that trigger separately (battle cry)
 * @param unearth                whether it gained unearth for its mana cost
 */
@With
public record PerpetualChanges(Integer intensity, CardPowerToughnessModifier powerToughnessModifier,
                               BasePowerToughness basePowerToughness, List<CardEffect> battlefieldEffects,
                               List<SpellCastingAbilityGrantingEffect> spellCastingAbilities, int toxicValue,
                               int genericCostIncrease, ManaCost manaCostIncrease,
                               List<DamageBonusGrant> noncombatDamageBonuses, boolean castWithManaOfAnyColor,
                               boolean exiledInsteadOfDying, Set<CardEffect> lostTriggeredEffects,
                               List<Ability> abilities, Set<CardType> cardTypes, Set<CardSubtype> subtypes,
                               Set<CardSupertype> supertypes, Set<CardColor> colors, ReplacedManaCost manaCost,
                               boolean creatureTypesReplaced, List<GrantedAlternateCast> alternateCasts,
                               Set<Keyword> keywords, Set<Keyword> lostKeywords,
                               Map<Keyword, Integer> extraKeywordInstances, boolean unearth) {

    /** The changes of a card nothing perpetually changed. */
    public static final PerpetualChanges NONE = new PerpetualChanges(null, null, null, List.of(), List.of(), 0, 0, null,
            List.of(), false, false, Set.of(), List.of(), Set.of(), Set.of(), Set.of(), null, null, false, List.of(),
            Set.of(), Set.of(), Map.of(), false);

    /**
     * Base power and toughness, set in layer 7b (CR 613.4b) with the timestamp of the effect that set it, which the card
     * keeps across zones. A {@code null} component is left to the card's own value (a power-only exchange).
     */
    public record BasePowerToughness(Integer power, Integer toughness, long timestamp) {
    }

    /**
     * A mana cost a card became: {@code manaCost} in place of its own {@code replacedManaCost}. A runtime copy of the
     * card whose mana cost was set to something else (a prototype, a split card's half, a mode, an announced X) has that
     * other cost, so the change applies only while the card read still has the replaced one.
     */
    public record ReplacedManaCost(String replacedManaCost, String manaCost) {
    }

    public PerpetualChanges {
        battlefieldEffects = List.copyOf(battlefieldEffects);
        spellCastingAbilities = List.copyOf(spellCastingAbilities);
        noncombatDamageBonuses = List.copyOf(noncombatDamageBonuses);
        lostTriggeredEffects = Set.copyOf(lostTriggeredEffects);
        abilities = List.copyOf(abilities);
        cardTypes = Set.copyOf(cardTypes);
        subtypes = Set.copyOf(subtypes);
        supertypes = Set.copyOf(supertypes);
        colors = colors == null ? null : Set.copyOf(colors);
        alternateCasts = List.copyOf(alternateCasts);
        keywords = Set.copyOf(keywords);
        lostKeywords = Set.copyOf(lostKeywords);
        extraKeywordInstances = Map.copyOf(extraKeywordInstances);
    }

    /** With {@code power} and {@code toughness} added to its power and toughness. */
    public PerpetualChanges boosted(int power, int toughness) {
        return withPowerToughnessModifier(powerToughnessModifier == null
                ? new CardPowerToughnessModifier(power, toughness) : powerToughnessModifier.add(power, toughness));
    }

    public PerpetualChanges gainBattlefieldEffects(List<CardEffect> gained) {
        return withBattlefieldEffects(join(battlefieldEffects, gained));
    }

    /** With {@code gained}, which a card that has an equal one doesn't gain again. */
    public PerpetualChanges gainSpellCastingAbility(SpellCastingAbilityGrantingEffect gained) {
        return spellCastingAbilities.contains(gained) ? this
                : withSpellCastingAbilities(join(spellCastingAbilities, List.of(gained)));
    }

    /** With {@code incorporated} added to its mana cost. */
    public PerpetualChanges incorporate(ManaCost incorporated) {
        return withManaCostIncrease(manaCostIncrease == null ? incorporated : manaCostIncrease.increasedBy(incorporated));
    }

    public PerpetualChanges gainNoncombatDamageBonus(DamageBonusGrant gained) {
        return withNoncombatDamageBonuses(join(noncombatDamageBonuses, List.of(gained)));
    }

    public PerpetualChanges loseTriggeredEffects(Collection<CardEffect> lost) {
        return withLostTriggeredEffects(join(lostTriggeredEffects, lost));
    }

    /** With {@code gained}; a repeated one stacks (CR 113.2c). */
    public PerpetualChanges gainAbility(Ability gained) {
        return withAbilities(join(abilities, List.of(gained)));
    }

    public PerpetualChanges gainCardTypes(Collection<CardType> gained) {
        return withCardTypes(join(cardTypes, gained));
    }

    public PerpetualChanges gainSubtypes(Collection<CardSubtype> gained) {
        return withSubtypes(join(subtypes, gained));
    }

    /** Without its creature types, printed or gained. */
    public PerpetualChanges loseCreatureTypes() {
        Set<CardSubtype> kept = new HashSet<>(subtypes);
        kept.removeIf(CardSubtype::isCreatureType);
        return withCreatureTypesReplaced(true).withSubtypes(kept);
    }

    public PerpetualChanges gainSupertypes(Collection<CardSupertype> gained) {
        return withSupertypes(join(supertypes, gained));
    }

    /** With {@code gained}, which a card that has an equal one doesn't gain again. */
    public PerpetualChanges gainAlternateCast(GrantedAlternateCast gained) {
        return alternateCasts.contains(gained) ? this : withAlternateCasts(join(alternateCasts, List.of(gained)));
    }

    /** With {@code gained} beside the keywords it has gained already; {@link #regainKeyword} undoes an earlier loss. */
    public PerpetualChanges gainKeywords(Collection<Keyword> gained) {
        return withKeywords(join(keywords, gained));
    }

    /** Without {@code lost}, printed or gained, or more instances of it. */
    public PerpetualChanges loseKeyword(Keyword lost) {
        Map<Keyword, Integer> instances = new HashMap<>(extraKeywordInstances);
        instances.remove(lost);
        return withLostKeywords(join(lostKeywords, Set.of(lost))).withExtraKeywordInstances(instances);
    }

    /**
     * As it gains {@code gained} again: a grant newer than a loss of the keyword ends the loss; otherwise a card that
     * {@code hasIt} gains one more instance, which matters for keywords that trigger separately (CR 113.2c).
     */
    public PerpetualChanges regainKeyword(Keyword gained, boolean hasIt) {
        if (lostKeywords.contains(gained)) {
            Set<Keyword> lost = new HashSet<>(lostKeywords);
            lost.remove(gained);
            return withLostKeywords(lost);
        }
        if (!hasIt) {
            return this;
        }
        Map<Keyword, Integer> instances = new HashMap<>(extraKeywordInstances);
        instances.merge(gained, 1, Integer::sum);
        return withExtraKeywordInstances(instances);
    }

    private static <T> List<T> join(List<T> existing, Collection<? extends T> added) {
        List<T> joined = new ArrayList<>(existing);
        joined.addAll(added);
        return joined;
    }

    private static <T> Set<T> join(Set<T> existing, Collection<? extends T> added) {
        Set<T> joined = new HashSet<>(existing);
        joined.addAll(added);
        return joined;
    }
}
