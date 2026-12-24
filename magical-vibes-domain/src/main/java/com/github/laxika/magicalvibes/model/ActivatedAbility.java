package com.github.laxika.magicalvibes.model;

import lombok.AccessLevel;
import java.util.function.UnaryOperator;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.EquipEffect;
import com.github.laxika.magicalvibes.model.effect.HandCardCost;
import com.github.laxika.magicalvibes.model.effect.IncreaseActivationCostEffect;
import com.github.laxika.magicalvibes.model.effect.ManaProducingEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import lombok.Getter;

import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Getter
@InCopies(value = InCopies.Treatment.SHARED, why = "Never changed once made.")
public non-sealed class ActivatedAbility implements Ability {
    /** The optional discard from hand is a special action and creates no stack object. */
    private boolean discardSourceAsSpecialAction;

    public ActivatedAbility withDiscardSourceAsSpecialAction() {
        discardSourceAsSpecialAction = true;
        return this;
    }

    /** Special-action payments share the action menu but are not activated abilities. */
    public boolean isSpecialAction() {
        return specialAction || discardSourceAsSpecialAction || effects.stream().anyMatch(CardEffect::isSpecialAction)
                && effects.stream().allMatch(effect -> effect instanceof CostEffect || effect.isSpecialAction());
    }

    /**
     * Whether this ability is the engine's representation of a level-up ability.
     * Level-up is represented by an activated ability that puts a level counter on its source.
     */
    public boolean isLevelUpAbility() {
        return description != null && description.startsWith("Level up ");
    }

    /**
     * Whether this is a scavenge ability (CR 702.97a), including one granted by another card: its counters are as many
     * as the power of the card exiled to pay for it, read as the ability is activated.
     */
    private boolean scavengeAbility;

    /** Marks this ability as scavenge (CR 702.97a) and returns this ability. */
    public ActivatedAbility withScavenge() {
        this.scavengeAbility = true;
        return this;
    }

    /** Whether this is an unearth ability, including one granted by another card. */
    public boolean isUnearthAbility() {
        return description != null && description.startsWith("Unearth ");
    }

    private final boolean requiresTap;
    private final String manaCost;
    private final List<CardEffect> effects;
    private final String description;
    private final TargetFilter targetFilter;
    private final Integer loyaltyCost;
    private final Integer maxActivationsPerTurn;
    private final ActivationTimingRestriction timingRestriction;
    private final List<TargetFilter> multiTargetFilters;
    private final int minTargets;
    private final int maxTargets;
    /** Whether this ability is a boast ability and can use extra boast activation permissions. */
    private boolean boast;
    private final boolean variableLoyaltyCost;
    /** Whether this loyalty-style ability uses player spark counters instead of loyalty counters. */
    private boolean sparkAbility;
    /** Whether this loyalty-style ability uses the source's toughness as its loyalty resource. */
    private boolean toughnessAsLoyalty;
    private final UUID grantSourcePermanentId;
    private final CardSubtype requiredControlledSubtype;
    private final int requiredControlledSubtypeCount;
    /** Whether this ability's mana cost is the mana cost of the permanent this Aura enchants. */
    private boolean manaCostOfEnchantedPermanent;
    /** Colors that may be spent on X in this ability's mana cost, or null when unrestricted. */
    private Set<ManaColor> xColorRestrictions;
    /** Whether the activation cost's generic mana must be paid with the source's chosen color. */
    private boolean sourceChosenColorManaOnly;
    /** Minimum number of cards the controller must have in hand to activate (0 = no restriction). Set via {@link #withMinCardsInHand(int)}. */
    private int minCardsInHandToActivate;
    /** Maximum number of cards the controller may have in hand to activate, or null for no restriction (e.g. Dread Wanderer's "one or fewer cards in hand" = 1). Set via {@link #withMaxCardsInHand(int)}. */
    private Integer maxCardsInHandToActivate;
    /** When true, any player (not just the source's controller) may activate this ability, e.g. Oona's Prowler. Set via {@link #withActivatableByAnyPlayer()}. */
    private boolean activatableByAnyPlayer;
    /** When true, only the source card's owner may activate this ability. */
    private boolean activatableOnlyByOwner;
    /** When true, only the controller of the permanent this Aura is attached to may activate this ability, e.g. Volrath's Curse. Set via {@link #withActivatableOnlyByEnchantedPermanentController()}. */
    private boolean activatableOnlyByEnchantedPermanentController;
    /** When true, only opponents of the source permanent's controller may activate this ability, e.g. Soul Ransom. Set via {@link #withActivatableOnlyByOpponents()}. */
    private boolean activatableOnlyByOpponents;
    /** Whether only the player who granted this ability may activate it. */
    private boolean activatableOnlyByGrantingPlayer;
    /** The player who granted this ability when {@link #activatableOnlyByGrantingPlayer} is set. */
    private UUID grantingPlayerId;
    /** When true, the ability's cost includes the untap symbol {@code {Q}}: the permanent must be tapped and is untapped to pay (e.g. Order of Whiteclay). Set via {@link #withRequiresUntap()}. */
    private boolean requiresUntap;
    /** When true, the source permanent must have another activated ability to activate this ability. */
    private boolean requiresAnotherActivatedAbility;
    /** Predicate a controlled permanent must match to count toward {@link #requiredControlledPermanentCount} (e.g. Leechridden Swamp's "two or more black permanents"). Null = no such restriction. Set via {@link #withRequiredControlledPermanents}. */
    private PermanentPredicate requiredControlledPermanentPredicate;
    /** Minimum number of controlled permanents matching {@link #requiredControlledPermanentPredicate} required to activate. */
    private int requiredControlledPermanentCount;
    /** Human-readable description of the predicate-count restriction, used in the activation error message. */
    private String requiredControlledPermanentDescription;
    /** Cross-target restriction on the whole chosen set for a multi-target ability (CR 601.2c), beyond the per-position filters (e.g. Gauntlets of Chaos). Null = no such restriction. Set via {@link #withMultiTargetConstraint}. */
    private MultiTargetConstraint multiTargetConstraint;
    /** Position in the target list chosen by the opponent of the first target. */
    private int opponentChosenTargetIndex = -1;
    /** Filter used when presenting the opponent's target choice. */
    private TargetFilter opponentChosenTargetFilter;
    /** Whether the ability's controller chooses which opponent makes the target choice. */
    private boolean controllerChoosesOpponentForTarget;
    /** Whether the same permanent may be selected in more than one target group. */
    private boolean allowSharedTargets;
    /** Counter type the source permanent must carry at least {@link #requiredSourceCounterCount} of to activate (e.g. Edifice of Authority's "three or more brick counters on this artifact"). Null = no such restriction. Set via {@link #withRequiredSourceCounters}. */
    private CounterType requiredSourceCounterType;
    /** Minimum number of {@link #requiredSourceCounterType} counters the source permanent must have to activate. */
    private int requiredSourceCounterCount;
    /** Predicate a non-token card in the controller's graveyard must match to count toward {@link #requiredGraveyardCardCount} (e.g. Gate to the Afterlife's "six or more creature cards in your graveyard"). Null = no such restriction. Set via {@link #withRequiredGraveyardCards}. */
    private CardPredicate requiredGraveyardCardPredicate;
    /** Minimum number of matching cards in the controller's graveyard required to activate. */
    private int requiredGraveyardCardCount;
    /** Human-readable description of the graveyard-count restriction, used in the activation error message. */
    private String requiredGraveyardCardDescription;
    /**
     * Arbitrary activation gate evaluated via {@code ConditionEvaluationService} (e.g. Desert's
     * "control a Desert or Desert in graveyard" OR). Null = no such restriction. Set via
     * {@link #withActivationCondition}. Prefer the typed helpers ({@link #withRequiredControlledPermanents},
     * {@link #withRequiredGraveyardCards}, timing enums) when they cover the oracle text; use this for
     * compound conditions those helpers cannot express alone.
     */
    private Condition activationCondition;
    /** Human-readable activation-condition failure message (full sentence shown to the player). */
    private String activationConditionDescription;
    /**
     * Per-turn activation cap that is recomputed from the game state at each activation, for
     * "Activate no more times each turn than [count]" (e.g. Withering Wisps' "the number of snow
     * Swamps you control"). Null = no dynamic cap; use {@link #maxActivationsPerTurn} for a fixed
     * printed number. Set via {@link #withMaxActivationsPerTurn(DynamicAmount, String)}.
     */
    private DynamicAmount maxActivationsPerTurnAmount;
    /** Human-readable description of the dynamic cap, used in the activation error message. */
    private String maxActivationsPerTurnDescription;
    /**
     * Bounded X scaling: clamps both configured target bounds to the paid X.
     * A configured minimum of zero allows fewer than X targets. For exactly X targets without
     * a fixed cap, use {@link #withExactXTargets()} instead.
     */
    private boolean xScaledTargets;
    /** Whether both target bounds equal the announced X, independently of fixed target limits. */
    private boolean exactXTargets;
    /**
     * Whether the targets announced with this cycling ability belong to the card's own "when you
     * cycle this card" trigger rather than to the cycling ability itself.
     */
    private boolean cyclingTriggerTargets;
    private boolean cyclingTriggerTargetsChosenOnTriggerIfOmitted;
    /** Whether the cycling trigger still goes on the stack when its announced "up to" targets are none. */
    private boolean cyclingTriggerWithoutTargets;
    /** Counter type that supplies the target limit instead of a paid X value. */
    private CounterType sourceCounterScaledTargetsType;
    /** Dynamic amount that supplies the maximum number of targets at activation time. */
    private DynamicAmount dynamicMaxTargets;
    /** Whether activation requires a player-chosen xValue even though the cost is not mana-based. */
    private boolean requiresXValue;
    /** Minimum value that may be announced for this ability's {@code X} cost. */
    private int minimumXValue;
    /** Greatest value that may be announced for this ability's {@code X}, evaluated as it is activated; null for none. */
    private DynamicAmount maximumXValue;
    /** Counter type whose current count fixes the announced X for this ability. */
    private CounterType requiredXSourceCounterType;
    /** Whether this ability's ChooseOneEffect mode is selected as the ability is activated. */
    private boolean modalChoiceAtActivation;
    /** Whether each modal option may be selected only once per permanent object. */
    private boolean modalModesMustBeUnused;
    /**
     * Whether the chosen xValue is bounded by the +1/+1 counters on all creatures the activating
     * player controls rather than by those on the source permanent ("Remove one or more +1/+1
     * counters from among creatures you control" — Ooze Flux). Set via
     * {@link #withXValueFromControlledCreatureCounters()}.
     */
    private boolean xValueFromControlledCreatureCounters;
    /** Color of cards in the controller's hand that bounds the chosen xValue, or null. */
    private CardColor xValueFromCardsInHandColor;
    /**
     * Whole-game activation cap for "Activate only once" (e.g. Goblin Ski Patrol). Null = no such
     * cap. Counted per permanent object in {@code GameData.activatedAbilityUsesThisGame}, so a
     * permanent that leaves and re-enters the battlefield may activate again (CR 400.7). Set via
     * {@link #withMaxActivationsPerGame(int)}.
     */
    private Integer maxActivationsPerGame;
    /**
     * Identifies one acquisition of this ability by one permanent. A whole-game activation cap on an
     * acquired ability applies only to the ability as it was acquired from that object (CR 602.5c), so
     * it is counted under this id rather than under the permanent's ability index. Null for printed
     * abilities. Set via {@link #withAcquisitionId(UUID)}.
     */
    private UUID acquisitionId;
    /**
     * The gain through which the object that has this ability gained it from another object ("has all activated
     * abilities of", "gains the activated abilities of"), or {@code null} for an ability of the object's own. Abilities
     * gained by the same effect from the same object share it and are linked only to each other (CR 607.5); the choices
     * a linked ability reads are kept under it ({@link LinkedScope}), so a gained ability whose linked ability wasn't
     * gained with it reads none (CR 607.5a). Set via {@link #withGainLink(String)}.
     */
    private String gainLink;
    /** Whether this is an exhaust ability, which may be activated only once per permanent object. */
    private boolean exhaustAbility;
    /** Whether this is a Power-up ability whose cost is discounted on its source's entry turn. */
    private boolean powerUpAbility;
    /** Whether this is an Outlast ability, so triggers can single out outlast activations. */
    private boolean outlastAbility;
    /**
     * When true this hand-activated ability's intrinsic cost exiles the source card instead of
     * discarding it ("Exile this card from your hand: Add {G}" — Elvish Spirit Guide). No discard
     * triggers fire. Set via {@link #withExilesSourceFromHand()}.
     */
    private boolean exilesSourceFromHand;
    /** Whether this hand-activated ability suspends the source card with the configured counters. */
    private boolean suspendsSourceFromHand;
    /** Number of time counters placed when this ability suspends its source card. */
    private int suspendTimeCounters;
    /** Whether the number of time counters placed by suspend is the activated ability's X value. */
    private boolean suspendTimeCountersFromX;
    /** Whether this hand-activated ability reveals the source card without moving it out of hand. */
    private boolean revealsSourceFromHand;
    /**
     * When true this hand-activated ability is a ninjutsu ability (CR 702.49a). Its intrinsic cost
     * returns an unblocked attacking creature the activating player controls to its owner's hand
     * instead of discarding the source, and the source card stays in hand — revealed — until the
     * ability resolves and puts it onto the battlefield tapped and attacking. Set via
     * {@link #withNinjutsu()}.
     */
    private boolean ninjutsuAbility;
    /** Optional additional predicate for the unblocked attacker returned by a ninjutsu-like ability. */
    private PermanentPredicate ninjutsuAttackerPredicate;
    /** Whether this hand-activated ability leaves its source card in hand as part of its cost. */
    private boolean sourceStaysInHand;
    /**
     * When true this is not a true activated ability but an action the player may take while holding
     * priority that never uses the stack (Talon Gates' "Any time you could cast a sorcery, you may exile a
     * nonland card from your hand ..."). Its effects resolve immediately and it is not stopped by effects
     * that prevent activated abilities from being activated. Set via {@link #withSpecialAction()}.
     */
    private boolean specialAction;
    /**
     * The zones this ability functions from (CR 113.6): the battlefield unless set otherwise, the hand for
     * cycling, the graveyard for unearth, the stack for Lightning Storm, exile for a card in exile.
     */
    private AbilityZones zones = AbilityZones.BATTLEFIELD;
    /** The ability this one is with its text changed, or {@code null} for an ability no text change made. */
    @Getter(AccessLevel.NONE)
    private ActivatedAbility printedForm;

    public ActivatedAbility(boolean requiresTap, String manaCost, List<CardEffect> effects, String description) {
        this(requiresTap, manaCost, effects, description, null, null, null, null, List.of(), 1, 1, false, null, null, 0);
    }

    public ActivatedAbility(boolean requiresTap, String manaCost, List<CardEffect> effects, String description, TargetFilter targetFilter) {
        this(requiresTap, manaCost, effects, description, targetFilter, null, null, null, List.of(), 1, 1, false, null, null, 0);
    }

    public ActivatedAbility(boolean requiresTap, String manaCost, List<CardEffect> effects, String description, Integer maxActivationsPerTurn) {
        this(requiresTap, manaCost, effects, description, null, null, maxActivationsPerTurn, null, List.of(), 1, 1, false, null, null, 0);
    }

    public ActivatedAbility(boolean requiresTap, String manaCost, List<CardEffect> effects, String description, ActivationTimingRestriction timingRestriction) {
        this(requiresTap, manaCost, effects, description, null, null, null, timingRestriction, List.of(), 1, 1, false, null, null, 0);
    }

    // Loyalty ability constructor
    public ActivatedAbility(int loyaltyCost, List<CardEffect> effects, String description) {
        this(false, null, effects, description, null, loyaltyCost, null, null, List.of(), 1, 1, false, null, null, 0);
    }

    // Loyalty ability constructor with target filter
    public ActivatedAbility(int loyaltyCost, List<CardEffect> effects, String description, TargetFilter targetFilter) {
        this(false, null, effects, description, targetFilter, loyaltyCost, null, null, List.of(), 1, 1, false, null, null, 0);
    }

    // Variable loyalty ability (-X) with target filter
    public static ActivatedAbility variableLoyaltyAbility(List<CardEffect> effects, String description, TargetFilter targetFilter) {
        return new ActivatedAbility(false, null, effects, description, targetFilter, 0, null, null, List.of(), 1, 1, true, null, null, 0);
    }

    /**
     * "Outlast [manaCost]": "[manaCost], {T}: Put a +1/+1 counter on this creature. Activate only as a sorcery"
     * (CR 702.107a). Every outlast ability is made here, a card's own or one it grants, so it is known as outlast
     * whichever creature has it.
     */
    public static ActivatedAbility outlast(String manaCost) {
        ActivatedAbility ability = new ActivatedAbility(true, manaCost,
                List.of(PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE)),
                "Outlast " + manaCost + " (" + manaCost
                        + ", {T}: Put a +1/+1 counter on this creature. Activate only as a sorcery.)",
                ActivationTimingRestriction.SORCERY_SPEED);
        ability.outlastAbility = true;
        return ability;
    }

    // Multi-target ability constructor (e.g. Brass Squire: target Equipment + target creature)
    public ActivatedAbility(boolean requiresTap, String manaCost, List<CardEffect> effects, String description,
                            List<TargetFilter> multiTargetFilters, int minTargets, int maxTargets) {
        this(requiresTap, manaCost, effects, description, null, null, null, null, multiTargetFilters, minTargets, maxTargets, false, null, null, 0);
    }

    public ActivatedAbility(boolean requiresTap, String manaCost, List<CardEffect> effects, String description, TargetFilter targetFilter, Integer loyaltyCost, Integer maxActivationsPerTurn, ActivationTimingRestriction timingRestriction) {
        this(requiresTap, manaCost, effects, description, targetFilter, loyaltyCost, maxActivationsPerTurn, timingRestriction, List.of(), 1, 1, false, null, null, 0);
    }

    public ActivatedAbility(boolean requiresTap, String manaCost, List<CardEffect> effects, String description,
                            TargetFilter targetFilter, Integer loyaltyCost, Integer maxActivationsPerTurn,
                            ActivationTimingRestriction timingRestriction,
                            List<TargetFilter> multiTargetFilters, int minTargets, int maxTargets) {
        this(requiresTap, manaCost, effects, description, targetFilter, loyaltyCost, maxActivationsPerTurn, timingRestriction, multiTargetFilters, minTargets, maxTargets, false, null, null, 0);
    }

    public ActivatedAbility(boolean requiresTap, String manaCost, List<CardEffect> effects, String description,
                            TargetFilter targetFilter, Integer loyaltyCost, Integer maxActivationsPerTurn,
                            ActivationTimingRestriction timingRestriction,
                            List<TargetFilter> multiTargetFilters, int minTargets, int maxTargets,
                            boolean variableLoyaltyCost) {
        this(requiresTap, manaCost, effects, description, targetFilter, loyaltyCost, maxActivationsPerTurn,
                timingRestriction, multiTargetFilters, minTargets, maxTargets, variableLoyaltyCost, null, null, 0);
    }

    // Ability with subtype count restriction (e.g. "Activate only if you control five or more Vampires")
    public ActivatedAbility(boolean requiresTap, String manaCost, List<CardEffect> effects, String description,
                            CardSubtype requiredControlledSubtype, int requiredControlledSubtypeCount) {
        this(requiresTap, manaCost, effects, description, null, null, null, null, List.of(), 1, 1, false, null, requiredControlledSubtype, requiredControlledSubtypeCount);
    }

    private ActivatedAbility(boolean requiresTap, String manaCost, List<CardEffect> effects, String description,
                             TargetFilter targetFilter, Integer loyaltyCost, Integer maxActivationsPerTurn,
                             ActivationTimingRestriction timingRestriction,
                             List<TargetFilter> multiTargetFilters, int minTargets, int maxTargets,
                             boolean variableLoyaltyCost, UUID grantSourcePermanentId,
                             CardSubtype requiredControlledSubtype, int requiredControlledSubtypeCount) {
        if (effects != null && effects.stream().anyMatch(effect ->
                effect instanceof HandCardCost cost
                        && !cost.exactCount())) {
            throw new IllegalArgumentException("An activation cost exiles or discards an exact number of hand cards");
        }
        this.requiresTap = requiresTap;
        this.manaCost = manaCost;
        this.effects = effects;
        this.description = description;
        this.targetFilter = targetFilter;
        this.loyaltyCost = variableLoyaltyCost ? Integer.valueOf(0) : loyaltyCost;
        this.maxActivationsPerTurn = maxActivationsPerTurn;
        this.timingRestriction = timingRestriction;
        this.multiTargetFilters = multiTargetFilters != null ? multiTargetFilters : List.of();
        this.minTargets = minTargets;
        this.maxTargets = maxTargets;
        this.variableLoyaltyCost = variableLoyaltyCost;
        this.grantSourcePermanentId = grantSourcePermanentId;
        this.requiredControlledSubtype = requiredControlledSubtype;
        this.requiredControlledSubtypeCount = requiredControlledSubtypeCount;
    }

    /**
     * Returns a copy of this ability with the grant source permanent ID set.
     * Used by the static bonus system to track which permanent granted this ability.
     */
    public ActivatedAbility withGrantSource(UUID sourcePermanentId) {
        return copyWith(sourcePermanentId, maxActivationsPerTurn);
    }

    /** Returns a copy with a fixed per-turn activation cap, preserving all other ability properties. */
    public ActivatedAbility withMaxActivationsPerTurn(int maxActivations) {
        if (maxActivations < 0) {
            throw new IllegalArgumentException("Maximum activations must not be negative");
        }
        return copyWith(grantSourcePermanentId, maxActivations);
    }

    private ActivatedAbility copyWith(UUID sourcePermanentId, Integer maxActivations) {
        return copyWith(sourcePermanentId, maxActivations, effects);
    }

    /** Returns a copy whose effects replace this ability's effects, preserving its costs and restrictions. */
    public ActivatedAbility withEffects(List<CardEffect> replacementEffects) {
        return copyWith(grantSourcePermanentId, maxActivationsPerTurn, List.copyOf(replacementEffects));
    }

    /**
     * This ability with its text changed (CR 612.1): {@code words} reads each part that may hold a color word, a land
     * type or a creature type (its costs and effects, targets, activation restrictions and amounts, and the strings that
     * repeat them to the players) and returns it with the word changed, or the same instance. The same ability when
     * nothing changes, else a copy whose {@link #asPrinted()} is the ability it was made from.
     */
    @SuppressWarnings("unchecked")
    public ActivatedAbility withChangedText(UnaryOperator<Object> words) {
        List<CardEffect> newEffects = (List<CardEffect>) words.apply(effects);
        TargetFilter newTargetFilter = (TargetFilter) words.apply(targetFilter);
        List<TargetFilter> newMultiTargetFilters = (List<TargetFilter>) words.apply(multiTargetFilters);
        CardSubtype newControlledSubtype = (CardSubtype) words.apply(requiredControlledSubtype);
        ActivatedAbility copy = copyWith(grantSourcePermanentId, maxActivationsPerTurn, newEffects, newTargetFilter,
                newMultiTargetFilters, newControlledSubtype);
        copy.requiredControlledPermanentPredicate = (PermanentPredicate) words.apply(requiredControlledPermanentPredicate);
        copy.requiredControlledPermanentDescription = (String) words.apply(requiredControlledPermanentDescription);
        copy.opponentChosenTargetFilter = (TargetFilter) words.apply(opponentChosenTargetFilter);
        copy.requiredGraveyardCardPredicate = (CardPredicate) words.apply(requiredGraveyardCardPredicate);
        copy.requiredGraveyardCardDescription = (String) words.apply(requiredGraveyardCardDescription);
        copy.activationCondition = (Condition) words.apply(activationCondition);
        copy.activationConditionDescription = (String) words.apply(activationConditionDescription);
        copy.maxActivationsPerTurnAmount = (DynamicAmount) words.apply(maxActivationsPerTurnAmount);
        copy.maxActivationsPerTurnDescription = (String) words.apply(maxActivationsPerTurnDescription);
        copy.dynamicMaxTargets = (DynamicAmount) words.apply(dynamicMaxTargets);
        copy.maximumXValue = (DynamicAmount) words.apply(maximumXValue);
        copy.xValueFromCardsInHandColor = (CardColor) words.apply(xValueFromCardsInHandColor);
        copy.ninjutsuAttackerPredicate = (PermanentPredicate) words.apply(ninjutsuAttackerPredicate);
        if (newEffects == effects && newTargetFilter == targetFilter && newMultiTargetFilters == multiTargetFilters
                && newControlledSubtype == requiredControlledSubtype
                && copy.requiredControlledPermanentPredicate == requiredControlledPermanentPredicate
                && copy.opponentChosenTargetFilter == opponentChosenTargetFilter
                && copy.requiredGraveyardCardPredicate == requiredGraveyardCardPredicate
                && copy.activationCondition == activationCondition
                && copy.maxActivationsPerTurnAmount == maxActivationsPerTurnAmount
                && copy.dynamicMaxTargets == dynamicMaxTargets && copy.maximumXValue == maximumXValue
                && copy.xValueFromCardsInHandColor == xValueFromCardsInHandColor
                && copy.ninjutsuAttackerPredicate == ninjutsuAttackerPredicate) {
            return this;
        }
        copy.printedForm = asPrinted();
        return copy;
    }

    /** This ability as it was before every text change ({@link #withChangedText}): the one its card lists. */
    public ActivatedAbility asPrinted() {
        return printedForm != null ? printedForm : this;
    }

    private ActivatedAbility copyWith(UUID sourcePermanentId, Integer maxActivations, List<CardEffect> replacementEffects) {
        return copyWith(sourcePermanentId, maxActivations, replacementEffects, targetFilter, multiTargetFilters,
                requiredControlledSubtype);
    }

    private ActivatedAbility copyWith(UUID sourcePermanentId, Integer maxActivations,
                                      List<CardEffect> replacementEffects, TargetFilter replacementTargetFilter,
                                      List<TargetFilter> replacementMultiTargetFilters,
                                      CardSubtype replacementControlledSubtype) {
        ActivatedAbility copy = new ActivatedAbility(requiresTap, manaCost, replacementEffects, description,
                replacementTargetFilter, loyaltyCost, maxActivations, timingRestriction, replacementMultiTargetFilters,
                minTargets, maxTargets, variableLoyaltyCost, sourcePermanentId, replacementControlledSubtype,
                requiredControlledSubtypeCount);
        copy.minCardsInHandToActivate = this.minCardsInHandToActivate;
        copy.maxCardsInHandToActivate = this.maxCardsInHandToActivate;
        copy.activatableByAnyPlayer = this.activatableByAnyPlayer;
        copy.activatableOnlyByOwner = this.activatableOnlyByOwner;
        copy.activatableOnlyByEnchantedPermanentController = this.activatableOnlyByEnchantedPermanentController;
        copy.manaCostOfEnchantedPermanent = this.manaCostOfEnchantedPermanent;
        copy.activatableOnlyByOpponents = this.activatableOnlyByOpponents;
        copy.activatableOnlyByGrantingPlayer = this.activatableOnlyByGrantingPlayer;
        copy.grantingPlayerId = this.grantingPlayerId;
        copy.requiresUntap = this.requiresUntap;
        copy.requiresAnotherActivatedAbility = this.requiresAnotherActivatedAbility;
        copy.requiredControlledPermanentPredicate = this.requiredControlledPermanentPredicate;
        copy.requiredControlledPermanentCount = this.requiredControlledPermanentCount;
        copy.requiredControlledPermanentDescription = this.requiredControlledPermanentDescription;
        copy.multiTargetConstraint = this.multiTargetConstraint;
        copy.opponentChosenTargetIndex = this.opponentChosenTargetIndex;
        copy.opponentChosenTargetFilter = this.opponentChosenTargetFilter;
        copy.controllerChoosesOpponentForTarget = this.controllerChoosesOpponentForTarget;
        copy.allowSharedTargets = this.allowSharedTargets;
        copy.requiredSourceCounterType = this.requiredSourceCounterType;
        copy.requiredSourceCounterCount = this.requiredSourceCounterCount;
        copy.requiredGraveyardCardPredicate = this.requiredGraveyardCardPredicate;
        copy.requiredGraveyardCardCount = this.requiredGraveyardCardCount;
        copy.requiredGraveyardCardDescription = this.requiredGraveyardCardDescription;
        copy.activationCondition = this.activationCondition;
        copy.activationConditionDescription = this.activationConditionDescription;
        copy.maxActivationsPerTurnAmount = this.maxActivationsPerTurnAmount;
        copy.maxActivationsPerTurnDescription = this.maxActivationsPerTurnDescription;
        copy.maxActivationsPerGame = this.maxActivationsPerGame;
        copy.acquisitionId = this.acquisitionId;
        copy.gainLink = this.gainLink;
        copy.boast = this.boast;
        copy.exhaustAbility = this.exhaustAbility;
        copy.powerUpAbility = this.powerUpAbility;
        copy.outlastAbility = this.outlastAbility;
        copy.scavengeAbility = this.scavengeAbility;
        copy.exilesSourceFromHand = this.exilesSourceFromHand;
        copy.discardSourceAsSpecialAction = this.discardSourceAsSpecialAction;
        copy.revealsSourceFromHand = this.revealsSourceFromHand;
        copy.ninjutsuAbility = this.ninjutsuAbility;
        copy.ninjutsuAttackerPredicate = this.ninjutsuAttackerPredicate;
        copy.sourceStaysInHand = this.sourceStaysInHand;
        copy.specialAction = this.specialAction;
        copy.suspendsSourceFromHand = this.suspendsSourceFromHand;
        copy.suspendTimeCounters = this.suspendTimeCounters;
        copy.suspendTimeCountersFromX = this.suspendTimeCountersFromX;
        copy.xScaledTargets = this.xScaledTargets;
        copy.exactXTargets = this.exactXTargets;
        copy.cyclingTriggerTargets = this.cyclingTriggerTargets;
        copy.cyclingTriggerTargetsChosenOnTriggerIfOmitted = this.cyclingTriggerTargetsChosenOnTriggerIfOmitted;
        copy.cyclingTriggerWithoutTargets = this.cyclingTriggerWithoutTargets;
        copy.sourceCounterScaledTargetsType = this.sourceCounterScaledTargetsType;
        copy.dynamicMaxTargets = this.dynamicMaxTargets;
        copy.requiresXValue = this.requiresXValue;
        copy.minimumXValue = this.minimumXValue;
        copy.maximumXValue = this.maximumXValue;
        copy.requiredXSourceCounterType = this.requiredXSourceCounterType;
        copy.modalChoiceAtActivation = this.modalChoiceAtActivation;
        copy.modalModesMustBeUnused = this.modalModesMustBeUnused;
        copy.sparkAbility = this.sparkAbility;
        copy.toughnessAsLoyalty = this.toughnessAsLoyalty;
        copy.xValueFromControlledCreatureCounters = this.xValueFromControlledCreatureCounters;
        copy.xValueFromCardsInHandColor = this.xValueFromCardsInHandColor;
        copy.xColorRestrictions = this.xColorRestrictions == null
                ? null
                : EnumSet.copyOf(this.xColorRestrictions);
        copy.sourceChosenColorManaOnly = this.sourceChosenColorManaOnly;
        copy.zones = this.zones;
        return copy;
    }

    /** Restricts every mana spent on this ability's X cost to one color. */
    public ActivatedAbility withXColorRestriction(ManaColor color) {
        this.xColorRestrictions = EnumSet.of(color);
        return this;
    }

    /** Restricts generic activation-cost mana to the source permanent's chosen color. */
    public ActivatedAbility withSourceChosenColorManaOnly() {
        this.sourceChosenColorManaOnly = true;
        return this;
    }

    /**
     * "X can't be greater than [amount]": the announced X is checked against {@code maximumXValue} as the ability is
     * activated (Blighted Nightmare), as {@link Card#setXValueCap} does for a spell.
     */
    public ActivatedAbility withMaximumXValue(DynamicAmount maximumXValue) {
        this.maximumXValue = maximumXValue;
        return this;
    }

    /** The greatest X this ability may be activated with, or null for no bound. */
    public DynamicAmount getMaximumXValue() {
        return maximumXValue;
    }

    /** Sets the minimum value that may be chosen for X in this ability's mana cost. */
    public ActivatedAbility withMinimumXValue(int minimumXValue) {
        if (minimumXValue < 0) {
            throw new IllegalArgumentException("Minimum X value cannot be negative");
        }
        this.minimumXValue = minimumXValue;
        return this;
    }

    public ActivatedAbility withXEqualToSourceCounters(CounterType counterType) {
        this.requiredXSourceCounterType = counterType;
        return this;
    }

    /**
     * Fluent setter for a per-turn activation cap computed from the game state rather than printed
     * as a fixed number ("Activate no more times each turn than the number of snow Swamps you
     * control"). The amount is evaluated at each activation with the source permanent and its
     * controller in context. Returns this ability for chaining in card constructors.
     */
    public ActivatedAbility withMaxActivationsPerTurn(DynamicAmount amount, String description) {
        this.maxActivationsPerTurnAmount = amount;
        this.maxActivationsPerTurnDescription = description;
        return this;
    }

    /** Marks this once-per-turn ability as a boast ability. */
    public ActivatedAbility withBoast() {
        this.boast = true;
        return this;
    }

    /**
     * Fluent setter for a whole-game activation cap ("Activate only once", Goblin Ski Patrol). The
     * count is kept per permanent object, so a permanent that leaves and re-enters the battlefield is
     * a new object and may activate again (CR 400.7). Returns this ability for chaining.
     */
    public ActivatedAbility withMaxActivationsPerGame(int maxActivations) {
        this.maxActivationsPerGame = maxActivations;
        return this;
    }

    /** Marks this ability as a Power-up ability, usable only once per permanent object. */
    public ActivatedAbility withPowerUp() {
        this.powerUpAbility = true;
        this.maxActivationsPerGame = 1;
        return this;
    }

    /** Marks this loyalty-style ability as a spark ability. */
    public ActivatedAbility withSpark() {
        this.sparkAbility = true;
        return this;
    }

    /** Marks this loyalty-style ability as using toughness instead of loyalty counters. */
    public ActivatedAbility withToughnessAsLoyalty() {
        this.toughnessAsLoyalty = true;
        return this;
    }

    /** Marks this activated ability as an exhaust ability. */
    public ActivatedAbility withExhaust() {
        this.exhaustAbility = true;
        return this;
    }

    /**
     * Fluent setter marking a hand-activated ability whose intrinsic cost exiles the source card
     * rather than discarding it ("Exile this card from your hand: Add {G}"). Returns this ability
     * for chaining.
     */
    public ActivatedAbility withExilesSourceFromHand() {
        this.exilesSourceFromHand = true;
        return this;
    }

    /** Marks this hand-activated ability as suspending its source card with {@code timeCounters}. */
    public ActivatedAbility withSuspendsSourceFromHand(int timeCounters) {
        if (timeCounters < 1) {
            throw new IllegalArgumentException("Suspend requires at least one time counter");
        }
        this.suspendsSourceFromHand = true;
        this.suspendTimeCounters = timeCounters;
        return this;
    }

    /** Marks this hand-activated ability as suspend X, using the chosen X value as time counters. */
    public ActivatedAbility withSuspendsSourceFromHandX() {
        this.suspendsSourceFromHand = true;
        this.suspendTimeCountersFromX = true;
        return this;
    }

    /**
     * Fluent setter marking a hand-activated ability whose intrinsic cost reveals the source card
     * while leaving it in its owner's hand.
     */
    public ActivatedAbility withRevealsSourceFromHand() {
        this.revealsSourceFromHand = true;
        return this;
    }

    /** Marks an ability that is taken as an action without using the stack and ignores activation bans. */
    public ActivatedAbility withSpecialAction() {
        this.specialAction = true;
        return this;
    }

    /** Marks a hand-activated ability whose source card remains in hand after activation. */
    public ActivatedAbility withSourceStaysInHand() {
        this.sourceStaysInHand = true;
        return this;
    }

    /**
     * Fluent setter marking this hand-activated ability as ninjutsu (CR 702.49a). Returns this
     * ability for chaining.
     */
    public ActivatedAbility withNinjutsu() {
        this.ninjutsuAbility = true;
        this.ninjutsuAttackerPredicate = null;
        return this;
    }

    /** Marks this ability as ninjutsu-like and narrows which unblocked attacker may be returned. */
    public ActivatedAbility withNinjutsu(PermanentPredicate attackerPredicate) {
        this.ninjutsuAbility = true;
        this.ninjutsuAttackerPredicate = attackerPredicate;
        return this;
    }

    /** Sets the zones this ability functions from (CR 113.6) and returns this ability. */
    public ActivatedAbility withZones(AbilityZones zones) {
        this.zones = Objects.requireNonNull(zones, "zones");
        return this;
    }

    /** Whether this ability functions while its source is in {@code zone}. */
    public boolean functionsIn(Zone zone) {
        return zones.functionsIn(zone);
    }

    /**
     * Fluent setter for an "Activate only if there are N or more [type] counters on this permanent"
     * restriction (e.g. Edifice of Authority's "three or more brick counters on this artifact"). The
     * count is checked against the source permanent itself. Returns this ability for chaining.
     */
    public ActivatedAbility withRequiredSourceCounters(CounterType counterType, int count) {
        this.requiredSourceCounterType = counterType;
        this.requiredSourceCounterCount = count;
        return this;
    }

    /**
     * Fluent setter for a cross-target restriction imposed on the whole set of chosen targets of a
     * multi-target ability (CR 601.2c), beyond the per-position filters (e.g. Gauntlets of Chaos'
     * "shares one of those types with it"). Returns this ability for chaining in card constructors.
     */
    public ActivatedAbility withMultiTargetConstraint(MultiTargetConstraint constraint) {
        this.multiTargetConstraint = constraint;
        return this;
    }

    /** Marks one target position as chosen by the opponent who controls the first target. */
    public ActivatedAbility withOpponentChosenTarget(int targetIndex, TargetFilter targetFilter) {
        this.opponentChosenTargetIndex = targetIndex;
        this.opponentChosenTargetFilter = targetFilter;
        return this;
    }

    /** Marks one target position as chosen by an opponent selected by the ability's controller. */
    public ActivatedAbility withOpponentChosenTargetByController(int targetIndex, TargetFilter targetFilter) {
        this.opponentChosenTargetIndex = targetIndex;
        this.opponentChosenTargetFilter = targetFilter;
        this.controllerChoosesOpponentForTarget = true;
        return this;
    }

    /**
     * Whether the ability's only target is chosen by an opponent rather than by its controller
     * (Nova Pentacle, Echo Chamber): the controller announces no target when activating it.
     */
    public boolean isSoleTargetChosenByOpponent() {
        return opponentChosenTargetIndex == 0;
    }

    /** Allows one permanent to be selected in more than one target group. */
    public ActivatedAbility withAllowSharedTargets() {
        this.allowSharedTargets = true;
        return this;
    }

    /**
     * Fluent setter for a "Activate only if you control N or more [matching] permanents" restriction
     * (e.g. Leechridden Swamp's "two or more black permanents"). {@code description} is the plural
     * noun phrase used in the activation error message. Returns this ability for chaining.
     */
    public ActivatedAbility withRequiredControlledPermanents(PermanentPredicate predicate, int count, String description) {
        this.requiredControlledPermanentPredicate = predicate;
        this.requiredControlledPermanentCount = count;
        this.requiredControlledPermanentDescription = description;
        return this;
    }

    /**
     * Fluent setter marking this ability's cost as including the untap symbol {@code {Q}}: the
     * source permanent must be tapped to activate, and paying the cost untaps it (e.g. Order of
     * Whiteclay). Returns this ability for chaining in card constructors.
     */
    public ActivatedAbility withRequiresUntap() {
        this.requiresUntap = true;
        return this;
    }

    /** Marks this ability as requiring another activated ability on its source permanent. */
    public ActivatedAbility withRequiresAnotherActivatedAbility() {
        this.requiresAnotherActivatedAbility = true;
        return this;
    }

    /**
     * Fluent setter for an "Activate only if there are N or more [matching] cards in your graveyard"
     * restriction (e.g. Gate to the Afterlife's "six or more creature cards in your graveyard").
     * {@code description} is the noun phrase spliced into the activation error message. Counts only
     * non-token cards in the controller's own graveyard. Returns this ability for chaining.
     */
    public ActivatedAbility withRequiredGraveyardCards(CardPredicate predicate, int count, String description) {
        this.requiredGraveyardCardPredicate = predicate;
        this.requiredGraveyardCardCount = count;
        this.requiredGraveyardCardDescription = description;
        return this;
    }

    /**
     * Fluent setter for a compound "Activate only if …" restriction expressed as a {@link Condition}
     * (e.g. Wall of Forgotten Pharaohs' "you control a Desert or there is a Desert card in your
     * graveyard"). {@code description} is the full error message shown when the condition is not met.
     * Returns this ability for chaining.
     */
    public ActivatedAbility withActivationCondition(Condition condition, String description) {
        this.activationCondition = condition;
        this.activationConditionDescription = description;
        return this;
    }

    /**
     * Fluent setter for a "activate only if you have N or more cards in your hand" restriction
     * (e.g. Resonating Lute). Returns this ability for chaining in card constructors.
     */
    public ActivatedAbility withMinCardsInHand(int minCards) {
        this.minCardsInHandToActivate = minCards;
        return this;
    }

    /**
     * Fluent setter for an "activate only if you have N or fewer cards in your hand" restriction
     * (e.g. Dread Wanderer's "one or fewer cards in hand"). Returns this ability for chaining in
     * card constructors.
     */
    public ActivatedAbility withMaxCardsInHand(int maxCards) {
        this.maxCardsInHandToActivate = maxCards;
        return this;
    }

    /**
     * Fluent setter marking this ability as activatable by any player, not just the source's
     * controller (e.g. Oona's Prowler's "Any player may activate this ability."). Returns this
     * ability for chaining in card constructors.
     */
    public ActivatedAbility withActivatableByAnyPlayer() {
        this.activatableByAnyPlayer = true;
        return this;
    }

    /** Makes the ability reachable only by the source card's owner, including after control changes. */
    public ActivatedAbility withActivatableOnlyByOwner() {
        this.activatableByAnyPlayer = true;
        this.activatableOnlyByOwner = true;
        return this;
    }

    /**
     * Narrows {@link #withActivatableByAnyPlayer()} to the controller of the permanent this Aura
     * is attached to (Volrath's Curse: "That creature's controller may sacrifice a permanent…").
     * Chain both flags: the any-player flag makes the ability reachable from a battlefield the
     * activator doesn't control, this one rejects every player except the enchanted permanent's
     * controller. Returns this ability for chaining in card constructors.
     */
    public ActivatedAbility withActivatableOnlyByEnchantedPermanentController() {
        this.activatableOnlyByEnchantedPermanentController = true;
        return this;
    }

    /** Marks this Aura ability as using its enchanted permanent's mana cost. */
    public ActivatedAbility withManaCostOfEnchantedPermanent() {
        this.manaCostOfEnchantedPermanent = true;
        return this;
    }

    /**
     * Narrows {@link #withActivatableByAnyPlayer()} to the opponents of the source permanent's
     * controller (Soul Ransom: "Only your opponents may activate this ability."). Chain both flags:
     * the any-player flag makes the ability reachable from a battlefield the activator doesn't
     * control, this one rejects the source's own controller. Returns this ability for chaining in
     * card constructors.
     */
    public ActivatedAbility withActivatableOnlyByOpponents() {
        this.activatableOnlyByOpponents = true;
        return this;
    }

    /**
     * Whether {@code playerId} is a player this ability lets activate it, judged only by who may activate it: the
     * source's controller unless the ability says otherwise (CR 602.2), any player when
     * {@link #isActivatableByAnyPlayer()}, then narrowed as {@link #activatorRestrictionViolation} describes. Costs,
     * timing and locks are not considered.
     *
     * @param sourceControllerId             the controller of the ability's source
     * @param sourceOwnerId                  the owner of the ability's source
     * @param enchantedPermanentControllerId the controller of the permanent the source is attached to, or
     *                                       {@code null} when it is attached to none
     */
    public boolean permitsActivator(UUID playerId, UUID sourceControllerId, UUID sourceOwnerId,
                                    UUID enchantedPermanentControllerId) {
        if (!playerId.equals(sourceControllerId) && !activatableByAnyPlayer) {
            return false;
        }
        return activatorRestrictionViolation(playerId, sourceControllerId, sourceOwnerId,
                enchantedPermanentControllerId) == null;
    }

    /** Whether this ability narrows who may activate it (see {@link #activatorRestrictionViolation}). */
    public boolean hasActivatorRestriction() {
        return activatableOnlyByEnchantedPermanentController || activatableOnlyByOwner
                || activatableOnlyByGrantingPlayer || activatableOnlyByOpponents;
    }

    /**
     * The narrowing of who may activate this ability that {@code playerId} falls outside of, as the message telling
     * them so, or {@code null} when they are within all of them: only the enchanted permanent's controller, only the
     * source's owner, only the player who granted it, only the source controller's opponents. Who may reach the
     * ability at all (its controller, or any player) is not part of this.
     */
    public String activatorRestrictionViolation(UUID playerId, UUID sourceControllerId, UUID sourceOwnerId,
                                                UUID enchantedPermanentControllerId) {
        if (activatableOnlyByEnchantedPermanentController && !playerId.equals(enchantedPermanentControllerId)) {
            return "Only the enchanted permanent's controller may activate this ability";
        }
        if (activatableOnlyByOwner && !playerId.equals(sourceOwnerId)) {
            return "Only this permanent's owner may activate this ability";
        }
        if (activatableOnlyByGrantingPlayer && !playerId.equals(grantingPlayerId)) {
            return "Only the player who granted this ability may activate it";
        }
        if (activatableOnlyByOpponents && playerId.equals(sourceControllerId)) {
            return "Only your opponents may activate this ability";
        }
        return null;
    }

    public ActivatedAbility withActivatableOnlyByGrantingPlayer() {
        this.activatableByAnyPlayer = true;
        this.activatableOnlyByGrantingPlayer = true;
        return this;
    }

    /** Returns a copy marked as one distinct acquisition of this ability (see {@link #acquisitionId}). */
    public ActivatedAbility withAcquisitionId(UUID id) {
        ActivatedAbility copy = copyWith(grantSourcePermanentId, maxActivationsPerTurn);
        copy.acquisitionId = id;
        return copy;
    }

    /** Returns a copy as gained through {@code gainLink} (see {@link #gainLink}). */
    public ActivatedAbility withGainLink(String gainLink) {
        ActivatedAbility copy = copyWith(grantSourcePermanentId, maxActivationsPerTurn);
        copy.gainLink = gainLink;
        return copy;
    }

    public ActivatedAbility withGrantingPlayer(UUID playerId) {
        if (!activatableOnlyByGrantingPlayer) {
            return this;
        }
        ActivatedAbility copy = copyWith(grantSourcePermanentId, maxActivationsPerTurn);
        copy.grantingPlayerId = playerId;
        return copy;
    }

    /**
     * Whether this ability carries a target during activation. An ability-side target filter is
     * itself a target declaration, even when its effect target specs are neutral (for example,
     * an ability that looks at a target player's library).
     */
    public boolean isNeedsTarget() {
        return targetFilter != null
                || !multiTargetFilters.isEmpty()
                || effects.stream().anyMatch(e -> {
                    TargetSpec spec = e.targetSpec();
                    return spec.admits(TargetPredicate.Kind.PLAYER)
                            || spec.admits(TargetPredicate.Kind.PERMANENT)
                            || spec.admits(TargetPredicate.Kind.GRAVEYARD_CARD)
                            || spec.admits(TargetPredicate.Kind.EXILED_CARD);
                });
    }

    public boolean isMultiTarget() {
        return !multiTargetFilters.isEmpty();
    }

    /**
     * Clamps the configured minimum and maximum target counts to the paid X.
     * For an uncapped "X target" requirement, use {@link #withExactXTargets()}.
     */
    public ActivatedAbility withXScaledTargets() {
        this.xScaledTargets = true;
        return this;
    }

    /**
     * Requires exactly X targets, including zero when X is zero. Fixed constructor target bounds
     * do not apply; use the constructor taking a single target filter without numeric limits.
     */
    public ActivatedAbility withExactXTargets() {
        this.exactXTargets = true;
        return this;
    }

    /** Marks the target count as scaling with counters of the given type on the source permanent. */
    public ActivatedAbility withSourceCounterScaledTargets(CounterType counterType) {
        this.sourceCounterScaledTargetsType = counterType;
        return this;
    }

    /** Sets a dynamic maximum target count evaluated when this ability is activated. */
    public ActivatedAbility withDynamicMaxTargets(DynamicAmount amount) {
        this.dynamicMaxTargets = amount;
        return this;
    }

    /**
     * Routes the targets announced with this cycling ability to the card's
     * {@code Triggers.youCycleThisCard()} trigger ("When you cycle this card, destroy up to X target
     * artifacts"), so the cycling ability's draw is a separate stack object that doesn't depend on
     * those targets.
     */
    public ActivatedAbility withCyclingTriggerTargets() {
        this.cyclingTriggerTargets = true;
        return this;
    }

    /**
     * As {@link #withCyclingTriggerTargets()}, but when no target is announced with the cycling
     * ability the card's {@code Triggers.youCycleThisCard()} trigger chooses its target when it is put on the
     * stack (CR 603.3d) instead of being dropped; the card must carry a card-level target filter.
     */
    public ActivatedAbility withCyclingTriggerTargetsChosenOnTriggerIfOmitted() {
        this.cyclingTriggerTargets = true;
        this.cyclingTriggerTargetsChosenOnTriggerIfOmitted = true;
        return this;
    }

    /**
     * As {@link #withCyclingTriggerTargets()}, for a trigger that reads "up to N target ...": choosing
     * no targets is legal, so the card's {@code Triggers.youCycleThisCard()} trigger still goes on the stack when
     * none are announced (CR 601.2c, CR 603.3d).
     */
    public ActivatedAbility withCyclingTriggerUpToTargets() {
        this.cyclingTriggerTargets = true;
        this.cyclingTriggerWithoutTargets = true;
        return this;
    }

    public boolean isCyclingTriggerWithoutTargets() {
        return cyclingTriggerWithoutTargets;
    }

    public boolean isCyclingTriggerTargetsChosenOnTriggerIfOmitted() {
        return cyclingTriggerTargetsChosenOnTriggerIfOmitted;
    }

    public boolean isCyclingTriggerTargets() {
        return cyclingTriggerTargets;
    }

    public boolean isXScaledTargets() {
        return exactXTargets || xScaledTargets || sourceCounterScaledTargetsType != null;
    }

    /** Marks the ability as requiring a player-chosen xValue for a dynamic non-mana cost. */
    public ActivatedAbility withXValue() {
        this.requiresXValue = true;
        return this;
    }


    /** Marks the modal choice as part of activating this ability rather than resolving it. */
    public ActivatedAbility withModalChoiceAtActivation() {
        this.modalChoiceAtActivation = true;
        return this;
    }

    public boolean isModalChoiceAtActivation() {
        return modalChoiceAtActivation;
    }

    /** Marks the modal ability as allowing each mode only once per permanent object. */
    public ActivatedAbility withModalModesMustBeUnused() {
        this.modalModesMustBeUnused = true;
        return this;
    }

    public boolean isModalModesMustBeUnused() {
        return modalModesMustBeUnused;
    }

    public ChooseOneEffect modalEffectAtActivation() {
        if (!modalChoiceAtActivation) {
            return null;
        }
        return effects.stream()
                .filter(ChooseOneEffect.class::isInstance)
                .map(ChooseOneEffect.class::cast)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Modal activated ability has no ChooseOneEffect"));
    }

    /** This ability once its mode {@code mode} (as encoded for the activation) is chosen: only that mode's effects. */
    public ActivatedAbility withModeChosen(int mode) {
        ActivatedAbility chosen = withEffects(EffectResolution.resolveEffects(effects, null,
                modalEffectAtActivation().decodeModeIndices(mode).getFirst()));
        chosen.modalChoiceAtActivation = false;
        chosen.modalModesMustBeUnused = false;
        return chosen;
    }

    /** As {@link #withXValue()}, but X is capped by the +1/+1 counters among all creatures you control. */
    public ActivatedAbility withXValueFromControlledCreatureCounters() {
        this.requiresXValue = true;
        this.xValueFromControlledCreatureCounters = true;
        return this;
    }

    /** Marks the ability as choosing X from cards of the given color in the controller's hand. */
    public ActivatedAbility withXValueFromCardsInHand(CardColor color) {
        this.requiresXValue = true;
        this.xValueFromCardsInHandColor = color;
        return this;
    }

    /**
     * Minimum number of targets required for the given X. Exact-X abilities require X targets;
     * bounded X scaling clamps the configured minimum to X (zero permits fewer targets).
     */
    public int getEffectiveMinTargets(int xValue) {
        if (exactXTargets) {
            return xValue;
        }
        return isXScaledTargets() ? Math.min(xValue, minTargets) : minTargets;
    }

    /** Maximum target count: X for exact-X abilities, or the configured bound clamped to X when X-scaled. */
    public int getEffectiveMaxTargets(int xValue) {
        if (exactXTargets) {
            return xValue;
        }
        return isXScaledTargets() ? Math.min(xValue, maxTargets) : maxTargets;
    }

    /** Applies a dynamic maximum target count after paid-X/counter scaling. */
    public int getEffectiveMaxTargets(int xValue, int dynamicMaxTargets) {
        return Math.min(getEffectiveMaxTargets(xValue), Math.max(0, dynamicMaxTargets));
    }

    public boolean isNeedsSpellTarget() {
        return effects.stream().anyMatch(EffectResolution::targetsSpellOnStack);
    }

    /** Whether this activated ability produces mana without targeting or using a loyalty cost. */
    public boolean isManaAbility() {
        if (isNeedsTarget() || isNeedsSpellTarget() || loyaltyCost != null) {
            return false;
        }
        return effects.stream()
                .filter(effect -> !(effect instanceof CostEffect))
                .anyMatch(ManaProducingEffect::addsManaWhenResolved);
    }

    /**
     * Whether this ability's activation cost, everything before the colon (CR 602.1a), contains {X}: one its player
     * chooses the value of, in its mana cost or its waterbend cost, or one its text defines (CR 107.3c).
     */
    public boolean hasXInActivationCost() {
        String mana = getTotalManaCost();
        return mana != null && new ManaCost(mana).hasX() || definesXInActivationCost();
    }

    /**
     * The mana part of this ability's activation cost: its mana cost and the generic mana of its waterbend cost, which
     * its player may pay by tapping permanents instead (CR 701.67b); {@code null} when it has neither.
     */
    public String getTotalManaCost() {
        String total = manaCost;
        for (CardEffect effect : effects) {
            if (effect instanceof WaterbendCost waterbend) {
                total = (total == null ? "" : total) + waterbend.manaCost();
            }
        }
        return total;
    }

    /** Whether this ability's text defines the value of an {X} in its activation cost (CR 107.3c). */
    public boolean definesXInActivationCost() {
        return effects.stream().anyMatch(effect -> effect instanceof IncreaseActivationCostEffect increase
                && increase.definesX());
    }

    /** Whether this activated ability is an equip ability. */
    public boolean isEquipAbility() {
        return effects.stream().anyMatch(effect -> effect instanceof EquipEffect equip
                && !equip.permitsCreatureEquipment());
    }

    /**
     * Whether this activation targets a spell on the stack. An ability that can only ever target a
     * spell (Spiketail Hatchling) has a single legal zone, so an activation may leave the zone unset
     * and still mean the stack. A dual "target spell or permanent" ability (Eight-and-a-Half-Tails)
     * carries a permanent target spec alongside the spell one, so only an explicit
     * {@link Zone#STACK} tells us the spell half was chosen.
     */
    public boolean targetsSpellOnStack(Zone requestedZone) {
        return isNeedsSpellTarget() && (requestedZone == Zone.STACK || isSpellOnlyTarget());
    }

    /**
     * True when no effect offers a permanent target as an alternative to the spell target. A dual
     * spell/permanent target must therefore not be inferred as spell-only merely because its spec
     * also admits a spell leaf.
     */
    private boolean isSpellOnlyTarget() {
        return effects.stream()
                .filter(EffectResolution::targetsSpellOnStack)
                .allMatch(e -> e.targetSpec().admits(TargetPredicate.Kind.SPELL)
                        && !e.targetSpec().admits(TargetPredicate.Kind.PERMANENT));
    }

    /**
     * Whether this is an embalm or eternalize ability. Both keywords are modelled as a
     * graveyard-activated ability that creates a token copy of its source with no mana cost
     * ({@link CreateTokenCopyOfTargetPermanentEffect.CopyExceptions#noManaCost()}). A token-copy ability granted by
     * another card (Assemble from Parts) keeps its mana cost and is not embalm or eternalize.
     * Read by "creature card with eternalize or embalm" searches
     * ({@code CardHasEmbalmOrEternalizePredicate}) and by the "whenever you activate an eternalize
     * or embalm ability" trigger (Vizier of the Anointed).
     */
    public boolean isEmbalmOrEternalize() {
        return effects.stream().anyMatch(effect -> effect instanceof CreateTokenCopyOfTargetPermanentEffect copy
                && copy.subject() instanceof PermanentSubject.Source && copy.exceptions().noManaCost());
    }

    /**
     * Whether this is a cycling ability (or typecycling / landcycling variant). Detected from the
     * ability description's name segment ending in {@code "cycling"} (engine convention —
     * {@code "Cycling {2} …"}, {@code "Islandcycling {2} …"}, {@code "Basic landcycling {2} …"}).
     * The name segment ends at the first brace, parenthesis or em dash, so a cycling cost written
     * in words ({@code "Cycling—Sacrifice a land (…)"}) is recognised too.
     */
    public boolean isCyclingAbility() {
        if (description == null) {
            return false;
        }
        int end = description.length();
        for (char stop : new char[] {'{', '(', '\u2014'}) {
            int index = description.indexOf(stop);
            if (index >= 0 && index < end) {
                end = index;
            }
        }
        String namePart = description.substring(0, end).trim();
        return namePart.toLowerCase().endsWith("cycling");
    }
}
