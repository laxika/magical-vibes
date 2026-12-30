package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.SaturatingMath;
import com.github.laxika.magicalvibes.model.effect.CardEffect;

import com.github.laxika.magicalvibes.model.CardSubtype;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class StaticBonusAccumulator {

    private String name;
    private int power;
    private int toughness;
    private final Set<Keyword> keywords = new HashSet<>();
    private final Set<CardColor> protectionColors = EnumSet.noneOf(CardColor.class);
    private boolean animatedCreature;
    private boolean tokenized;
    private boolean selfBecomeCreature;
    private final List<ActivatedAbility> grantedActivatedAbilities = new ArrayList<>();
    private final List<CardEffect> grantedEffects = new ArrayList<>();
    private final List<CardEffect> nonAbilityEffects = new ArrayList<>();
    private final Set<CardColor> grantedColors = EnumSet.noneOf(CardColor.class);
    private final List<CardSubtype> grantedSubtypes = new ArrayList<>();
    private final Set<CardType> grantedCardTypes = EnumSet.noneOf(CardType.class);
    private final Set<Keyword> removedKeywords = new HashSet<>();
    private boolean colorOverriding;
    private boolean cardTypeOverriding;
    private boolean basePTOverridden;
    private Integer basePowerOverride;
    private Integer baseToughnessOverride;
    private boolean losesAllAbilities;
    private boolean losesAllNonManaAbilities;
    private boolean turnFaceUpPrevented;
    private int devotionBonus;
    /**
     * While {@code true}, layer 5/6 outputs (colors, keywords, keyword removals, ability loss, protection, granted
     * abilities and effects) are discarded: the layered pass applied them, and the static-bonus assembly runs a handler
     * for its power and toughness only.
     */
    private boolean layeredOutputsSuppressed;

    public void setLayeredOutputsSuppressed(boolean layeredOutputsSuppressed) {
        this.layeredOutputsSuppressed = layeredOutputsSuppressed;
    }

    public void addPower(int amount) {
        power = SaturatingMath.add(power, amount);
    }

    public void addToughness(int amount) {
        toughness = SaturatingMath.add(toughness, amount);
    }

    public void addDevotionBonus(int amount) {
        devotionBonus += amount;
    }

    public int getDevotionBonus() {
        return devotionBonus;
    }

    public void addKeyword(Keyword keyword) {
        if (layeredOutputsSuppressed) return;
        keywords.add(keyword);
    }

    public void addKeywords(Set<Keyword> keywords) {
        if (layeredOutputsSuppressed) return;
        this.keywords.addAll(keywords);
    }

    public void setAnimatedCreature(boolean animatedCreature) {
        this.animatedCreature = animatedCreature;
    }

    public int getPower() {
        return power;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getToughness() {
        return toughness;
    }

    public Set<Keyword> getKeywords() {
        return keywords;
    }

    public boolean isAnimatedCreature() {
        return animatedCreature;
    }

    public void setTokenized(boolean tokenized) {
        this.tokenized = tokenized;
    }

    public boolean isTokenized() {
        return tokenized;
    }

    public void setSelfBecomeCreature(boolean selfBecomeCreature) {
        this.selfBecomeCreature = selfBecomeCreature;
    }

    public boolean isSelfBecomeCreature() {
        return selfBecomeCreature;
    }

    public void addProtectionColors(Set<CardColor> colors) {
        if (layeredOutputsSuppressed) return;
        protectionColors.addAll(colors);
    }

    public Set<CardColor> getProtectionColors() {
        return protectionColors;
    }

    public void addActivatedAbility(ActivatedAbility ability) {
        if (layeredOutputsSuppressed) return;
        grantedActivatedAbilities.add(ability);
    }

    public List<ActivatedAbility> getGrantedActivatedAbilities() {
        return grantedActivatedAbilities;
    }

    public void addGrantedEffect(CardEffect effect) {
        if (layeredOutputsSuppressed) return;
        grantedEffects.add(effect);
    }

    public List<CardEffect> getGrantedEffects() {
        return grantedEffects;
    }

    /**
     * Adds a rule of another permanent's static ability that applies to this one without being its ability
     * ({@code GrantNonAbilityEffectEffect}): the layer-6 harvest keeps it through a "loses all abilities".
     */
    public void addNonAbilityEffect(CardEffect effect) {
        if (layeredOutputsSuppressed) return;
        nonAbilityEffects.add(effect);
    }

    public List<CardEffect> getNonAbilityEffects() {
        return nonAbilityEffects;
    }

    public void addGrantedColor(CardColor color) {
        if (layeredOutputsSuppressed) return;
        grantedColors.add(color);
    }

    public Set<CardColor> getGrantedColors() {
        return grantedColors;
    }

    public void addGrantedSubtype(CardSubtype subtype) {
        if (!grantedSubtypes.contains(subtype)) {
            grantedSubtypes.add(subtype);
        }
    }

    public List<CardSubtype> getGrantedSubtypes() {
        return grantedSubtypes;
    }

    public void addGrantedCardType(CardType cardType) {
        grantedCardTypes.add(cardType);
    }

    public Set<CardType> getGrantedCardTypes() {
        return grantedCardTypes;
    }

    public void setGrantedCardTypes(Collection<CardType> cardTypes) {
        grantedCardTypes.clear();
        grantedCardTypes.addAll(cardTypes);
    }

    public void removeKeyword(Keyword keyword) {
        if (layeredOutputsSuppressed) return;
        removedKeywords.add(keyword);
    }

    public Set<Keyword> getRemovedKeywords() {
        return removedKeywords;
    }

    public boolean isColorOverriding() {
        return colorOverriding;
    }

    public void setColorOverriding(boolean colorOverriding) {
        if (layeredOutputsSuppressed) return;
        this.colorOverriding = colorOverriding;
    }

    public boolean isCardTypeOverriding() {
        return cardTypeOverriding;
    }

    public void setCardTypeOverriding(boolean cardTypeOverriding) {
        this.cardTypeOverriding = cardTypeOverriding;
    }

    public boolean isBasePTOverridden() {
        return basePTOverridden;
    }

    public Integer getBasePowerOverride() {
        return basePowerOverride;
    }

    public Integer getBaseToughnessOverride() {
        return baseToughnessOverride;
    }

    public void setBasePTOverride(int power, int toughness) {
        setBasePTOverride(Integer.valueOf(power), Integer.valueOf(toughness));
    }

    public void setBasePTOverride(Integer power, Integer toughness) {
        this.basePTOverridden = true;
        this.basePowerOverride = power;
        this.baseToughnessOverride = toughness;
    }

    public boolean isLosesAllAbilities() {
        return losesAllAbilities;
    }

    public void setLosesAllAbilities(boolean losesAllAbilities) {
        if (layeredOutputsSuppressed) return;
        this.losesAllAbilities = losesAllAbilities;
    }

    public boolean isLosesAllNonManaAbilities() {
        return losesAllNonManaAbilities;
    }

    public void setLosesAllNonManaAbilities(boolean losesAllNonManaAbilities) {
        if (layeredOutputsSuppressed) return;
        this.losesAllNonManaAbilities = losesAllNonManaAbilities;
    }

    public boolean isTurnFaceUpPrevented() {
        return turnFaceUpPrevented;
    }

    public void setTurnFaceUpPrevented(boolean turnFaceUpPrevented) {
        this.turnFaceUpPrevented = turnFaceUpPrevented;
    }
}

