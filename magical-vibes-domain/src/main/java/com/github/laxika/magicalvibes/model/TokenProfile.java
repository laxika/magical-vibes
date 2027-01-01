package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;

import java.util.List;
import java.util.Set;

/**
 * The characteristics a token is created with ("a 1/1 white Soldier creature token with vigilance"): its copiable
 * values, as opposed to what the creating effect does with the token ({@link TokenInstructions}).
 *
 * @param type               the card type its token card is filed under: creature for an artifact creature
 * @param name               the token's name
 * @param power              its power, measured as the effect resolves; 0 for a noncreature token
 * @param toughness          its toughness, likewise
 * @param colors             its colors, the first one the color its art is looked up by; empty for a colorless token
 * @param subtypes           its subtypes
 * @param keywords           its keyword abilities
 * @param additionalTypes    its card types beside {@code type}
 * @param supertypes         its supertypes
 * @param abilities          its static and triggered abilities
 * @param activatedAbilities its activated abilities
 * @param enchants           what an Aura token can enchant; {@code null} for every other token, whose abilities name
 *                           their own targets ({@code TriggeredAbility.withTargetFilter})
 * @param manaCost           its mana cost; empty for the usual token with none
 */
public record TokenProfile(
        CardType type,
        String name,
        DynamicAmount power,
        DynamicAmount toughness,
        List<CardColor> colors,
        List<CardSubtype> subtypes,
        Set<Keyword> keywords,
        Set<CardType> additionalTypes,
        Set<CardSupertype> supertypes,
        List<Ability> abilities,
        List<ActivatedAbility> activatedAbilities,
        TargetFilter enchants,
        String manaCost
) {

    public TokenProfile {
        colors = List.copyOf(colors);
        subtypes = List.copyOf(subtypes);
        keywords = Set.copyOf(keywords);
        additionalTypes = Set.copyOf(additionalTypes);
        supertypes = Set.copyOf(supertypes);
        abilities = List.copyOf(abilities);
        activatedAbilities = List.copyOf(activatedAbilities);
        if (enchants != null && !subtypes.contains(CardSubtype.AURA)) {
            throw new IllegalArgumentException("Only an Aura token has a target filter, what it enchants; the \""
                    + name + "\" token's abilities name their own (TriggeredAbility.withTargetFilter)");
        }
    }

    /** A token with these characteristics and nothing else: no keyword, ability, supertype or mana cost. */
    public static TokenProfile of(CardType type, String name, DynamicAmount power, DynamicAmount toughness,
                                  List<CardColor> colors, List<CardSubtype> subtypes) {
        return new TokenProfile(type, name, power, toughness, colors, subtypes, Set.of(), Set.of(), Set.of(), List.of(),
                List.of(), null, "");
    }

    public TokenProfile withName(String newName) {
        return new TokenProfile(type, newName, power, toughness, colors, subtypes, keywords, additionalTypes, supertypes,
                abilities, activatedAbilities, enchants, manaCost);
    }

    public TokenProfile withPowerToughness(DynamicAmount newPower, DynamicAmount newToughness) {
        return new TokenProfile(type, name, newPower, newToughness, colors, subtypes, keywords, additionalTypes,
                supertypes, abilities, activatedAbilities, enchants, manaCost);
    }

    public TokenProfile withKeywords(Set<Keyword> newKeywords) {
        return new TokenProfile(type, name, power, toughness, colors, subtypes, newKeywords, additionalTypes, supertypes,
                abilities, activatedAbilities, enchants, manaCost);
    }

    public TokenProfile withAdditionalTypes(Set<CardType> newAdditionalTypes) {
        return new TokenProfile(type, name, power, toughness, colors, subtypes, keywords, newAdditionalTypes, supertypes,
                abilities, activatedAbilities, enchants, manaCost);
    }

    public TokenProfile withSupertypes(Set<CardSupertype> newSupertypes) {
        return new TokenProfile(type, name, power, toughness, colors, subtypes, keywords, additionalTypes, newSupertypes,
                abilities, activatedAbilities, enchants, manaCost);
    }

    public TokenProfile withAbilities(List<Ability> newAbilities) {
        return new TokenProfile(type, name, power, toughness, colors, subtypes, keywords, additionalTypes, supertypes,
                newAbilities, activatedAbilities, enchants, manaCost);
    }

    public TokenProfile withActivatedAbilities(List<ActivatedAbility> newActivatedAbilities) {
        return new TokenProfile(type, name, power, toughness, colors, subtypes, keywords, additionalTypes, supertypes,
                abilities, newActivatedAbilities, enchants, manaCost);
    }

    public TokenProfile enchanting(TargetFilter filter) {
        return new TokenProfile(type, name, power, toughness, colors, subtypes, keywords, additionalTypes, supertypes,
                abilities, activatedAbilities, filter, manaCost);
    }

    public TokenProfile withManaCost(String newManaCost) {
        return new TokenProfile(type, name, power, toughness, colors, subtypes, keywords, additionalTypes, supertypes,
                abilities, activatedAbilities, enchants, newManaCost);
    }

    /** The color its art is looked up by; {@code null} for a colorless token. */
    public CardColor mainColor() {
        return colors.isEmpty() ? null : colors.getFirst();
    }

    /** Its power when fixed; an "X/X" token reports 0. */
    public int fixedPower() {
        return power instanceof Fixed fixed ? fixed.value() : 0;
    }

    /** Its toughness when fixed; an "X/X" token reports 0. */
    public int fixedToughness() {
        return toughness instanceof Fixed fixed ? fixed.value() : 0;
    }
}
