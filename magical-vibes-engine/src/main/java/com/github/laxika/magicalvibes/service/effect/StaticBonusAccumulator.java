package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.SaturatingMath;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService.StaticBonus;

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
    private int creatureCount = 1;
    private final Set<Keyword> keywords = new HashSet<>();
    private final Set<CardColor> protectionColors = EnumSet.noneOf(CardColor.class);
    private boolean animatedCreature;
    private boolean tokenized;
    private boolean selfBecomeCreature;
    private final List<ActivatedAbility> grantedActivatedAbilities = new ArrayList<>();
    private final List<Long> grantedActivatedAbilityTimestamps = new ArrayList<>();
    /**
     * The timestamps are hash maps: the layered pass makes an accumulator per effect and permanent, most stay empty, and
     * an empty {@code EnumMap} still holds a slot for every constant.
     */
    private final Map<Keyword, Long> keywordTimestamps = new HashMap<>();
    private final Map<Keyword, Long> removedKeywordTimestamps = new HashMap<>();
    private final Map<CardColor, Long> protectionTimestamps = new HashMap<>();
    private final List<CardEffect> grantedEffects = new ArrayList<>();
    private final List<Long> grantedEffectTimestamps = new ArrayList<>();
    private final List<CardEffect> nonAbilityEffects = new ArrayList<>();
    private final Set<CardColor> grantedColors = EnumSet.noneOf(CardColor.class);
    private final List<CardSubtype> grantedSubtypes = new ArrayList<>();
    private final Set<CardType> grantedCardTypes = EnumSet.noneOf(CardType.class);
    private final Set<CardSupertype> grantedSupertypes = EnumSet.noneOf(CardSupertype.class);
    private final Set<Keyword> removedKeywords = new HashSet<>();
    private boolean colorOverriding;
    private boolean subtypeOverriding;
    private boolean landSubtypeOverriding;
    private boolean cardTypeOverriding;
    private boolean basePTOverridden;
    private Integer basePowerOverride;
    private Integer baseToughnessOverride;
    private boolean losesAllAbilities;
    private boolean losesAllNonManaAbilities;
    private boolean turnFaceUpPrevented;
    private int devotionBonus;
    /**
     * While {@code true}, layer 5/6 outputs (colors, keywords, keyword removals, ability loss,
     * protection, granted abilities/effects) are discarded: the CR 613 layered pass already
     * applied the current effect's color/ability contribution in timestamp order, and only the
     * handler's other-layer outputs (7c power/toughness, 7b base P/T) may land here. Toggled by
     * the static-bonus assembly around handlers whose effect instance the pass manages.
     */
    private boolean layeredOutputsSuppressed;

    public void setLayeredOutputsSuppressed(boolean layeredOutputsSuppressed) {
        this.layeredOutputsSuppressed = layeredOutputsSuppressed;
    }

    /**
     * The timestamp of the static abilities whose handlers run next (CR 613.7a: their source's), given to each ability
     * they grant or remove, so that the assembly orders it against the layered pass's removals and grants (CR 613.7);
     * {@code null} when the assembly doesn't know it.
     */
    private Long grantTimestamp;

    public void setGrantTimestamp(Long grantTimestamp) {
        this.grantTimestamp = grantTimestamp;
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
        stamp(keywordTimestamps, keyword);
    }

    public void addKeywords(Set<Keyword> keywords) {
        if (layeredOutputsSuppressed) return;
        this.keywords.addAll(keywords);
        keywords.forEach(keyword -> stamp(keywordTimestamps, keyword));
    }

    /** Records the timestamp of the running grant or removal, the latest one where several name the same key. */
    private <K> void stamp(Map<K, Long> timestamps, K key) {
        if (grantTimestamp != null) {
            timestamps.merge(key, grantTimestamp, Math::max);
        }
    }

    /**
     * The latest timestamp among the grants of {@code keyword}: one with no known timestamp counts as the latest of
     * all, as no removal is known to follow it.
     */
    public long keywordTimestamp(Keyword keyword) {
        return keywordTimestamps.getOrDefault(keyword, Long.MAX_VALUE);
    }

    /** As {@link #keywordTimestamp}, for the removals of {@code keyword}. */
    public long removedKeywordTimestamp(Keyword keyword) {
        return removedKeywordTimestamps.getOrDefault(keyword, Long.MAX_VALUE);
    }

    /** As {@link #keywordTimestamp}, for the grants of protection from {@code color}. */
    public long protectionTimestamp(CardColor color) {
        return protectionTimestamps.getOrDefault(color, Long.MAX_VALUE);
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

    public void setCreatureCount(int creatureCount) {
        this.creatureCount = Math.max(this.creatureCount, creatureCount);
    }

    public int getCreatureCount() {
        return creatureCount;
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
        colors.forEach(color -> stamp(protectionTimestamps, color));
    }

    public Set<CardColor> getProtectionColors() {
        return protectionColors;
    }

    public void addActivatedAbility(ActivatedAbility ability) {
        if (layeredOutputsSuppressed) return;
        grantedActivatedAbilities.add(ability);
        grantedActivatedAbilityTimestamps.add(grantTimestamp);
    }

    /** The timestamp of each of {@link #getGrantedActivatedAbilities()}, in the same order ({@code null}: unknown). */
    public List<Long> getGrantedActivatedAbilityTimestamps() {
        return grantedActivatedAbilityTimestamps;
    }

    public List<ActivatedAbility> getGrantedActivatedAbilities() {
        return grantedActivatedAbilities;
    }

    public void addGrantedEffect(CardEffect effect) {
        if (layeredOutputsSuppressed) return;
        grantedEffects.add(effect);
        grantedEffectTimestamps.add(grantTimestamp);
    }

    public List<CardEffect> getGrantedEffects() {
        return grantedEffects;
    }

    /**
     * The timestamp of each of {@link #getGrantedEffects()}, in the same order: its grant's, or {@code null} when it is
     * unknown, so that an effect making the permanent lose its abilities removes it whatever its timestamp.
     */
    public List<Long> getGrantedEffectTimestamps() {
        return grantedEffectTimestamps;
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

    public void addGrantedSupertype(CardSupertype supertype) {
        grantedSupertypes.add(supertype);
    }

    public Set<CardSupertype> getGrantedSupertypes() {
        return grantedSupertypes;
    }

    public void removeKeyword(Keyword keyword) {
        if (layeredOutputsSuppressed) return;
        removedKeywords.add(keyword);
        stamp(removedKeywordTimestamps, keyword);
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

    public boolean isSubtypeOverriding() {
        return subtypeOverriding;
    }

    public void setSubtypeOverriding(boolean subtypeOverriding) {
        this.subtypeOverriding = subtypeOverriding;
    }

    public boolean isLandSubtypeOverriding() {
        return landSubtypeOverriding;
    }

    public void setLandSubtypeOverriding(boolean landSubtypeOverriding) {
        this.landSubtypeOverriding = landSubtypeOverriding;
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

    /**
     * Builds a {@link StaticBonus} from this accumulator's state.
     *
     * @param finalPower     the computed power (accumulator power + any external adjustments)
     * @param finalToughness the computed toughness (accumulator toughness + any external adjustments)
     * @param animated       whether the target should be treated as an animated creature
     */
    public StaticBonus toStaticBonus(int finalPower, int finalToughness, boolean animated) {
        return new StaticBonus(
                finalPower, finalToughness, keywords, protectionColors, Set.of(), false,
                animated, creatureCount, grantedActivatedAbilities, grantedEffects,
                grantedColors, grantedSubtypes, grantedCardTypes, grantedSupertypes, colorOverriding,
                subtypeOverriding, landSubtypeOverriding, cardTypeOverriding, removedKeywords,
                basePTOverridden, basePowerOverride != null ? basePowerOverride : 0,
                baseToughnessOverride != null ? baseToughnessOverride : 0, losesAllAbilities,
                losesAllNonManaAbilities, false, name, turnFaceUpPrevented, tokenized);
    }
}

