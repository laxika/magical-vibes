package com.github.laxika.magicalvibes.model.layer;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.SaturatingMath;
import com.github.laxika.magicalvibes.model.effect.BlockabilityRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.CantHaveOrGainKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromPermanentsMatchingEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionGrantingEffect;
import com.github.laxika.magicalvibes.model.effect.TargetingRestrictionEffect;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.ListIterator;
import java.util.UUID;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The mutable working copy of one permanent's characteristics used during the CR 613 layered
 * pass (see {@code agent-docs/LAYER_SYSTEM.md}). One instance per permanent is seeded from the
 * post-copy card (layer 1 already applied to the card identity) plus the permanent's persistent
 * one-shot grants and counters, then mutated layer by layer (L2..L7d) across the whole
 * battlefield. Predicates evaluated while applying layer N read these states as of the layers
 * already applied.
 *
 * <p>Overrides ("becomes a Treefolk", "becomes blue") simply clear the relevant collection
 * before adding — there is no separate "was overridden" flag.
 */
@Getter
public class CharacteristicState {

    private static final Set<Keyword> TRIGGER_INSTANCE_KEYWORDS =
            EnumSet.of(Keyword.PERSIST, Keyword.UNDYING, Keyword.EXALTED, Keyword.DETHRONE, Keyword.BATTLE_CRY,
                    Keyword.DOUBLE_TEAM, Keyword.EVOLVE, Keyword.PROWESS, Keyword.INCREMENT, Keyword.TRAINING);

    private String name;
    private final Set<CardType> cardTypes = EnumSet.noneOf(CardType.class);
    private boolean cardTypesOverridden;
    private final Set<CardSupertype> supertypes = EnumSet.noneOf(CardSupertype.class);
    /** Ordered, as printed subtypes are (CR 205.3). */
    private final List<CardSubtype> subtypes = new ArrayList<>();
    /**
     * The subtypes removed because the object lost the card types they are correlated with, each with those card
     * types. They are gone only while the card type is (CR 205.1a): an effect that gives it back brings them back.
     */
    @Getter(AccessLevel.NONE)
    private final Map<CardSubtype, Set<CardType>> subtypesOfLostCardTypes = new LinkedHashMap<>();
    /** Always a set: the layer engine works on color sets even though {@link Card} holds one color. */
    private final Set<CardColor> colors = EnumSet.noneOf(CardColor.class);
    /** True once a layer-5 color-setting effect ("becomes red", CR 105.3) replaced the colors. */
    private boolean colorsOverridden;
    /** The colors the state was seeded with (natural + persistent grants + legacy animation),
     *  snapshotted by {@link #snapshotSeededCharacteristics()} before layer 5 runs so the query
     *  layer can report additive color grants as the difference from this baseline. */
    private final Set<CardColor> seededColors = EnumSet.noneOf(CardColor.class);
    private final Set<Keyword> keywords = new HashSet<>();
    private int flankingInstances;
    private int meleeInstances;
    /**
     * Stackable-trigger keywords (persist, undying, evolve, prowess, increment, …) each trigger once per instance the
     * object has.
     */
    private final Map<Keyword, Integer> triggerKeywordInstances = new EnumMap<>(Keyword.class);
    private boolean seeded;
    /**
     * Keywords an effect says this permanent can't have (CR 113.11). The restriction is a stated quality, not an
     * ability (CR 113.12), so losing abilities doesn't lift it.
     */
    private final Set<Keyword> blockedKeywords = new HashSet<>();
    /** The keywords the state was seeded with (printed + persistent one-shot grants),
     *  snapshotted by {@link #snapshotSeededCharacteristics()} before layer 6 runs. */
    private final Set<Keyword> seededKeywords = new HashSet<>();
    /** The keywords the object's own rules text gives it, before anything its card perpetually gained. */
    @Getter(AccessLevel.NONE)
    private final Set<Keyword> printedKeywords = EnumSet.noneOf(Keyword.class);
    /** The keywords the object's card perpetually gained. */
    @Getter(AccessLevel.NONE)
    private final Set<Keyword> perpetualKeywords = EnumSet.noneOf(Keyword.class);
    /** The colors the object's own rules text gives it protection from. */
    @Getter(AccessLevel.NONE)
    private final Set<CardColor> printedProtectionColors = EnumSet.noneOf(CardColor.class);
    /** Whether {@link #snapshotPrintedTriggerKeywords()} recorded the printed abilities. */
    @Getter(AccessLevel.NONE)
    private boolean printedAbilitiesRecorded;
    /**
     * The latest timestamp at which a layer-6 effect gave the object each keyword (CR 613.7). A hash map, as the other
     * timestamps are: most states stay without any, and an empty {@code EnumMap} still holds a slot for every constant.
     */
    @Getter(AccessLevel.NONE)
    private final Map<Keyword, Long> keywordGrantTimestamps = new HashMap<>();
    /** The latest timestamp at which a layer-6 effect removed each keyword ("loses flying"). */
    @Getter(AccessLevel.NONE)
    private final Map<Keyword, Long> keywordRemovalTimestamps = new HashMap<>();
    /** The latest timestamp at which a layer-6 effect removed every landwalk ability. */
    @Getter(AccessLevel.NONE)
    private long landwalkRemovalTimestamp = Long.MIN_VALUE;
    /** The latest timestamp at which a layer-6 effect removed protection from each color. */
    @Getter(AccessLevel.NONE)
    private final Map<CardColor, Long> protectionRemovalTimestamps = new HashMap<>();
    /** The timestamp each granted static effect was given at, by identity. */
    @Getter(AccessLevel.NONE)
    private final Map<CardEffect, Long> staticEffectTimestamps = new IdentityHashMap<>();
    /** Protection-from-color abilities (own printed protection plus layer-6 grants). */
    private final Set<CardColor> protectionColors = EnumSet.noneOf(CardColor.class);
    /** Colors from which protection has been removed by a later layer-6 effect. */
    private final Set<CardColor> removedProtectionColors = EnumSet.noneOf(CardColor.class);
    /**
     * Whether a layer-6 "loses all protection" effect removed the object's own (printed) protection abilities. The
     * object has them before any effect applies, so a removal with any timestamp removes them and no later effect
     * gives them back; protection a later effect grants is a new ability, kept in the granted state.
     */
    private boolean printedProtectionRemoved;
    private final List<ActivatedAbility> grantedActivatedAbilities = new ArrayList<>();
    private final List<CardEffect> grantedStaticEffects = new ArrayList<>();
    /** Granted effects that are rules restrictions rather than abilities; they survive "loses all abilities". */
    private final Set<CardEffect> nonAbilityEffects = Collections.newSetFromMap(new IdentityHashMap<>());
    @Setter private int basePower;
    @Setter private int baseToughness;
    /** Additive layer-7c contribution (boosts and +1/+1 / -1/-1 counters). */
    @Setter private int powerDelta;
    @Setter private int toughnessDelta;
    /** Number of layer-7d switches applied; an odd count means P/T are swapped. */
    private int switchCount;
    /** True once an effect has made the permanent a token (Intangible Vibes). */
    @Setter private boolean tokenized;
    /** True once a "loses all abilities" effect has been applied in layer 6. */
    private boolean losesAllAbilities;
    /** CR 613.7 timestamp of the lose-all effect; only meaningful while {@link #losesAllAbilities}. */
    private long losesAllAbilitiesTimestamp;
    /** True once a layer-6 effect has removed all non-mana abilities. */
    private boolean losesAllNonManaAbilities;
    /** Timestamp of the non-mana ability removal. */
    private long losesAllNonManaAbilitiesTimestamp;
    /** True when the permanent is prohibited from gaining any abilities. */
    private boolean abilityGainProhibited;
    /**
     * True once a land-type-setting effect (Blood Moon, Sea's Claim, ...) removed the object's
     * printed abilities as part of setting its land types (CR 305.7). Unlike
     * {@link #losesAllAbilities} this happens in layer 4, so the object's own static-slot
     * effects stop existing for every later layer (and for later layer-4 applications —
     * CR 613.8 dependency ordering); externally granted abilities are unaffected.
     */
    private boolean printedAbilitiesRemoved;

    /**
     * Seeds the state from the permanent's post-copy card and the counters and designations stored on the
     * {@link Permanent}. The types, colours, keywords and abilities an effect gives it are NOT seeded: those are
     * floating continuous effects applied during the pass at their own timestamps.
     */
    public CharacteristicState(Card card, Permanent permanent) {
        this.name = permanent.isFaceDown() ? null : card.getName();
        if (permanent.isFaceDown()) {
            this.cardTypes.addAll(permanent.getFaceDownCardTypes());
        } else {
            // Null-tolerant like the color/P/T seeding below: bare test cards carry only a name.
            if (card.getType() != null) {
                this.cardTypes.add(card.getType());
            }
            this.cardTypes.addAll(card.getAdditionalTypes());
        }
        if (!permanent.isFaceDown()) {
            this.supertypes.addAll(card.getSupertypes());
            this.subtypes.addAll(card.getSubtypes());
        } else {
            this.subtypes.addAll(permanent.getFaceDownSubtypes());
        }
        // Seed every intrinsic color: a multicolored card ({W/U} hybrid) is all of its colors,
        // not just the first. Legacy animation/awakening/override colors replace this baseline in
        // LayerSystemService.seedLegacyColorAndAbilityState.
        if (!permanent.isFaceDown()) {
            if (card.getColors() != null && !card.getColors().isEmpty()) {
                this.colors.addAll(card.getColors());
            } else if (card.getColor() != null) {
                this.colors.add(card.getColor());
            }
        }
        if (!permanent.isFaceDown()) {
            this.keywords.addAll(card.getKeywords());
            this.meleeInstances = keywords.contains(Keyword.MELEE) ? 1 : 0;
            // Dash's (CR 702.109a, read from the post-copy card) and blitz's (CR 702.152a) own static ability.
            if (permanent.isDashCostPaid() && card.getKeywords().contains(Keyword.DASH)
                    || permanent.isBlitzCostPaid()) {
                this.keywords.add(Keyword.HASTE);
            }
        }
        this.basePower = permanent.isFaceDown() ? permanent.getFaceDownPower()
                : card.getPower() != null ? card.getPower() : 0;
        this.baseToughness = permanent.isFaceDown() ? permanent.getFaceDownToughness()
                : card.getToughness() != null ? card.getToughness() : 0;
        // +2/+2 counters (e.g. Dwarven Armory) add two to both power and toughness.
        int counterDelta = permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)
                - permanent.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)
                + 2 * permanent.getCounterCount(CounterType.PLUS_TWO_PLUS_TWO);
        int plusOnePlusTwo = permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_TWO);
        // +1/+0 counters (e.g. Clockwork Beast) add power only; -1/-0 (Jabari's Influence) subtract
        // power only.
        // -2/-1 counters (Contagion) subtract two power and one toughness.
        int minusTwoMinusOne = permanent.getCounterCount(CounterType.MINUS_TWO_MINUS_ONE);
        int minusTwoMinusTwo = permanent.getCounterCount(CounterType.MINUS_TWO_MINUS_TWO);
        this.powerDelta = counterDelta + plusOnePlusTwo + permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ZERO)
                - permanent.getCounterCount(CounterType.MINUS_ONE_MINUS_ZERO)
                - 2 * minusTwoMinusOne
                - 2 * minusTwoMinusTwo
                + 2 * permanent.getCounterCount(CounterType.PLUS_TWO_PLUS_ZERO);
        // +0/+1 counters (e.g. Sacred Boon) add toughness only; -0/-1 (Essence Flare) and
        // -0/-2 (Greater Werewolf / Spirit Shackle) subtract toughness only.
        this.toughnessDelta = counterDelta + 2 * plusOnePlusTwo + permanent.getCounterCount(CounterType.PLUS_ZERO_PLUS_ONE)
                - permanent.getCounterCount(CounterType.MINUS_ZERO_MINUS_ONE)
                - 2 * permanent.getCounterCount(CounterType.MINUS_ZERO_MINUS_TWO)
                - minusTwoMinusOne
                - 2 * minusTwoMinusTwo
                + 2 * permanent.getCounterCount(CounterType.PLUS_ZERO_PLUS_TWO);
    }

    /**
     * Copy constructor for CR 613.8 dependency trials: the layer engine copies the in-progress
     * states, trial-applies effects onto the copies, and discards them. Copies every field
     * directly (no mutator calls — subclasses may instrument the mutators).
     */
    public CharacteristicState(CharacteristicState source) {
        this.name = source.name;
        this.cardTypes.addAll(source.cardTypes);
        this.cardTypesOverridden = source.cardTypesOverridden;
        this.supertypes.addAll(source.supertypes);
        this.subtypes.addAll(source.subtypes);
        this.subtypesOfLostCardTypes.putAll(source.subtypesOfLostCardTypes);
        this.colors.addAll(source.colors);
        this.colorsOverridden = source.colorsOverridden;
        this.seededColors.addAll(source.seededColors);
        this.keywords.addAll(source.keywords);
        this.flankingInstances = source.flankingInstances;
        this.meleeInstances = source.meleeInstances;
        this.triggerKeywordInstances.putAll(source.triggerKeywordInstances);
        this.seeded = source.seeded;
        this.blockedKeywords.addAll(source.blockedKeywords);
        this.seededKeywords.addAll(source.seededKeywords);
        this.printedKeywords.addAll(source.printedKeywords);
        this.perpetualKeywords.addAll(source.perpetualKeywords);
        this.printedProtectionColors.addAll(source.printedProtectionColors);
        this.printedAbilitiesRecorded = source.printedAbilitiesRecorded;
        this.keywordGrantTimestamps.putAll(source.keywordGrantTimestamps);
        this.keywordRemovalTimestamps.putAll(source.keywordRemovalTimestamps);
        this.landwalkRemovalTimestamp = source.landwalkRemovalTimestamp;
        this.protectionRemovalTimestamps.putAll(source.protectionRemovalTimestamps);
        this.staticEffectTimestamps.putAll(source.staticEffectTimestamps);
        this.protectionColors.addAll(source.protectionColors);
        this.removedProtectionColors.addAll(source.removedProtectionColors);
        this.printedProtectionRemoved = source.printedProtectionRemoved;
        this.grantedActivatedAbilities.addAll(source.grantedActivatedAbilities);
        this.grantedStaticEffects.addAll(source.grantedStaticEffects);
        this.nonAbilityEffects.addAll(source.nonAbilityEffects);
        this.basePower = source.basePower;
        this.baseToughness = source.baseToughness;
        this.powerDelta = source.powerDelta;
        this.toughnessDelta = source.toughnessDelta;
        this.switchCount = source.switchCount;
        this.tokenized = source.tokenized;
        this.losesAllAbilities = source.losesAllAbilities;
        this.losesAllAbilitiesTimestamp = source.losesAllAbilitiesTimestamp;
        this.losesAllNonManaAbilities = source.losesAllNonManaAbilities;
        this.losesAllNonManaAbilitiesTimestamp = source.losesAllNonManaAbilitiesTimestamp;
        this.abilityGainProhibited = source.abilityGainProhibited;
        this.printedAbilitiesRemoved = source.printedAbilitiesRemoved;
    }

    // --- Layer 3 (text) ---

    public void setName(String name) {
        this.name = name;
    }

    // --- Layer 4 (types) ---

    public void addCardType(CardType type) {
        cardTypes.add(type);
        restoreSubtypesOfRegainedCardTypes();
    }

    public void removeCardType(CardType type) {
        cardTypes.remove(type);
    }

    /** "Is a [card type]" override: replaces all card types (e.g. Imprisoned in the Moon). */
    public void overrideCardTypes(Collection<CardType> replacement) {
        cardTypes.clear();
        cardTypes.addAll(replacement);
        this.cardTypesOverridden = true;
        restoreSubtypesOfRegainedCardTypes();
    }

    /**
     * Removes the subtypes matching the filter if the object has none of the card types they are correlated with
     * (CR 205.1a, 205.3d). They come back as soon as it has one of them again, unless an effect that sets that class
     * of subtypes applies in between.
     */
    public void removeSubtypesWithoutCardType(Set<CardType> correlated, Predicate<CardSubtype> filter) {
        if (!Collections.disjoint(cardTypes, correlated)) {
            return;
        }
        subtypes.removeIf(subtype -> {
            if (!filter.test(subtype)) {
                return false;
            }
            subtypesOfLostCardTypes.put(subtype, correlated);
            return true;
        });
    }

    private void restoreSubtypesOfRegainedCardTypes() {
        subtypesOfLostCardTypes.entrySet().removeIf(lost -> {
            if (Collections.disjoint(cardTypes, lost.getValue())) {
                return false;
            }
            if (!subtypes.contains(lost.getKey())) {
                subtypes.add(lost.getKey());
            }
            return true;
        });
    }

    public void addSupertype(CardSupertype supertype) {
        supertypes.add(supertype);
    }

    public void removeSupertype(CardSupertype supertype) {
        supertypes.remove(supertype);
    }

    public void addSubtype(CardSubtype subtype) {
        if (!subtypes.contains(subtype)) {
            subtypes.add(subtype);
        }
    }

    /** "Becomes a [subtype]" override: replaces the existing subtypes (e.g. Lignify). */
    public void overrideSubtypes(Collection<CardSubtype> replacement) {
        subtypes.clear();
        subtypesOfLostCardTypes.clear();
        for (CardSubtype subtype : replacement) {
            addSubtype(subtype);
        }
    }

    /**
     * Removes every subtype matching the filter. Type-setting effects use this to clear one
     * type class (creature types, land types) before adding the new type — the classification
     * of subtypes into classes lives in the engine, not here.
     */
    public void removeSubtypesIf(Predicate<CardSubtype> filter) {
        subtypes.removeIf(filter);
        subtypesOfLostCardTypes.keySet().removeIf(filter);
    }

    /**
     * Snapshots the seeded (pre-layer-5/6) colors and keywords so the query layer can later
     * distinguish granted characteristics from the baseline. Called by the layer engine once
     * seeding (constructor values plus engine-side legacy transient state) is complete.
     */
    public void snapshotSeededCharacteristics() {
        flankingInstances = keywords.contains(Keyword.FLANKING) ? 1 : 0;
        seeded = true;
        seededColors.clear();
        seededColors.addAll(colors);
        seededKeywords.clear();
        seededKeywords.addAll(keywords);
    }

    /**
     * Records the object's printed keywords and protection, and counts its printed persist / undying abilities as one
     * instance each. Called before the
     * legacy one-shot keyword buckets are seeded: those buckets mirror grants that are also replayed as
     * floating effects, which count their own instance, so counting the bucket here would double it.
     */
    public void snapshotPrintedTriggerKeywords() {
        printedKeywords.addAll(keywords);
        printedProtectionColors.addAll(protectionColors);
        printedAbilitiesRecorded = true;
        triggerKeywordInstances.clear();
        for (Keyword keyword : TRIGGER_INSTANCE_KEYWORDS) {
            if (keywords.contains(keyword)) {
                triggerKeywordInstances.put(keyword, 1);
            }
        }
    }

    /**
     * Adds extra instances of a stackable-trigger keyword a card perpetually gained while it already had
     * it. Called during seeding, after the card's own and perpetual keywords are in place.
     */
    public void addPerpetualTriggerKeywordInstances(Keyword keyword, int extra) {
        if (TRIGGER_INSTANCE_KEYWORDS.contains(keyword) && keywords.contains(keyword)) {
            triggerKeywordInstances.merge(keyword, 1 + extra, (current, added) -> Math.max(1, current) + extra);
        }
    }

    // --- Layer 5 (colors) ---

    public void addColor(CardColor color) {
        colors.add(color);
    }

    /**
     * Replaces the colors during seeding (legacy animation state that predates the layered
     * pass) WITHOUT marking a layer-5 override — {@link #isColorsOverridden()} must only report
     * actual layer-5 setting effects.
     */
    public void replaceSeedColors(Collection<CardColor> replacement) {
        colors.clear();
        colors.addAll(replacement);
    }

    /** "Becomes [color]" override: replaces the existing colors (e.g. Incite, Nim Deathmantle). */
    public void overrideColors(Collection<CardColor> replacement) {
        colors.clear();
        colors.addAll(replacement);
        this.colorsOverridden = true;
    }

    // --- Layer 6 (abilities) ---

    public void addKeyword(Keyword keyword) {
        if (abilityGainProhibited) return;
        if (!blockedKeywords.contains(keyword)) {
            if (seeded && keyword == Keyword.FLANKING) flankingInstances++;
            if (seeded && keyword == Keyword.MELEE) meleeInstances++;
            countTriggerKeywordInstance(keyword);
            keywords.add(keyword);
        }
    }

    public void addKeywords(Collection<Keyword> granted) {
        if (abilityGainProhibited) return;
        if (printedAbilitiesRecorded && !seeded) {
            perpetualKeywords.addAll(granted);
        }
        for (Keyword keyword : granted) {
            if (!blockedKeywords.contains(keyword)) {
                if (seeded && keyword == Keyword.FLANKING) {
                    flankingInstances++;
                }
                if (seeded && keyword == Keyword.MELEE) meleeInstances++;
                countTriggerKeywordInstance(keyword);
                keywords.add(keyword);
            }
        }
    }

    /** {@link #addKeywords(Collection)} by an effect with the given timestamp. */
    public void addKeywords(Collection<Keyword> granted, long timestamp) {
        granted.forEach(keyword -> keywordGrantTimestamps.merge(keyword, timestamp, Math::max));
        addKeywords(granted);
    }

    private void countTriggerKeywordInstance(Keyword keyword) {
        if (seeded && TRIGGER_INSTANCE_KEYWORDS.contains(keyword)) {
            triggerKeywordInstances.merge(keyword, 1, Integer::sum);
        }
    }

    /** How many separate instances of the keyword the object currently has (0 when it lacks it). */
    public int triggerKeywordInstances(Keyword keyword) {
        return triggerKeywordInstances.getOrDefault(keyword, 0);
    }

    public void removeKeyword(Keyword keyword) {
        if (keyword == Keyword.FLANKING) flankingInstances = 0;
        if (keyword == Keyword.MELEE) meleeInstances = 0;
        triggerKeywordInstances.remove(keyword);
        keywords.remove(keyword);
        removeGrantedAbilitiesOfKeyword(keyword);
    }

    /**
     * Loses every landwalk ability (CR 702.14a) by an effect with timestamp {@code timestamp}: the landwalk keywords
     * and each granted static ability that is landwalk without being a keyword ("snow swampwalk", "nonbasic
     * landwalk"). The object's own such static abilities are its card's, which the block rules skip.
     */
    public void removeLandwalk(long timestamp) {
        Keyword.LANDWALK_MAP.keySet().forEach(landwalk -> removeKeyword(landwalk, timestamp));
        landwalkRemovalTimestamp = Math.max(landwalkRemovalTimestamp, timestamp);
        grantedStaticEffects.removeIf(CharacteristicState::isLandwalk);
    }

    /** Whether a landwalk ability granted at {@code timestamp} outlasts the effects that removed landwalk (CR 613.7). */
    public boolean keepsLandwalkGrantedAt(Long timestamp) {
        return landwalkRemovalTimestamp == Long.MIN_VALUE || timestamp != null && timestamp >= landwalkRemovalTimestamp;
    }

    /** Whether {@code effect} is a landwalk ability that is no keyword (CR 702.14a). */
    public static boolean isLandwalk(CardEffect effect) {
        return effect instanceof BlockabilityRestrictionEffect restriction
                && restriction.unblockableIfDefenderControlsIsLandwalk();
    }

    /**
     * Removes each granted ability that is an instance or a variant of {@code removed} without being stored as the
     * keyword (CR 113.10b): a granted ward is its triggered ability, and "hexproof from [quality]" is a hexproof
     * ability (CR 702.11e).
     */
    private void removeGrantedAbilitiesOfKeyword(Keyword removed) {
        if (removed == Keyword.WARD) {
            grantedStaticEffects.removeIf(CharacteristicState::isWard);
        } else if (removed == Keyword.HEXPROOF) {
            grantedStaticEffects.removeIf(CharacteristicState::isHexproofVariant);
        }
    }

    /** Whether {@code effect} is a "hexproof from [quality]" ability, which is a hexproof ability (CR 702.11d). */
    public static boolean isHexproofVariant(CardEffect effect) {
        return effect instanceof TargetingRestrictionEffect restriction && restriction.hexproofLike();
    }

    private static boolean isWard(CardEffect effect) {
        return effect instanceof GrantTriggeredAbilityEffect grant && grant.grantsWard();
    }

    /** {@link #removeKeyword(Keyword)} by an effect with the given timestamp. */
    public void removeKeyword(Keyword keyword, long timestamp) {
        keywordRemovalTimestamps.merge(keyword, timestamp, Math::max);
        removeKeyword(keyword);
    }

    /**
     * Whether an ability granted to the object at {@code grantTimestamp} is still its own: a "loses all abilities"
     * effect removes only those granted before it, a "loses all abilities except mana abilities" effect keeps the
     * activated mana abilities (CR 613.7). A grant with no known timestamp counts as older than any removal.
     */
    public boolean keepsAbilityGrantedAt(Long grantTimestamp, boolean manaAbility) {
        if (losesAllAbilities && (grantTimestamp == null || grantTimestamp < losesAllAbilitiesTimestamp)) {
            return false;
        }
        return !losesAllNonManaAbilities || manaAbility
                || grantTimestamp != null && grantTimestamp >= losesAllNonManaAbilitiesTimestamp;
    }

    /**
     * Whether {@code keyword} granted to the object at {@code grantTimestamp} outside the layered pass is still its
     * own after the pass's effects that remove all abilities or that keyword (CR 613.7), or that say the object can't
     * have it (CR 113.11).
     */
    public boolean keepsKeywordGrantedAt(Keyword keyword, long grantTimestamp) {
        Long removed = keywordRemovalTimestamps.get(keyword);
        return !blockedKeywords.contains(keyword) && keepsAbilityGrantedAt(grantTimestamp, false)
                && (removed == null || grantTimestamp >= removed);
    }

    /** As {@link #keepsKeywordGrantedAt}, for protection from {@code color}. */
    public boolean keepsProtectionGrantedAt(CardColor color, long grantTimestamp) {
        Long removed = protectionRemovalTimestamps.get(color);
        return keepsAbilityGrantedAt(grantTimestamp, false) && (removed == null || grantTimestamp >= removed);
    }

    /** Whether an effect of the pass gave the object {@code keyword} later than {@code timestamp}. */
    public boolean gainedKeywordAfter(Keyword keyword, long timestamp) {
        Long granted = keywordGrantTimestamps.get(keyword);
        return granted != null && granted > timestamp;
    }

    /**
     * Whether an effect removed {@code keyword} from the object, so that the ability its card prints is gone. An
     * object has its printed abilities before any effect applies, so nothing gives that instance back. An effect that
     * says the object can't have the keyword removes it too (CR 113.11).
     */
    public boolean isPrintedKeywordRemoved(Keyword keyword) {
        return keywordRemovalTimestamps.containsKey(keyword) || blockedKeywords.contains(keyword);
    }

    /** Applies a keyword restriction and removes the keyword already present, if any. */
    public void blockKeyword(Keyword keyword) {
        if (keyword == Keyword.FLANKING) flankingInstances = 0;
        if (keyword == Keyword.MELEE) meleeInstances = 0;
        triggerKeywordInstances.remove(keyword);
        blockedKeywords.add(keyword);
        keywords.remove(keyword);
        removeGrantedAbilitiesOfKeyword(keyword);
    }

    public void addProtectionColors(Collection<CardColor> colors) {
        if (abilityGainProhibited) return;
        removedProtectionColors.removeAll(colors);
        protectionColors.addAll(colors);
    }

    public void removeProtectionColors(Collection<CardColor> colors) {
        protectionColors.removeAll(colors);
        removedProtectionColors.addAll(colors);
        for (ListIterator<CardEffect> granted = grantedStaticEffects.listIterator(); granted.hasNext(); ) {
            if (granted.next() instanceof ProtectionFromColorsEffect protection
                    && !Collections.disjoint(protection.colors(), colors) && !nonAbilityEffects.contains(protection)) {
                // "Protection from black and from red" is two abilities (CR 702.16g): only the one named goes.
                Set<CardColor> kept = new HashSet<>(protection.colors());
                kept.removeAll(colors);
                if (kept.isEmpty()) {
                    granted.remove();
                } else {
                    CardEffect rest = protection.withColors(Set.copyOf(kept));
                    staticEffectTimestamps.put(rest, staticEffectTimestamp(protection));
                    granted.set(rest);
                }
            }
        }
    }

    /** {@link #removeProtectionColors(Collection)} by an effect with the given timestamp. */
    public void removeProtectionColors(Collection<CardColor> colors, long timestamp) {
        colors.forEach(color -> protectionRemovalTimestamps.merge(color, timestamp, Math::max));
        removeProtectionColors(colors);
    }

    /** {@link #removeAllProtection()} by an effect with the given timestamp. */
    public void removeAllProtection(long timestamp) {
        for (CardColor color : CardColor.values()) {
            protectionRemovalTimestamps.merge(color, timestamp, Math::max);
        }
        removeAllProtection();
    }

    /**
     * Applies a "loses all protection" effect: removes every protection ability the object has at this point, its
     * own printed ones and those granted so far. Protection granted by a later effect (a later timestamp, CR 613.7)
     * is added afterwards and stays.
     */
    public void removeAllProtection() {
        protectionColors.clear();
        grantedStaticEffects.removeIf(effect -> !nonAbilityEffects.contains(effect) && isProtectionAbility(effect));
        removedProtectionColors.addAll(EnumSet.allOf(CardColor.class));
        printedProtectionRemoved = true;
    }

    private static boolean isProtectionAbility(CardEffect effect) {
        return effect instanceof ProtectionGrantingEffect
                || effect instanceof ProtectionFromPermanentsMatchingEffect;
    }

    public boolean isPrintedProtectionRemoved() {
        return printedProtectionRemoved;
    }

    /** Whether the layer-6 state so far gives this permanent protection from the given color. */
    public boolean hasProtectionColor(CardColor color) {
        return protectionColors.contains(color);
    }

    public void addActivatedAbility(ActivatedAbility ability) {
        if (abilityGainProhibited) return;
        grantedActivatedAbilities.add(ability);
    }

    /** Removes the abilities that {@code sourcePermanentId} granted with the given description. */
    public void removeActivatedAbilitiesGrantedBy(UUID sourcePermanentId, String description) {
        grantedActivatedAbilities.removeIf(ability -> sourcePermanentId.equals(ability.getGrantSourcePermanentId())
                && description.equals(ability.getDescription()));
    }

    public void addStaticEffect(CardEffect effect) {
        if (effect instanceof CantHaveOrGainKeywordEffect) {
            // "Can't have [keyword]" states a quality of the object, however the effect applies it (CR 113.12).
            addNonAbilityEffect(effect);
            return;
        }
        if (abilityGainProhibited) return;
        if (isHexproofVariant(effect) && blockedKeywords.contains(Keyword.HEXPROOF)) return;
        if (isWard(effect)) {
            if (blockedKeywords.contains(Keyword.WARD)) return;
            keywords.add(Keyword.WARD);
        }
        if (effect instanceof ProtectionFromColorsEffect protection && protection.subject() == null) {
            // A new ability, whatever an earlier effect removed (CR 613.7).
            addProtectionColors(protection.colors());
        }
        grantedStaticEffects.add(effect);
    }

    /** {@link #addStaticEffect(CardEffect)} by an effect with the given timestamp. */
    public void addStaticEffect(CardEffect effect, long timestamp) {
        staticEffectTimestamps.put(effect, timestamp);
        if (isWard(effect)) {
            keywordGrantTimestamps.merge(Keyword.WARD, timestamp, Math::max);
        }
        addStaticEffect(effect);
    }

    /** The timestamp the granted static effect {@code effect} was given at, 0 when it is unknown. */
    public long staticEffectTimestamp(CardEffect effect) {
        return staticEffectTimestamps.getOrDefault(effect, 0L);
    }

    /**
     * Applies an effect that removes the static abilities of one kind ("loses 'prevent all damage that would be dealt
     * to it'", "loses all 'bands with other' abilities", CR 613.1f): those of exactly {@code type} granted so far.
     * The object's own abilities of that kind precede every effect, so the effect's readers drop them wherever it
     * applies; abilities granted by a later effect (CR 613.7) are added afterwards and stay.
     */
    public void removeStaticAbilities(Class<? extends CardEffect> type) {
        grantedStaticEffects.removeIf(effect -> !nonAbilityEffects.contains(effect) && effect.getClass() == type);
    }

    /**
     * Adds a rules restriction that is not an ability, so a later "loses all abilities" does not remove it. "Can't
     * have [keyword]" also takes the keyword away and keeps every later effect from adding it (CR 113.11).
     */
    public void addNonAbilityEffect(CardEffect effect) {
        if (effect instanceof CantHaveOrGainKeywordEffect restriction) {
            blockKeyword(restriction.keyword());
        }
        nonAbilityEffects.add(effect);
        grantedStaticEffects.add(effect);
    }

    /**
     * Applies a "loses all abilities" effect: clears every ability accumulated so far (printed
     * and granted, including protection). Grants applied afterwards (later timestamps) stick.
     * The timestamp is kept so layer 7a can suppress the object's own CDAs that were removed
     * here.
     */
    public void loseAllAbilities(long timestamp) {
        flankingInstances = 0;
        meleeInstances = 0;
        triggerKeywordInstances.clear();
        keywords.clear();
        protectionColors.clear();
        grantedActivatedAbilities.clear();
        grantedStaticEffects.removeIf(effect -> !nonAbilityEffects.contains(effect));
        this.losesAllAbilities = true;
        this.losesAllAbilitiesTimestamp = timestamp;
    }

    /** Prevents all later layer-6 ability grants from taking effect. */
    public void preventAbilityGain() {
        this.abilityGainProhibited = true;
    }

    /**
     * Applies an ability-removal effect that preserves activated mana abilities already present.
     * Abilities granted by later timestamps are added normally by the layered pass.
     */
    public void loseAllNonManaAbilities(long timestamp) {
        flankingInstances = 0;
        meleeInstances = 0;
        triggerKeywordInstances.clear();
        keywords.clear();
        protectionColors.clear();
        grantedActivatedAbilities.removeIf(ability -> !ability.isManaAbility());
        grantedStaticEffects.removeIf(effect -> !nonAbilityEffects.contains(effect));
        this.losesAllNonManaAbilities = true;
        this.losesAllNonManaAbilitiesTimestamp = timestamp;
    }

    /**
     * Records that a layer-4 land-type-setting effect removed the object's printed abilities
     * (CR 305.7). The object's own static-slot effects stop existing from this point in the
     * pass, its printed keywords and protection among them; granted abilities and keywords are untouched (only
     * rules-text abilities are lost).
     */
    public void removePrintedAbilities() {
        this.printedAbilitiesRemoved = true;
        for (Keyword keyword : printedKeywords) {
            if (perpetualKeywords.contains(keyword)) {
                continue;
            }
            if (keyword == Keyword.FLANKING) flankingInstances = 0;
            if (keyword == Keyword.MELEE) meleeInstances = 0;
            triggerKeywordInstances.remove(keyword);
            keywords.remove(keyword);
        }
        protectionColors.removeAll(printedProtectionColors);
    }

    // --- Layer 7 ---

    public void addPowerToughnessDelta(int power, int toughness) {
        this.powerDelta = SaturatingMath.add(this.powerDelta, power);
        this.toughnessDelta = SaturatingMath.add(this.toughnessDelta, toughness);
    }

    /** Layer 7d: each switch is its own step; an even total cancels out. */
    public void switchPowerToughness() {
        this.switchCount++;
    }

    // --- Read accessors for the query layer ---

    public boolean hasCardType(CardType type) {
        return cardTypes.contains(type);
    }

    public boolean hasSubtype(CardSubtype subtype) {
        return subtypes.contains(subtype);
    }

    public boolean hasSupertype(CardSupertype supertype) {
        return supertypes.contains(supertype);
    }

    public boolean hasKeyword(Keyword keyword) {
        return keywords.contains(keyword);
    }

    /** Final power after all applied layers, honoring an odd number of 7d switches. */
    public int getEffectivePower() {
        return isSwitched() ? SaturatingMath.add(baseToughness, toughnessDelta) : SaturatingMath.add(basePower, powerDelta);
    }

    /** Final toughness after all applied layers, honoring an odd number of 7d switches. */
    public int getEffectiveToughness() {
        return isSwitched() ? SaturatingMath.add(basePower, powerDelta) : SaturatingMath.add(baseToughness, toughnessDelta);
    }

    public boolean isSwitched() {
        return switchCount % 2 != 0;
    }
}
