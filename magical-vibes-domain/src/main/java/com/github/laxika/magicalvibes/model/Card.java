package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.SourceCardPower;
import com.github.laxika.magicalvibes.model.condition.BeholdCostPaid;
import com.github.laxika.magicalvibes.model.condition.CastForAlternateCost;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.EntryFactCondition;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.filter.AnyTargetPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.CardIsSelfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBattlePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.EffectInstances;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.GrantAllCreatureTypesToOwnCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.AllCardNamesEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.NinjutsuEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneForTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.RollD20Effect;
import com.github.laxika.magicalvibes.model.effect.RollDiceEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.TextChangedEffects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicate;
import com.github.laxika.magicalvibes.model.effect.StateTriggerEffect;
import com.github.laxika.magicalvibes.model.trigger.ChapterTrigger;
import com.github.laxika.magicalvibes.model.trigger.StateTrigger;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.Trigger;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import lombok.AccessLevel;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

@Getter
@InCopies(value = InCopies.Treatment.SHARED, why = "Frozen once it is in a game.")
public class Card {

    private static final Map<String, OracleData> oracleRegistry = new ConcurrentHashMap<>();
    private static final Map<String, OracleData> embeddedOracleRegistry = new ConcurrentHashMap<>();
    private static volatile OracleDataResolver oracleDataResolver;

    /**
     * Resolves oracle data for a card class whose data has not been registered yet.
     *
     * <p>Production startup eagerly registers every card and leaves this unset. The shared card-test
     * context temporarily retains an on-demand resolver as a compatibility path for tests that do
     * not yet preload their declared cards through {@code @CardUsed}.
     */
    @FunctionalInterface
    public interface OracleDataResolver {
        void resolve(Class<? extends Card> cardClass);
    }

    public static void registerOracle(String className, OracleData data) {
        oracleRegistry.put(className, data);
    }

    /** Keeps card-specific oracle data available across test registry resets. */
    public static void registerEmbeddedOracle(String className, OracleData data) {
        embeddedOracleRegistry.put(className, data);
        oracleRegistry.putIfAbsent(className, data);
    }

    /**
     * Registers oracle data only if the class has none yet. Used for back-face registrations: a
     * back face may name a standalone card class (prepare-spell cards reuse the real spell's
     * class), and the face-level data must not clobber the richer data registered from that
     * card's own printing — Scryfall face nodes can lack fields such as colors.
     */
    public static void registerOracleIfAbsent(String className, OracleData data) {
        oracleRegistry.putIfAbsent(className, data);
    }

        /**
     * The oracle data {@code Card()} would give a card of this class right now, or null when none is
     * registered. Never resolves missing data, so it loads no set.
     */
    public static OracleData findRegisteredOracle(String className) {
        return oracleRegistry.get(className);
    }

    public static void clearOracleRegistry() {
        oracleRegistry.clear();
        oracleRegistry.putAll(embeddedOracleRegistry);
    }

    public static void installOracleDataResolver(OracleDataResolver resolver) {
        oracleDataResolver = resolver;
    }

    public static void uninstallOracleDataResolver(OracleDataResolver resolver) {
        if (oracleDataResolver == resolver) {
            oracleDataResolver = null;
        }
    }

    private final UUID id;
    /**
     * When true, this card is live in a game (part of a deck, on the stack, or wrapped in a
     * {@link Permanent}) and must no longer be mutated: live Card instances are shared with AI
     * simulation copies ({@code GameData.simulationCopy()}), so any mutation would leak between
     * the real game and simulated games. Runtime state belongs on the {@code Permanent}, the
     * {@code StackEntry}, or {@code GameData} — or mutate a {@link #createRuntimeCopy()} instead.
     */
    @Getter(AccessLevel.NONE)
    private boolean frozen;
    /**
     * The player who owns this card — the player whose deck it started the game in. Stamped once
     * at game setup ({@code GameSetupService}) and preserved across zone changes. Engine-created
     * cards normally leave this {@code null}; token cards created for a player's library are owned
     * by that player. Distinct from control: used to evaluate "a spell you don't own" (e.g. Nita,
     * Forum Conciliator).
     */
    private UUID ownerId;
    private String name;
    private CardType type;
    private String manaCost;
    private Integer combinedManaValue;
    /** Cached parsed ManaCost, invalidated on setManaCost. */
    @Getter(AccessLevel.NONE)
    private ManaCost parsedManaCost;
    private CardColor color;
    private List<CardColor> colors = List.of();
    /**
     * Display-only colour identity, used to tint a land's frame. Never a rules characteristic: no
     * colour predicate may read it, because a land is colourless under CR 202.2.
     */
    private List<CardColor> colorIdentity = List.of();
    /** Each half of a split card with only its own characteristics (CR 709.3b); empty otherwise. */
    private List<OracleData> splitHalves = List.of();
    /**
     * The whole split card, with both halves' combined characteristics, that this runtime copy was
     * cast from as one half; null otherwise. Only the cast half exists on the stack (CR 709.3b), but
     * the card has its combined characteristics again in every other zone (CR 709.4). A frozen
     * snapshot; a copy of this card made with a new identity doesn't keep it.
     */
    private Card splitWholeCard;
    /**
     * The copy effect whose copiable values this card carries (CR 707.2): a fresh id for each card a copy effect
     * builds, kept by its runtime copies; {@code null} for a card that is no copy. A permanent keeps its linked choices
     * under it, so abilities it gets by becoming a copy are linked only to each other (CR 707.7).
     */
    private UUID copyScopeId;

    private Set<CardType> additionalTypes = Set.of();
    private Set<CardSupertype> supertypes = Set.of();
    private List<CardSubtype> subtypes = List.of();
    private String cardText;
    private Integer power;
    private Integer toughness;
    private Set<Keyword> keywords = Set.of();
    /**
     * Instances of a printed stackable-trigger keyword beyond the first ("Prowess, prowess" is one extra
     * {@link Keyword#PROWESS}): each instance triggers separately (CR 702.108b). Scryfall lists a keyword once.
     */
    private Map<Keyword, Integer> extraPrintedKeywordInstances = Map.of();
    /** Persistent starting intensity for digital cards that use the intensity mechanic. */
    private int startingIntensity;
    private Integer loyalty;
    /** Printed defense for Battle permanents (enters with that many defense counters). */
    private Integer defense;
    /**
     * When non-null/non-empty, mana spent on X must come only from these colors
     * (e.g. Consume Spirit = {BLACK}; Soul Burn = {BLACK, RED}).
     */
    private Set<ManaColor> xColorRestrictions;
    /**
     * Optional cast-time ceiling on announced X ("X can't be greater than …"). Evaluated against
     * the casting player when the spell is cast; null means mana alone caps X.
     */
    private DynamicAmount xValueCap;
    private int minimumXValue;
    private String setCode;
    private String collectorNumber;

    private boolean token;
    /** When true, this Saga adds its lore counter at the beginning of its controller's end step. */
    private boolean bedtimeStory;
    /**
     * A token that is also a card, such as a Time Walk token card. Unlike ordinary tokens, these
     * remain in zones other than the battlefield.
     */
    private boolean tokenCard;
    /**
     * A card created by conjure (Alchemy). Conjured cards are not tokens: they count as nontoken,
     * persist in every zone like any other card, and are owned by the player who conjured them.
     */
    private boolean conjured;
    /** "This spell can't be copied." Honored by the copy effect handlers. */
    private boolean cantBeCopied;
    /**
     * When true, the permanent this card becomes is registered for sacrifice at the beginning of
     * the next end step (e.g. the token created by copying a creature spell with Choreographed Sparks).
     */
    private boolean requiresCreatureMana;
    private boolean requiresBasicLandMana;
    private boolean requiresNoMana;
    /**
     * When true, this Aura enchants a player even though it isn't a Curse (e.g. Wheel of Sun and
     * Moon). Curses are recognized automatically; non-Curse "Enchant player" auras must set this.
     */
    private boolean enchantPlayer;
    /** When true, this Aura enchants the shared zone rather than a player or permanent. */
    private boolean enchantZone;
    private int additionalCostPerExtraTarget;
    /** Additional mana symbols required for each target beyond the first. */
    private String additionalManaCostPerExtraTarget;
    /**
     * "This spell costs N life more to cast for each target" (Phyrexian Purge). Unlike
     * {@link #additionalCostPerExtraTarget} this applies to every chosen target, including the
     * first, and is paid in life rather than mana.
     */
    private int additionalLifeCostPerTarget;
    /**
     * When true, the same permanent may be chosen for different target groups (CR 601.2c).
     * By default, targets across groups must be distinct — matching the common MTG pattern
     * where separate "target" instances imply "another". Set this for cards whose oracle text
     * does NOT use "another" and whose target filters can overlap (e.g. "target creature" +
     * "target Merfolk", where a Merfolk satisfies both).
     */
    private boolean allowSharedTargets;
    /** Expanded target positions chosen by an opponent during this spell's announcement. */
    private List<Integer> opponentChosenSpellTargetIndices = List.of();
    /**
     * Whether the targets of this card's attack and combat damage triggers are chosen by the defending player:
     * Erithizon's "of defending player's choice", Bladegriff Prototype's "of that player's choice" (the player it dealt
     * combat damage to).
     */
    private boolean combatTriggerTargetChosenByDefendingPlayer;
    /**
     * Whether this Aura's {@code Triggers.attacks()} trigger is the Aura's own ability ("Whenever enchanted creature
     * attacks, ...", controlled by the Aura's controller) rather than an ability it grants to the enchanted
     * creature ("Enchanted creature has 'Whenever this creature attacks, ...'", controlled by the creature's
     * controller).
     */
    private boolean attackTriggerOwnedByAura;
    /**
     * Whether this Equipment's {@code Triggers.attacks()} trigger is an ability it grants to the equipped creature
     * ("Equipped creature has 'Whenever this creature attacks, ...'", controlled by the creature's
     * controller) rather than the Equipment's own ("Whenever equipped creature attacks, ...").
     */
    private boolean attackTriggerGrantedByEquipment;
    /**
     * Optional cross-target restriction on the whole set of chosen targets (e.g. Rivals' Duel's
     * "two target creatures that share no creature types"), checked at announcement in addition
     * to the per-position filters. Null for spells with no such restriction.
     */
    private MultiTargetConstraint multiTargetConstraint;

    /**
     * The target groups in the order {@code target()} declared them; see {@link #getTargetGroups()}.
     * The spell ability's groups come first and are mirrored in it ({@link SpellAbility#targets()}).
     */
    @Getter(AccessLevel.NONE)
    private final List<TargetGroup> targetGroups = new ArrayList<>();
    @Getter(AccessLevel.NONE)
    private final Map<CardEffect, List<Integer>> effectTargetIndexMap = new IdentityHashMap<>();
    // Runtime override set by modal spells (ChooseOneEffect) at cast time — only ever written on
    // an unfrozen runtime copy (see SpellCastingService's modal copy-on-cast)
    private TargetFilter castTimeTargetFilter;
    private String watermark;
    private Card backFaceCard;
    /** Whether this is a flip card (CR 710.1), its {@link #backFaceCard} the alternative characteristics of a flipped one. */
    private boolean flipCard;
    /** True when this card's face is chosen while it is played from a zone, rather than transformed. */
    private boolean modalDoubleFaced;
    /** True when this card is one half of a meld pair (CR 712.4), a kind of double-faced card that can't transform. */
    private boolean meldCard;
    private List<CastingOption> castingOptions = new ArrayList<>();
    /** Mana costs of the two Room doors, in door order, when this card is a Room. */
    private List<String> roomDoorManaCosts = List.of();
    /** The Room door chosen while this card was cast, carried to its entering permanent. */
    private Integer selectedRoomDoor;
    /** Morph's face-up cost; the face-down cast uses the standard {3} alternate cost. */
    private String morphCost;
    /** Whether the morph ability casts this card as a spell from the battlefield. */
    private boolean spellmorph;
    /** Optional dynamic generic reduction applied to the morph/disguise face-up cost. */
    private DynamicAmount morphCostReduction;
    /** Optional card-reveal component of a morph face-up cost. */
    private RevealCardsFromHandCastingCost morphRevealCost;
    /** Optional permanent-return component of a morph face-up cost. */
    private ReturnPermanentsCost morphAdditionalCost;
    /** Optional permanent-sacrifice component of a morph face-up cost. */
    private SacrificePermanentsCost morphSacrificeCost;
    /** Optional discard component of a morph face-up cost. */
    private DiscardCardTypeCost morphDiscardCost;
    /** Optional life component of a morph face-up cost. */
    private LifeCastingCost morphLifeCost;
    /** Card-specific "cast this spell only when …" restriction, or null for normal timing. Defiant Stand. */
    private SpellCastTimingRestriction spellCastTimingRestriction;
    /**
     * Card-specific "cast this spell only if …" condition, evaluated for the caster when computing
     * playability, or null for no such restriction. Talara's Battalion ("only if you've cast another
     * green spell this turn").
     */
    private Condition castCondition;
    /**
     * Card-specific "you may cast this spell as though it had flash" condition, evaluated for the
     * caster when computing timing, or null for normal timing. The spell is still cast for its
     * normal cost — only the timing permission changes. Swift Reckoning (spell mastery).
     */
    private Condition flashCastCondition;
    /** Optional permanent predicate that makes this spell castable at instant speed when targeted. */
    private PermanentPredicate flashCastTargetPredicate;

    /**
     * Card-specific "this Equipment can be attached only to …" restriction (Konda's Banner), or
     * null when any creature may be equipped. Unlike the equip ability's target filter this is a
     * continuous requirement: an Equipment attached to a permanent that stops matching becomes
     * unattached as a state-based action (CR 704.5n).
     */
    private PermanentPredicate attachRestriction;

    /**
     * The spell, triggered and static abilities, in the order they were added; see
     * {@link #getAbilities()}. The elements are immutable, so a change replaces an element.
     */
    @Getter(AccessLevel.NONE)
    private List<Ability> abilities = new ArrayList<>();
    /** The index of {@link #abilities}, built on first use and dropped whenever they change. */
    @Getter(AccessLevel.NONE)
    private volatile AbilityIndex abilityIndex;
    /**
     * The additional costs to cast this card (CR 601.2b, 601.2f), in the order they were added; see
     * {@link #getCastingCosts()}. They are not part of its spell ability.
     */
    @Getter(AccessLevel.NONE)
    private List<CostEffect> castingCosts = new ArrayList<>();
    /**
     * The card's activated abilities (CR 113.3b), mana abilities included (CR 605.1a), in the order they
     * were added, whatever zones they function from; see {@link #getActivatedAbilities(Zone)}.
     */
    @Getter(AccessLevel.NONE)
    private List<ActivatedAbility> activatedAbilities = new ArrayList<>();
    /** The per-zone views of {@link #activatedAbilities}, built on first use and dropped whenever they change. */
    @Getter(AccessLevel.NONE)
    private volatile Map<Zone, List<ActivatedAbility>> activatedAbilitiesByZone;

    public Card() {
        this.id = UUID.randomUUID();
        Class<? extends Card> cardClass = getClass().asSubclass(Card.class);
        String className = cardClass.getSimpleName();
        OracleData oracle = oracleRegistry.get(className);
        OracleDataResolver resolver = oracleDataResolver;
        if (oracle == null && resolver != null && cardClass != Card.class) {
            resolver.resolve(cardClass);
            oracle = oracleRegistry.get(className);
        }
        if (oracle != null) {
            this.name = oracle.name();
            this.type = oracle.type();
            this.additionalTypes = oracle.additionalTypes();
            this.manaCost = oracle.manaCost();
            this.combinedManaValue = oracle.combinedManaValue();
            this.color = oracle.color();
            this.colors = oracle.colors();
            this.colorIdentity = oracle.colorIdentity();
            this.splitHalves = oracle.splitHalves();
            this.supertypes = oracle.supertypes();
            this.subtypes = oracle.subtypes();
            this.cardText = oracle.cardText();
            this.power = oracle.power();
            this.toughness = oracle.toughness();
            this.keywords = oracle.keywords();
            this.loyalty = oracle.loyalty();
            this.defense = oracle.defense();
            this.watermark = oracle.watermark();
        }
    }

    /** Creates an immutable synthetic card used only to identify a runtime stack entry. */
    public static Card namedRuntimePlaceholder(String name) {
        Card card = new Card();
        card.name = name;
        card.freeze();
        return card;
    }

    /**
     * Copy constructor backing {@link #createRuntimeCopy()}. Copies every field, including the
     * id, but not {@link #frozen} — the copy starts mutable. Collection fields are copied into
     * fresh containers (elements shared: effects, abilities and target groups are immutable). Note
     * the copy is a plain
     * {@code Card} — subclass identity (only used for oracle-registry lookup at construction
     * and {@code getBackFaceClassName()} at set load) is not preserved.
     *
     * <p>MAINTENANCE: when adding a field to Card, copy it here. {@code CardRuntimeCopyTest}
     * fails on any newly declared field to force this update.
     */
    protected Card(Card source) {
        this(source, source.id);
    }

    /** Creates a mutable copy with a fresh card identity, for snapshots of a card's last known state. */
    public Card createCardCopy() {
        return new Card(this, UUID.randomUUID());
    }

    private Card(Card source, UUID id) {
        this.id = id;
        this.ownerId = source.ownerId;
        this.name = source.name;
        this.type = source.type;
        this.manaCost = source.manaCost;
        this.combinedManaValue = source.combinedManaValue;
        this.parsedManaCost = source.parsedManaCost;
        this.color = source.color;
        this.colors = source.colors;
        this.colorIdentity = source.colorIdentity;
        this.splitHalves = source.splitHalves;
        // A fresh-identity copy is a different object, so it can't be restored to this physical card.
        this.splitWholeCard = id.equals(source.id) ? source.splitWholeCard : null;
        this.copyScopeId = source.copyScopeId;
        this.additionalTypes = source.additionalTypes;
        this.supertypes = source.supertypes;
        this.subtypes = source.subtypes;
        this.cardText = source.cardText;
        this.power = source.power;
        this.toughness = source.toughness;
        this.keywords = source.keywords;
        this.extraPrintedKeywordInstances = source.extraPrintedKeywordInstances;
        this.startingIntensity = source.startingIntensity;
        this.loyalty = source.loyalty;
        this.defense = source.defense;
        this.xColorRestrictions = source.xColorRestrictions == null
                ? null
                : EnumSet.copyOf(source.xColorRestrictions);
        this.xValueCap = source.xValueCap;
        this.minimumXValue = source.minimumXValue;
        this.setCode = source.setCode;
        this.collectorNumber = source.collectorNumber;
        this.token = source.token;
        this.bedtimeStory = source.bedtimeStory;
        this.tokenCard = source.tokenCard;
        this.conjured = source.conjured;
        this.cantBeCopied = source.cantBeCopied;
        this.requiresCreatureMana = source.requiresCreatureMana;
        this.requiresBasicLandMana = source.requiresBasicLandMana;
        this.requiresNoMana = source.requiresNoMana;
        this.enchantPlayer = source.enchantPlayer;
        this.enchantZone = source.enchantZone;
        this.additionalCostPerExtraTarget = source.additionalCostPerExtraTarget;
        this.additionalManaCostPerExtraTarget = source.additionalManaCostPerExtraTarget;
        this.additionalLifeCostPerTarget = source.additionalLifeCostPerTarget;
        this.allowSharedTargets = source.allowSharedTargets;
        this.opponentChosenSpellTargetIndices = source.opponentChosenSpellTargetIndices;
        this.combatTriggerTargetChosenByDefendingPlayer = source.combatTriggerTargetChosenByDefendingPlayer;
        this.attackTriggerOwnedByAura = source.attackTriggerOwnedByAura;
        this.attackTriggerGrantedByEquipment = source.attackTriggerGrantedByEquipment;
        this.multiTargetConstraint = source.multiTargetConstraint;
        this.targetGroups.addAll(source.targetGroups);
        source.effectTargetIndexMap.forEach((effect, targetIndices) ->
                this.effectTargetIndexMap.put(effect, new ArrayList<>(targetIndices)));
        this.castTimeTargetFilter = source.castTimeTargetFilter;
        this.watermark = source.watermark;
        this.backFaceCard = source.backFaceCard;
        this.flipCard = source.flipCard;
        this.modalDoubleFaced = source.modalDoubleFaced;
        this.meldCard = source.meldCard;
        this.castingOptions = new ArrayList<>(source.castingOptions);
        this.roomDoorManaCosts = List.copyOf(source.roomDoorManaCosts);
        this.selectedRoomDoor = source.selectedRoomDoor;
        this.morphCost = source.morphCost;
        this.spellmorph = source.spellmorph;
        this.morphCostReduction = source.morphCostReduction;
        this.morphRevealCost = source.morphRevealCost;
        this.morphAdditionalCost = source.morphAdditionalCost;
        this.morphSacrificeCost = source.morphSacrificeCost;
        this.morphDiscardCost = source.morphDiscardCost;
        this.morphLifeCost = source.morphLifeCost;
        this.spellCastTimingRestriction = source.spellCastTimingRestriction;
        this.castCondition = source.castCondition;
        this.flashCastCondition = source.flashCastCondition;
        this.flashCastTargetPredicate = source.flashCastTargetPredicate;
        this.attachRestriction = source.attachRestriction;
        this.abilities = new ArrayList<>(source.abilities);
        // The index holds no reference to its card, so the copy shares it until either changes.
        this.abilityIndex = source.abilityIndex;
        this.castingCosts = new ArrayList<>(source.castingCosts);
        this.activatedAbilities = new ArrayList<>(source.activatedAbilities);
        this.activatedAbilitiesByZone = source.activatedAbilitiesByZone;
    }

    /**
     * Creates an unfrozen copy of this card with the same id, for flows that must write
     * cast-time state onto a card (modal spells choosing a mode, AI mode evaluation). The
     * copy replaces the original in the zone it is cast from and travels on from there;
     * the shared original is never mutated.
     */
    public Card createRuntimeCopy() {
        return new Card(this);
    }

    /** Creates an unfrozen copy with a fresh identity, for snapshots that must not alias the original. */
    public Card createRuntimeCopyWithNewId() {
        return new Card(this, UUID.randomUUID());
    }

    /**
     * Creates a mutable, fresh-identity duplicate for a conjure effect. The duplicate is a conjured
     * card, never a token, even when this card is a token or a token card.
     */
    public Card createConjuredCopy() {
        Card copy = new Card(this, UUID.randomUUID());
        copy.token = false;
        copy.tokenCard = false;
        copy.conjured = true;
        return copy;
    }

    /**
     * Creates a runtime copy that keeps this card's non-text-box characteristics and uses the
     * supplied card's rules text, keywords, abilities, and targeting configuration.
     */
    public Card createRuntimeTextBoxCopy(Card textSource) {
        Card copy = new Card(this);
        copy.cardText = textSource.cardText;
        copy.bedtimeStory = textSource.bedtimeStory;
        copy.keywords = textSource.keywords.isEmpty()
                ? Set.of()
                : EnumSet.copyOf(textSource.keywords);
        copy.extraPrintedKeywordInstances = textSource.extraPrintedKeywordInstances;

        copy.abilities = new ArrayList<>(textSource.abilities);
        copy.abilityIndex = textSource.abilityIndex;

        copy.castingCosts = new ArrayList<>(textSource.castingCosts);

        copy.targetGroups.clear();
        copy.effectTargetIndexMap.clear();
        copy.copyTargetingFrom(textSource);

        copy.activatedAbilities = new ArrayList<>(textSource.activatedAbilities);
        copy.activatedAbilitiesByZone = textSource.activatedAbilitiesByZone;
        return copy;
    }

    /**
     * Creates a runtime copy with this card's identity and the supplied face's characteristics.
     * The copy is used for a modal double-faced spell after its face has been chosen; keeping the
     * id from this card lets stack targets and zone movement continue to refer to the physical card.
     */
    public Card createRuntimeCopyWithFace(Card face) {
        Card copy = new Card(this);
        copy.copyFaceCharacteristicsFrom(face);
        return copy;
    }

    private void copyFaceCharacteristicsFrom(Card face) {
        assertMutable();
        this.name = face.name;
        this.type = face.type;
        this.manaCost = face.manaCost;
        this.combinedManaValue = face.combinedManaValue;
        this.parsedManaCost = face.parsedManaCost;
        this.color = face.color;
        this.colors = face.colors;
        this.colorIdentity = face.colorIdentity;
        this.splitHalves = face.splitHalves;
        this.additionalTypes = face.additionalTypes;
        this.supertypes = face.supertypes;
        this.subtypes = face.subtypes;
        this.cardText = face.cardText;
        this.power = face.power;
        this.toughness = face.toughness;
        this.keywords = face.keywords;
        this.extraPrintedKeywordInstances = face.extraPrintedKeywordInstances;
        this.loyalty = face.loyalty;
        this.defense = face.defense;
        this.xColorRestrictions = face.xColorRestrictions == null
                ? null
                : EnumSet.copyOf(face.xColorRestrictions);
        this.xValueCap = face.xValueCap;
        this.minimumXValue = face.minimumXValue;
        this.token = face.token;
        this.bedtimeStory = face.bedtimeStory;
        this.tokenCard = face.tokenCard;
        this.cantBeCopied = face.cantBeCopied;
        this.requiresCreatureMana = face.requiresCreatureMana;
        this.requiresBasicLandMana = face.requiresBasicLandMana;
        this.requiresNoMana = face.requiresNoMana;
        this.enchantPlayer = face.enchantPlayer;
        this.enchantZone = face.enchantZone;
        this.additionalCostPerExtraTarget = face.additionalCostPerExtraTarget;
        this.additionalManaCostPerExtraTarget = face.additionalManaCostPerExtraTarget;
        this.additionalLifeCostPerTarget = face.additionalLifeCostPerTarget;
        this.allowSharedTargets = face.allowSharedTargets;
        this.opponentChosenSpellTargetIndices = face.opponentChosenSpellTargetIndices;
        this.multiTargetConstraint = face.multiTargetConstraint;
        this.targetGroups.clear();
        this.targetGroups.addAll(face.targetGroups);
        this.effectTargetIndexMap.clear();
        face.effectTargetIndexMap.forEach((effect, targetIndices) ->
                this.effectTargetIndexMap.put(effect, new ArrayList<>(targetIndices)));
        this.castTimeTargetFilter = face.castTimeTargetFilter;
        this.watermark = face.watermark;
        this.castingOptions = new ArrayList<>(face.castingOptions);
        this.roomDoorManaCosts = List.copyOf(face.roomDoorManaCosts);
        this.selectedRoomDoor = face.selectedRoomDoor;
        this.morphCost = face.morphCost;
        this.spellmorph = face.spellmorph;
        this.morphCostReduction = face.morphCostReduction;
        this.morphRevealCost = face.morphRevealCost;
        this.morphAdditionalCost = face.morphAdditionalCost;
        this.morphSacrificeCost = face.morphSacrificeCost;
        this.morphDiscardCost = face.morphDiscardCost;
        this.morphLifeCost = face.morphLifeCost;
        this.spellCastTimingRestriction = face.spellCastTimingRestriction;
        this.castCondition = face.castCondition;
        this.flashCastCondition = face.flashCastCondition;
        this.attachRestriction = face.attachRestriction;
        this.abilities = new ArrayList<>(face.abilities);
        this.abilityIndex = face.abilityIndex;
        this.castingCosts = new ArrayList<>(face.castingCosts);
        this.activatedAbilities = new ArrayList<>(face.activatedAbilities);
        this.activatedAbilitiesByZone = face.activatedAbilitiesByZone;
    }

    // ── Freeze guard ─────────────────────────────────────────────────

    /**
     * Marks this card as live: from now on every mutator throws. Called when the card joins
     * live game structures (deck stamping in {@code GameSetupService}, {@code Permanent} and
     * {@code StackEntry} construction). Idempotent.
     */
    public void freeze() {
        this.frozen = true;
    }

    /** Whether {@link #freeze()} has run, so nothing about this card can change any more. */
    public boolean isFrozen() {
        return frozen;
    }

    /**
     * Remembers this card's whole split-card characteristics before one half's characteristics are
     * applied for casting, so the card can be restored when the spell leaves the stack (CR 709.4).
     * Does nothing once a half has already been applied.
     */
    public void rememberSplitWholeCard() {
        assertMutable();
        if (splitWholeCard == null) {
            Card whole = new Card(this);
            whole.freeze();
            splitWholeCard = whole;
        }
    }

    /**
     * Gives this card one split half's own characteristics for casting, remembering the whole card
     * first so it is the whole card again once the spell leaves the stack. While on the stack only
     * the characteristics of the half being cast exist (CR 709.3b).
     */
    public void applySplitHalf(OracleData half) {
        rememberSplitWholeCard();
        setName(half.name());
        setType(half.type());
        setAdditionalTypes(half.additionalTypes());
        setSupertypes(half.supertypes());
        setSubtypes(half.subtypes());
        setManaCost(half.manaCost());
        setColors(half.colors());
        setColor(half.color());
        setCardText(half.cardText());
    }

    /**
     * Whether this is a split card with aftermath: its second half is the back face, cast only from
     * a graveyard (CR 702.127a), so a cast from anywhere else casts its first half.
     */
    public boolean isAftermathSplitCard() {
        return splitHalves.size() >= 2 && graveyardCastHalf() != this;
    }

    /**
     * Whether this is a split card (a Room among them) with the characteristics of both its halves, as it is in every
     * zone except the stack (CR 709.4), and not those of the one half being cast (CR 709.3b).
     */
    public boolean isWholeSplitCard() {
        return splitHalves.size() >= 2 && name != null && name.contains(" // ");
    }

    private void assertMutable() {
        if (frozen) {
            throw new IllegalStateException("Card '" + name + "' (" + id + ") is frozen. Live cards are shared"
                    + " with AI simulation copies and must not be mutated — store runtime state on the Permanent,"
                    + " the StackEntry, or GameData, or mutate a createRuntimeCopy() instead.");
        }
    }

    // ── Guarded setters (hand-written instead of @Setter so assertMutable() runs) ──

    public void setOwnerId(UUID ownerId) { assertMutable(); this.ownerId = ownerId; }
    public void setName(String name) { assertMutable(); this.name = name; }
    public void setType(CardType type) { assertMutable(); this.type = type; }
    public void setColor(CardColor color) { assertMutable(); this.color = color; }
    public void setColors(List<CardColor> colors) { assertMutable(); this.colors = colors; }
    public void setColorIdentity(List<CardColor> colorIdentity) { assertMutable(); this.colorIdentity = colorIdentity; }
    public void setAdditionalTypes(Set<CardType> additionalTypes) { assertMutable(); this.additionalTypes = additionalTypes; }
    public void setSupertypes(Set<CardSupertype> supertypes) { assertMutable(); this.supertypes = supertypes; }
    public void setSubtypes(List<CardSubtype> subtypes) { assertMutable(); this.subtypes = subtypes; }
    public void setCardText(String cardText) { assertMutable(); this.cardText = cardText; }
    public void setPower(Integer power) { assertMutable(); this.power = power; }
    public void setToughness(Integer toughness) { assertMutable(); this.toughness = toughness; }
    public void setKeywords(Set<Keyword> keywords) { assertMutable(); this.keywords = keywords; }
    public void setStartingIntensity(int startingIntensity) {
        assertMutable();
        if (startingIntensity < 0) {
            throw new IllegalArgumentException("Starting intensity cannot be negative");
        }
        this.startingIntensity = startingIntensity;
    }
    public void setLoyalty(Integer loyalty) { assertMutable(); this.loyalty = loyalty; }
    public void setDefense(Integer defense) { assertMutable(); this.defense = defense; }
    /** Restrict X to a single color (Consume Spirit). */
    public void setXColorRestriction(ManaColor xColorRestriction) {
        assertMutable();
        this.xColorRestrictions = xColorRestriction == null ? null : EnumSet.of(xColorRestriction);
    }

    /** Restrict X to one or more colors (Soul Burn: black and/or red). */
    public void setXColorRestrictions(ManaColor first, ManaColor... rest) {
        assertMutable();
        EnumSet<ManaColor> colors = EnumSet.of(first);
        if (rest != null) {
            Collections.addAll(colors, rest);
        }
        this.xColorRestrictions = colors;
    }

    /** Copy/replace the full X-color restriction set (null clears). */
    public void setXColorRestrictions(Set<ManaColor> xColorRestrictions) {
        assertMutable();
        this.xColorRestrictions = xColorRestrictions == null || xColorRestrictions.isEmpty()
                ? null
                : EnumSet.copyOf(xColorRestrictions);
    }

    public boolean hasXColorRestriction() {
        return xColorRestrictions != null && !xColorRestrictions.isEmpty();
    }
    public void setXValueCap(DynamicAmount xValueCap) { assertMutable(); this.xValueCap = xValueCap; }
    public void setMinimumXValue(int minimumXValue) { assertMutable(); this.minimumXValue = minimumXValue; }
    public void setSetCode(String setCode) { assertMutable(); this.setCode = setCode; }
    public void setCollectorNumber(String collectorNumber) { assertMutable(); this.collectorNumber = collectorNumber; }
    public void setToken(boolean token) { assertMutable(); this.token = token; }
    public void setCopyScopeId(UUID copyScopeId) { assertMutable(); this.copyScopeId = copyScopeId; }
    public void setCombinedManaValue(Integer combinedManaValue) { assertMutable(); this.combinedManaValue = combinedManaValue; }
    public void setSplitHalves(List<OracleData> splitHalves) { assertMutable(); this.splitHalves = List.copyOf(splitHalves); }
    public void setBedtimeStory(boolean bedtimeStory) { assertMutable(); this.bedtimeStory = bedtimeStory; }
    public void setTokenCard(boolean tokenCard) { assertMutable(); this.tokenCard = tokenCard; }
    public void setConjured(boolean conjured) { assertMutable(); this.conjured = conjured; }
    public void setCantBeCopied(boolean cantBeCopied) { assertMutable(); this.cantBeCopied = cantBeCopied; }
    public void setRequiresCreatureMana(boolean requiresCreatureMana) { assertMutable(); this.requiresCreatureMana = requiresCreatureMana; }
    public void setRequiresBasicLandMana(boolean requiresBasicLandMana) { assertMutable(); this.requiresBasicLandMana = requiresBasicLandMana; }
    public void setRequiresNoMana(boolean requiresNoMana) { assertMutable(); this.requiresNoMana = requiresNoMana; }
    public void setEnchantPlayer(boolean enchantPlayer) { assertMutable(); this.enchantPlayer = enchantPlayer; }
    public void setEnchantZone(boolean enchantZone) { assertMutable(); this.enchantZone = enchantZone; }
    public void setAdditionalCostPerExtraTarget(int additionalCostPerExtraTarget) { assertMutable(); this.additionalCostPerExtraTarget = additionalCostPerExtraTarget; }
    public void setAdditionalManaCostPerExtraTarget(String additionalManaCostPerExtraTarget) { assertMutable(); this.additionalManaCostPerExtraTarget = additionalManaCostPerExtraTarget; }
    public void setAdditionalLifeCostPerTarget(int additionalLifeCostPerTarget) { assertMutable(); this.additionalLifeCostPerTarget = additionalLifeCostPerTarget; }
    public void setAllowSharedTargets(boolean allowSharedTargets) { assertMutable(); this.allowSharedTargets = allowSharedTargets; }
    public void setOpponentChosenSpellTargetIndices(List<Integer> indices) {
        assertMutable();
        this.opponentChosenSpellTargetIndices = indices == null ? List.of() : List.copyOf(indices);
    }
    public void setCombatTriggerTargetChosenByDefendingPlayer(boolean chosenByDefendingPlayer) {
        assertMutable();
        this.combatTriggerTargetChosenByDefendingPlayer = chosenByDefendingPlayer;
    }
    public void setAttackTriggerOwnedByAura(boolean ownedByAura) {
        assertMutable();
        this.attackTriggerOwnedByAura = ownedByAura;
    }
    public void setAttackTriggerGrantedByEquipment(boolean grantedByEquipment) {
        assertMutable();
        this.attackTriggerGrantedByEquipment = grantedByEquipment;
    }
    public void setMultiTargetConstraint(MultiTargetConstraint multiTargetConstraint) { assertMutable(); this.multiTargetConstraint = multiTargetConstraint; }
    public void setCastTimeTargetFilter(TargetFilter castTimeTargetFilter) { assertMutable(); this.castTimeTargetFilter = castTimeTargetFilter; }
    public void setSpellCastTimingRestriction(SpellCastTimingRestriction spellCastTimingRestriction) { assertMutable(); this.spellCastTimingRestriction = spellCastTimingRestriction; }
    public void setCastCondition(Condition castCondition) { assertMutable(); this.castCondition = castCondition; }
    public void setFlashCastCondition(Condition flashCastCondition) { assertMutable(); this.flashCastCondition = flashCastCondition; }
    public void setFlashCastTargetPredicate(PermanentPredicate flashCastTargetPredicate) { assertMutable(); this.flashCastTargetPredicate = flashCastTargetPredicate; }
    public void setAttachRestriction(PermanentPredicate attachRestriction) { assertMutable(); this.attachRestriction = attachRestriction; }
    public void setWatermark(String watermark) { assertMutable(); this.watermark = watermark; }
    public void setBackFaceCard(Card backFaceCard) { assertMutable(); this.backFaceCard = backFaceCard; this.flipCard = false; }

    /** Makes this a flip card with {@code flippedHalf} as its alternative characteristics (CR 710.1b). */
    public void setFlippedHalf(Card flippedHalf) {
        setBackFaceCard(flippedHalf);
        this.flipCard = true;
    }

    public void setModalDoubleFaced(boolean modalDoubleFaced) { assertMutable(); this.modalDoubleFaced = modalDoubleFaced; }
    public void setMeldCard(boolean meldCard) { assertMutable(); this.meldCard = meldCard; }

    /** Replaces this unfrozen runtime copy with Bombardment's Missile characteristics. */
    public void becomeMissile() {
        assertMutable();
        setName("Missile");
        setType(CardType.SORCERY);
        setManaCost("{R}");
        setColor(CardColor.RED);
        setColors(List.of(CardColor.RED));
        setColorIdentity(List.of(CardColor.RED));
        setAdditionalTypes(Set.of());
        setSubtypes(List.of());
        setCardText("Missile deals 2 damage to any target.");
        setPower(null);
        setToughness(null);
        setLoyalty(null);
        setDefense(null);
        setKeywords(Set.of());
        setXColorRestrictions((Set<ManaColor>) null);
        setXValueCap(null);
        setMinimumXValue(0);
        setCantBeCopied(false);
        setRequiresCreatureMana(false);
        setRequiresBasicLandMana(false);
        setEnchantPlayer(false);
        setEnchantZone(false);
        setAdditionalCostPerExtraTarget(0);
        setAdditionalManaCostPerExtraTarget(null);
        setAdditionalLifeCostPerTarget(0);
        setAllowSharedTargets(false);
        setOpponentChosenSpellTargetIndices(List.of());
        setCombatTriggerTargetChosenByDefendingPlayer(false);
        setAttackTriggerOwnedByAura(false);
        setAttackTriggerGrantedByEquipment(false);
        setMultiTargetConstraint(null);
        setCastTimeTargetFilter(null);
        setSpellCastTimingRestriction(null);
        setCastCondition(null);
        setFlashCastCondition(null);
        setFlashCastTargetPredicate(null);
        setAttachRestriction(null);
        setWatermark(null);
        setBackFaceCard(null);
        setModalDoubleFaced(false);
        castingOptions.clear();
        roomDoorManaCosts = List.of();
        selectedRoomDoor = null;
        morphCost = null;
        spellmorph = false;
        morphCostReduction = null;
        morphRevealCost = null;
        morphAdditionalCost = null;
        morphSacrificeCost = null;
        morphDiscardCost = null;
        morphLifeCost = null;
        targetGroups.clear();
        effectTargetIndexMap.clear();
        abilities.clear();
        abilityIndex = null;
        castingCosts.clear();
        activatedAbilities.clear();
        activatedAbilitiesByZone = null;
        target(new AnyTargetPredicateTargetFilter(
                new PermanentAnyOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentIsPlaneswalkerPredicate(),
                        new PermanentIsBattlePredicate())),
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be any target")).addSpellEffect(DealDamageEffect.toAnyTarget(2));
    }

    // ── Target-first builder API ──────────────────────────────────────

    /** Clears the rules text and ability registrations on a mutable runtime copy. */
    public void clearRulesTextAndAbilities() {
        assertMutable();
        abilities.clear();
        abilityIndex = null;
        castingCosts.clear();
        targetGroups.clear();
        effectTargetIndexMap.clear();
        activatedAbilities.clear();
        activatedAbilitiesByZone = null;
    }

    /**
     * Declares a required target (min=1, max=1) and returns a builder
     * whose {@code addEffect()} associates effects with this target.
     */
    public SpellTarget target(TargetFilter filter) {
        return target(filter, 1, 1);
    }

    /**
     * Declares an unfiltered target with custom min/max counts.
     */
    public SpellTarget target(int minTargets, int maxTargets) {
        return target(null, minTargets, maxTargets);
    }

    /**
     * Declares a target with custom min/max counts and returns a builder
     * whose {@code addEffect()} associates effects with this target.
     */
    public SpellTarget target(TargetFilter filter, int minTargets, int maxTargets) {
        return declareTargetGroup(filter, filter, minTargets, maxTargets, minTargets, maxTargets, false, null, null,
                minTargets);
    }

    public SpellTarget targetWhenGiftPromised(TargetFilter filter, int minTargets, int maxTargets,
                                              int giftPromisedMinTargets) {
        return declareTargetGroup(filter, filter, minTargets, maxTargets, minTargets, maxTargets, false, null, null,
                giftPromisedMinTargets);
    }

    /**
     * Declares a target group whose bounds change when the spell is kicked.
     * The ordinary bounds apply when the spell is not kicked; the kicker bounds apply when it is.
     */
    public SpellTarget targetWhenKicked(TargetFilter filter, int minTargets, int maxTargets,
                                        int kickedMinTargets, int kickedMaxTargets) {
        return targetWhenKicked(filter, filter, minTargets, maxTargets, kickedMinTargets, kickedMaxTargets);
    }

    /**
     * Declares a target group whose target filter and bounds can change when the spell is kicked.
     */
    public SpellTarget targetWhenKicked(TargetFilter filter, TargetFilter kickedFilter,
                                        int minTargets, int maxTargets,
                                        int kickedMinTargets, int kickedMaxTargets) {
        return declareTargetGroup(filter, kickedFilter, minTargets, maxTargets, kickedMinTargets, kickedMaxTargets,
                false, null, null, minTargets);
    }

    /**
     * Declares a target group whose target count scales with the spell's X value
     * ("Destroy X target nonblack creatures" — Dregs of Sorrow). The effective number of
     * targets is bounded by X at cast time; {@code cap} is only a sanity ceiling.
     */
    public SpellTarget targetX(TargetFilter filter, int cap) {
        return declareTargetGroup(filter, filter, 0, cap, 0, cap, true, null, null, 0);
    }

    /**
     * Declares exactly X targets for a spell's X value. The cap is a sanity ceiling for target
     * position handling and should be at least as large as any practical X value.
     */
    public SpellTarget targetExactlyX(TargetFilter filter, int cap) {
        return declareTargetGroup(filter, filter, cap, cap, cap, cap, true, null, null, cap);
    }

    /**
     * Declares an optional target group whose maximum is evaluated when an ETB trigger is put on
     * the stack. The fixed cap is only a sanity ceiling for target-position handling.
     */
    public SpellTarget targetUpTo(DynamicAmount dynamicMaxTargets, TargetFilter filter, int cap) {
        return declareTargetGroup(filter, filter, 0, cap, 0, cap, false, null, dynamicMaxTargets, 0);
    }

    /**
     * Declares a target group whose minimum and maximum are both the evaluated dynamic count.
     * A zero count produces no target, while a positive count requires that many targets.
     */
    public SpellTarget targetWithDynamicCount(DynamicAmount dynamicTargetCount, TargetFilter filter, int cap) {
        return declareTargetGroup(filter, filter, 0, cap, 0, cap, false, dynamicTargetCount, dynamicTargetCount, 0);
    }

    /**
     * Declares a target group whose minimum and maximum are separate evaluated dynamic counts, e.g.
     * "divided among any number of targets" with a positive X, which needs at least one target
     * (Rolling Thunder ruling) and at most X.
     */
    public SpellTarget targetWithDynamicRange(DynamicAmount dynamicMinTargets,
                                              DynamicAmount dynamicMaxTargets, TargetFilter filter, int cap) {
        return declareTargetGroup(filter, filter, 0, cap, 0, cap, false, dynamicMinTargets, dynamicMaxTargets, 0);
    }

    private SpellTarget declareTargetGroup(TargetFilter filter, TargetFilter kickedFilter, int minTargets,
                                           int maxTargets, int kickedMinTargets, int kickedMaxTargets,
                                           boolean xScaled, DynamicAmount dynamicMinTargets,
                                           DynamicAmount dynamicMaxTargets, int giftPromisedMinTargets) {
        assertMutable();
        int index = targetGroups.size();
        targetGroups.add(new TargetGroup(filter, kickedFilter, minTargets, maxTargets, kickedMinTargets,
                kickedMaxTargets, index, xScaled, dynamicMinTargets, dynamicMaxTargets, giftPromisedMinTargets));
        syncSpellTargets();
        return new SpellTarget(this, index);
    }

    /**
     * Gives the target group at {@code index} of this mutable runtime copy exactly {@code count} targets: the number a
     * cast announced for a spell whose number of targets its caster chooses as it is cast ("choose target creature,
     * then another target creature for each time this spell was kicked", CR 601.2c).
     */
    public void setTargetGroupCount(int index, int count) {
        assertMutable();
        targetGroups.set(index, targetGroups.get(index).withCount(count));
        syncSpellTargets();
    }

    /**
     * Limits the target group at {@code index} of this mutable runtime copy to the permanents {@code restriction}
     * matches besides its own filter: what a choice announced before the targets allows ("target creatures of the
     * creature type of your choice", CR 601.2b, 601.2c).
     */
    public void restrictTargetGroup(int index, PermanentPredicate restriction, String errorMessage) {
        assertMutable();
        targetGroups.set(index, targetGroups.get(index).restrictedTo(restriction, errorMessage));
        syncSpellTargets();
    }

    /** Puts the target group at {@code index} in the mode {@code scope}; see {@link SpellTarget#inDistinctScope}. */
    void setTargetGroupDistinctScope(int index, int scope) {
        assertMutable();
        targetGroups.set(index, targetGroups.get(index).inDistinctScope(scope));
        syncSpellTargets();
    }

    /**
     * Called by {@link SpellTarget#addEffect} to map an effect instance to its target index.
     * Wrapper effects (conditional, may) register their inner effects under the same index,
     * because resolution unwraps them before dispatching to the handler — the handler must be
     * able to look up the group by the effect instance it actually receives.
     */
    public void registerEffectTargetIndex(CardEffect effect, int targetIndex) {
        bindEffectToTargetGroup(effect, targetIndex);
        syncSpellTargets();
    }

    private void bindEffectToTargetGroup(CardEffect effect, int targetIndex) {
        if (effect == null) {
            return;
        }
        assertMutable();
        effectTargetIndexMap.computeIfAbsent(effect, ignored -> new ArrayList<>()).add(targetIndex);
        switch (effect) {
            case ConditionalEffect e -> bindEffectToTargetGroup(e.wrapped(), targetIndex);
            // The group is the reflexive ability's own target, unless the carrying ability declares it and the
            // reflexive ability is about it without targeting (QueueReflexiveAbilityEffect.aboutDeclaredTarget).
            case QueueReflexiveAbilityEffect e -> {
                if (e.declaredTarget() == null) bindEffectToTargetGroup(e.effect(), targetIndex);
            }
            case ConditionalReplacementEffect e -> {
                if (e.baseEffect() != null) bindEffectToTargetGroup(e.baseEffect(), targetIndex);
                bindEffectToTargetGroup(e.upgradedEffect(), targetIndex);
            }
            case MayEffect e -> bindEffectToTargetGroup(e.wrapped(), targetIndex);
            case com.github.laxika.magicalvibes.model.effect.TributeNotPaidEffect e ->
                    bindEffectToTargetGroup(e.wrapped(), targetIndex);
            case UnlessPaysEffect e -> {
                bindEffectToTargetGroup(e.ifNotPaid(), targetIndex);
                if (e.ifPaid() != null) bindEffectToTargetGroup(e.ifPaid(), targetIndex);
            }
            case RollD20Effect e -> {
                if (e.zeroOrLess() != null) bindEffectToTargetGroup(e.zeroOrLess(), targetIndex);
                if (e.oneToNine() != null) bindEffectToTargetGroup(e.oneToNine(), targetIndex);
                if (e.tenToNineteen() != null) bindEffectToTargetGroup(e.tenToNineteen(), targetIndex);
                if (e.twenty() != null) bindEffectToTargetGroup(e.twenty(), targetIndex);
            }
            case RollDiceEffect e -> e.branches().stream().filter(Objects::nonNull)
                    .forEach(branch -> bindEffectToTargetGroup(branch, targetIndex));
            // SequenceEffect splices its steps into the resolution list; each step must keep the
            // sequence's target group (fuse halves that bundle multi-step one-target instructions).
            case SequenceEffect e -> {
                for (CardEffect step : e.steps()) {
                    // Once another step has the target, a "when you do" doesn't have it: its ability chooses its own.
                    if (!step.targetsChosenByReflexiveAbility() || e.targetsChosenByReflexiveAbility()) {
                        bindEffectToTargetGroup(step, targetIndex);
                    }
                }
            }
            case ChooseOneForTargetPermanentEffect e -> {
                for (var option : e.options()) {
                    for (CardEffect optionEffect : option.effects()) {
                        bindEffectToTargetGroup(optionEffect, targetIndex);
                    }
                }
            }
            default -> { }
        }
    }

    /**
     * Appends another spell's target declarations and effect bindings to this card.
     * Splice adds the other spell's effects to the host spell, so its target groups must be added
     * to the host's cast-time target layout as well.
     */
    public void appendSpellTargetingFrom(Card source) {
        assertMutable();
        int targetIndexOffset = targetGroups.size();
        int targetPositionOffset = getMultiTargetFilters().size();
        for (TargetGroup sourceTarget : source.targetGroups) {
            targetGroups.add(sourceTarget.atIndex(targetIndexOffset + sourceTarget.getIndex()));
        }
        source.effectTargetIndexMap.forEach((effect, targetIndices) ->
                targetIndices.forEach(targetIndex ->
                        bindEffectToTargetGroup(effect, targetIndexOffset + targetIndex)));
        if (!source.opponentChosenSpellTargetIndices.isEmpty()) {
            List<Integer> appendedIndices = new ArrayList<>(opponentChosenSpellTargetIndices);
            source.opponentChosenSpellTargetIndices.stream()
                    .map(index -> index + targetPositionOffset)
                    .forEach(appendedIndices::add);
            opponentChosenSpellTargetIndices = List.copyOf(appendedIndices);
        }
        syncSpellTargets();
    }

    /**
     * Appends the target groups used by the supplied effects from another card. This is used when
     * an effect copies a permanent but adds an effect whose target declaration belongs to the card
     * creating the copy rather than to the copied permanent.
     */
    public void appendSpellTargetingForEffectsFrom(Card source, Collection<CardEffect> effects) {
        if (source == null || effects == null || effects.isEmpty()) {
            assertMutable();
            return;
        }
        Map<CardEffect, CardEffect> unchanged = new IdentityHashMap<>();
        effects.forEach(effect -> unchanged.put(effect, effect));
        appendSpellTargeting(source, unchanged);
    }

    /**
     * Adds {@code ability}, one of {@code source}'s that an effect gives this card, with the target groups
     * {@code source} declares for it. When this card already has the same ability from the same source, as a copy of a
     * token made by an earlier cast of one card has, the added one gets its own effect instances: the two function
     * independently (CR 113.2c), each with its own targets.
     */
    public void addTriggeredAbilityWithTargetingFrom(Card source, TriggeredAbility ability) {
        assertMutable();
        boolean alreadyBound = ability.effects().stream()
                .anyMatch(registration -> effectTargetIndexMap.containsKey(registration.effect()));
        TriggeredAbility added = alreadyBound
                ? ability.withEffects(ability.effects().stream()
                        .map(registration -> new EffectRegistration(
                                EffectInstances.newInstanceOf(registration.effect()),
                                registration.simultaneousWithPrevious()))
                        .toList())
                : ability;
        addTriggeredAbility(added);
        if (source == null) {
            return;
        }
        Map<CardEffect, CardEffect> addedEffects = new IdentityHashMap<>();
        for (int i = 0; i < ability.effects().size(); i++) {
            addedEffects.put(ability.effects().get(i).effect(), added.effects().get(i).effect());
        }
        appendSpellTargeting(source, addedEffects);
    }

    /** Appends the target groups of the effects of {@code source} that are {@code effects}' keys, bound to its values. */
    private void appendSpellTargeting(Card source, Map<CardEffect, CardEffect> effects) {
        assertMutable();
        Set<CardEffect> effectSet = effects.keySet();
        Set<Integer> sourceTargetIndices = new java.util.HashSet<>();
        for (CardEffect effect : effectSet) {
            List<Integer> targetIndices = source.targetIndicesForEffect(effect);
            if (targetIndices != null) {
                sourceTargetIndices.addAll(targetIndices);
            }
        }
        if (sourceTargetIndices.isEmpty()) {
            return;
        }

        Map<Integer, Integer> targetIndexMap = new HashMap<>();
        for (TargetGroup sourceTarget : source.targetGroups) {
            if (!sourceTargetIndices.contains(sourceTarget.getIndex())) {
                continue;
            }
            int targetIndex = targetGroups.size();
            targetGroups.add(new TargetGroup(
                    sourceTarget.getFilter(),
                    sourceTarget.getKickedFilter(),
                    sourceTarget.getMinTargets(),
                    sourceTarget.getMaxTargets(),
                    sourceTarget.getKickedMinTargets(),
                    sourceTarget.getKickedMaxTargets(),
                    targetIndex,
                    sourceTarget.isXScaled(),
                    sourceTarget.getDynamicMinTargets(),
                    sourceTarget.getDynamicMaxTargets(),
                    sourceTarget.getMinTargets()));
            targetIndexMap.put(sourceTarget.getIndex(), targetIndex);
        }

        for (CardEffect effect : effectSet) {
            List<Integer> targetIndices = source.targetIndicesForEffect(effect);
            if (targetIndices == null) {
                continue;
            }
            targetIndices.forEach(sourceTargetIndex -> {
                Integer targetIndex = targetIndexMap.get(sourceTargetIndex);
                if (targetIndex != null) {
                    bindEffectToTargetGroup(effects.get(effect), targetIndex);
                }
            });
        }
        syncSpellTargets();
    }

    /**
     * Clears runtime target-first declarations. Used by modal spells (ChooseOneEffect) whose chosen
     * mode declares its own {@code target()} slots at cast time, so re-casting the same card instance
     * does not accumulate stale target declarations.
     */
    public void clearRuntimeSpellTargets() {
        assertMutable();
        targetGroups.clear();
        effectTargetIndexMap.clear();
        opponentChosenSpellTargetIndices = List.of();
        syncSpellTargets();
    }

    // ── Derived targeting getters (replace old stored fields) ────────

    /**
     * Returns the target filter for single-target spells, or the first target's
     * filter for multi-target spells. For modal spells, returns the cast-time override.
     */
    public TargetFilter getTargetFilter() {
        return getTargetFilter(false);
    }

    /** Returns the target filter for the selected kicker branch. */
    public TargetFilter getTargetFilter(boolean kicked) {
        if (castTimeTargetFilter != null) return castTimeTargetFilter;
        return getDeclaredTargetFilter(kicked);
    }

    /**
     * Returns the target filter declared by the card's target group, ignoring any cast-time
     * override used by a triggered ability or a modal choice. Aura attachment legality uses this
     * filter because a cast-time target restriction is not an ongoing enchant restriction.
     */
    public TargetFilter getDeclaredTargetFilter() {
        return getDeclaredTargetFilter(false);
    }

    /** Returns the declared target filter for the selected kicker branch. */
    public TargetFilter getDeclaredTargetFilter(boolean kicked) {
        if (targetGroups.isEmpty()) return null;
        return targetGroups.getFirst().getFilter(kicked);
    }

    /**
     * Returns per-position target filters for multi-target spells.
     * Each target group's filter is repeated for its maxTargets count,
     * so that position-based validation matches the correct filter
     * when a group allows multiple targets (e.g. "up to 2 target creatures").
     */
    public List<TargetFilter> getMultiTargetFilters() {
        return getMultiTargetFilters(false);
    }

    /** Returns per-position target filters for the selected kicker branch. */
    public List<TargetFilter> getMultiTargetFilters(boolean kicked) {
        int positionCount = (int) Math.min(Integer.MAX_VALUE, targetGroups.stream()
                .mapToLong(st -> Math.max(st.getMaxTargets(), st.getKickedMaxTargets())).sum());
        return new java.util.AbstractList<>() {
            @Override
            public TargetFilter get(int index) {
                java.util.Objects.checkIndex(index, positionCount);
                int remaining = index;
                for (TargetGroup st : targetGroups) {
                    int count = Math.max(st.getMaxTargets(), st.getKickedMaxTargets());
                    if (remaining < count) return st.getFilter(kicked);
                    remaining -= count;
                }
                throw new IndexOutOfBoundsException(index);
            }

            @Override
            public int size() {
                return positionCount;
            }
        };
    }

    /**
     * Returns the minimum total number of targets required.
     */
    public int getMinTargets() {
        return targetGroups.stream().mapToInt(TargetGroup::getMinTargets).sum();
    }

    /**
     * Returns an additional minimum target count imposed by an alternate cost, such as awaken.
     * Normal spell targeting is validated against the prepared spell effects. Target declarations
     * on this card may instead belong to triggered abilities or disappear when cast face down or
     * overloaded, so they must not impose a blanket cast-time minimum here.
     */
    public int getMinTargetsWhenCastForAlternateCost() {
        return 0;
    }

    /**
     * Returns the maximum total number of targets allowed.
     */
    public int getMaxTargets() {
        // Saturates so an "any number of targets" group (Integer.MAX_VALUE) beside others can't overflow.
        return (int) Math.min(Integer.MAX_VALUE, targetGroups.stream()
                .mapToLong(st -> Math.max(st.getMaxTargets(), st.getKickedMaxTargets()))
                .sum());
    }

    /**
     * Returns true if any target group scales its target count with the spell's X value.
     */
    public boolean hasXScaledTargets() {
        return targetGroups.stream().anyMatch(TargetGroup::isXScaled);
    }

    public boolean hasDynamicTargetCount() {
        return targetGroups.stream().anyMatch(st -> st.getDynamicMinTargets() != null
                || st.getDynamicMaxTargets() != null);
    }

    /**
     * Returns the minimum total number of targets required for the given X value.
     * X-scaled groups contribute {@code min(xValue, minTargets)}; others contribute their static minimum.
     */
    public int getEffectiveMinTargets(int xValue) {
        return getEffectiveMinTargets(xValue, false);
    }

    /** Returns the minimum total number of targets for the given X value and kicker state. */
    public int getEffectiveMinTargets(int xValue, boolean kicked) {
        return getEffectiveMinTargets(xValue, kicked, false);
    }

    public int getEffectiveMinTargets(int xValue, boolean kicked, boolean giftPromised) {
        return targetGroups.stream()
                .mapToInt(st -> {
                    int min = giftPromised
                            ? st.getGiftPromisedMinTargets()
                            : kicked ? st.getKickedMinTargets() : st.getMinTargets();
                    return st.isXScaled() ? Math.min(xValue, min) : min;
                })
                .sum();
    }

    /**
     * Returns the maximum total number of targets allowed for the given X value.
     * X-scaled groups contribute {@code min(xValue, maxTargets)}; others contribute their static maximum.
     */
    public int getEffectiveMaxTargets(int xValue) {
        return getEffectiveMaxTargets(xValue, false);
    }

    /** Returns the maximum total number of targets for the given X value and kicker state. */
    public int getEffectiveMaxTargets(int xValue, boolean kicked) {
        return targetGroups.stream()
                .mapToInt(st -> {
                    int max = kicked ? st.getKickedMaxTargets() : st.getMaxTargets();
                    return st.isXScaled() ? Math.min(xValue, max) : max;
                })
                .sum();
    }

    /**
     * Every target group the card declares, in order: the spell ability's first (see
     * {@link #getSpellTargetGroups()}), then those bound to its other abilities' effects. A group's index is its
     * position.
     */
    public List<TargetGroup> getTargetGroups() {
        return Collections.unmodifiableList(targetGroups);
    }

    /**
     * The target groups of the spell this card is cast as: its spell ability's
     * ({@link SpellAbility#targets()}), or, for a card without one (an Aura spell, whose enchant
     * ability defines its target, CR 303.4a), every group it declares.
     */
    public List<TargetGroup> getSpellTargetGroups() {
        SpellAbility spell = spellAbilityOrNull();
        return spell == null ? getTargetGroups() : spell.targets();
    }

    /**
     * The restriction between the targets of this card's triggered ability with {@code effects}. "For each player, up to
     * one target creature that player controls" is one instruction with several targets, so an ability whose target
     * groups each take one ("target Mutant fights another target creature named Fenric", The Curse of Fenric) has none.
     */
    public MultiTargetConstraint getMultiTargetConstraint(List<CardEffect> effects) {
        if (multiTargetConstraint == null || !multiTargetConstraint.tiesTargetsToPlayers()) {
            return multiTargetConstraint;
        }
        List<TargetGroup> groups = targetGroups.stream()
                .filter(group -> effects.stream().anyMatch(effect -> isEffectBoundToTargetGroup(effect, group.getIndex())))
                .toList();
        return !groups.isEmpty() && groups.stream()
                .allMatch(group -> Math.max(group.getMaxTargets(), group.getKickedMaxTargets()) <= 1)
                ? null : multiTargetConstraint;
    }

    /**
     * Returns the target index for the given effect instance, or -1 if not mapped.
     */
    public int getEffectTargetIndex(CardEffect effect) {
        return getEffectTargetIndex(effect, 0);
    }

    /**
     * Returns the target index for a particular occurrence of an effect instance. Repeatable modal
     * spells can insert the same immutable effect object more than once, with a distinct target
     * group for each selection.
     */
    public int getEffectTargetIndex(CardEffect effect, int occurrence) {
        List<Integer> targetIndices = targetIndicesForEffect(effect);
        if (targetIndices == null || occurrence < 0 || occurrence >= targetIndices.size()) {
            return -1;
        }
        return targetIndices.get(occurrence);
    }

    public boolean hasEffectTargetIndex(CardEffect effect) {
        return targetIndicesForEffect(effect) != null;
    }

    public boolean isEffectBoundToTargetGroup(CardEffect effect, int groupIndex) {
        List<Integer> targetIndices = targetIndicesForEffect(effect);
        return targetIndices != null && targetIndices.contains(groupIndex);
    }

    /**
     * Whether every effect bound to the spell target group is gated on the card's own alternative cost having been
     * paid ({@link CastForAlternateCost}, e.g. awaken's "target land you control"). Such a group's targets exist
     * only for that cost, so a cast that doesn't pay it may not choose any.
     */
    public boolean isTargetGroupOnlyForAlternateCost(int groupIndex) {
        return isTargetGroupOnlyFor(groupIndex, CastForAlternateCost.class);
    }

    /**
     * Whether every effect bound to the spell target group is gated on the spell's behold cost having been paid
     * ({@link BeholdCostPaid}, Hulk's Thunderclap's "If this spell's additional cost was paid, destroy target ..."):
     * the spell requires those targets only if that cost is paid (CR 601.2c).
     */
    public boolean isTargetGroupOnlyForBeholdCost(int groupIndex) {
        return isTargetGroupOnlyFor(groupIndex, BeholdCostPaid.class);
    }

    private boolean isTargetGroupOnlyFor(int groupIndex, Class<? extends Condition> paid) {
        List<CardEffect> bound = getCastingCostsAndSpellEffects().stream()
                .filter(effect -> isEffectBoundToTargetGroup(effect, groupIndex))
                .toList();
        return !bound.isEmpty() && bound.stream().allMatch(effect ->
                effect instanceof ConditionalEffect conditional && paid.isInstance(conditional.condition()));
    }

    /** Returns every effect registered against the target group, regardless of its effect slot. */
    public List<CardEffect> getEffectsBoundToTargetGroup(int groupIndex) {
        return effectTargetIndexMap.entrySet().stream()
                .filter(entry -> entry.getValue().contains(groupIndex))
                .map(Map.Entry::getKey)
                .toList();
    }

    private List<Integer> targetIndicesForEffect(CardEffect effect) {
        List<Integer> targetIndices = effectTargetIndexMap.get(effect);
        if (targetIndices == null) {
            targetIndices = effectTargetIndexMap.get(TextChangedEffects.printed(effect));
        }
        if (targetIndices != null) {
            return targetIndices;
        }
        if (effect instanceof ConditionalEffect conditional) {
            return targetIndicesForEffect(conditional.wrapped());
        }
        if (effect instanceof SequenceEffect sequence) {
            // A sequence assembled at resolution (a reflexive trigger's counters-then-phase-out) targets
            // through whichever of its steps the card bound to a target group.
            for (CardEffect step : sequence.steps()) {
                List<Integer> stepIndices = targetIndicesForEffect(step);
                if (stepIndices != null) {
                    return stepIndices;
                }
            }
        }
        return null;
    }

    /**
     * True if any spell effect is bound (via {@code target(...).addEffect(...)}) to the given target
     * group. A group with no bound effect is a bare positional target that another effect reads by
     * index (e.g. Blood Feud's first fight target, read by the {@code FightTargetsEffect} bound to the
     * second group); such a group is never a gated-out trigger group.
     */
    public boolean bindsEffectToTargetGroup(int groupIndex) {
        return effectTargetIndexMap.values().stream().anyMatch(indices -> indices.contains(groupIndex));
    }

    /**
     * Whether the target group of this instant or sorcery is no target of the spell but one another ability chooses as
     * it is put on the stack (CR 603.3d): it is bound to effects of a triggered ability (a cycling or haunt trigger's
     * target), or to what a reflexive ability the spell makes does ("when you do, up to one target creature you control
     * fights target creature an opponent controls"), and to none of the spell's own effects. The groups of chosen modes
     * and of spliced text are the spell's.
     */
    public boolean isTargetGroupOfAnotherAbility(int groupIndex) {
        if (!hasType(CardType.INSTANT) && !hasType(CardType.SORCERY)) {
            return false;
        }
        List<CardEffect> spellEffects = getCastingCostsAndSpellEffects();
        if (spellEffects.stream().anyMatch(effect -> isEffectBoundToTargetGroup(effect, groupIndex))) {
            return false;
        }
        return getTriggeredAbilities().stream().flatMap(ability -> ability.effects().stream())
                .anyMatch(registration -> isEffectBoundToTargetGroup(registration.effect(), groupIndex))
                || spellEffects.stream().anyMatch(effect -> makesReflexiveAbilityOfTargetGroup(effect, groupIndex));
    }

    private boolean makesReflexiveAbilityOfTargetGroup(CardEffect effect, int groupIndex) {
        return switch (effect) {
            case QueueReflexiveAbilityEffect reflexive -> isEffectBoundToTargetGroup(reflexive.effect(), groupIndex);
            case ConditionalEffect conditional -> makesReflexiveAbilityOfTargetGroup(conditional.wrapped(), groupIndex);
            case MayEffect may -> makesReflexiveAbilityOfTargetGroup(may.wrapped(), groupIndex);
            case RepeatEffect repeat -> makesReflexiveAbilityOfTargetGroup(repeat.effect(), groupIndex);
            case SequenceEffect sequence -> sequence.steps().stream()
                    .anyMatch(step -> makesReflexiveAbilityOfTargetGroup(step, groupIndex));
            default -> false;
        };
    }

    /**
     * Returns true if the target group at the given expanded position allows player targets.
     * Used by the valid target service to determine per-position player targeting in multi-target spells.
     *
     * <p>An explicit group filter defines the legal target kind. Only an unfiltered group inherits
     * player targeting from the effects bound to it.
     */
    public boolean doesPositionAllowPlayerTargets(int expandedPosition) {
        return doesPositionAllowPlayerTargets(expandedPosition, false);
    }

    /** Returns whether a target position allows players for the selected kicker branch. */
    public boolean doesPositionAllowPlayerTargets(int expandedPosition, boolean kicked) {
        if (targetGroups.isEmpty()) return false;
        int cumulative = 0;
        for (TargetGroup st : targetGroups) {
            cumulative += kicked ? st.getKickedMaxTargets() : st.getMaxTargets();
            if (expandedPosition < cumulative) {
                TargetFilter filter = st.getFilter(kicked);
                if (filter != null) {
                    return filter instanceof PlayerPredicateTargetFilter
                            || filter instanceof AnyTargetPredicateTargetFilter;
                }
                int groupIndex = st.getIndex();
                for (Map.Entry<CardEffect, List<Integer>> entry : effectTargetIndexMap.entrySet()) {
                    if (entry.getValue().contains(groupIndex)
                            && entry.getKey().targetSpec().admits(TargetPredicate.Kind.PLAYER)) {
                        return true;
                    }
                }
                return false;
            }
        }
        return false;
    }

    /**
     * Copies targeting configuration from another card (used by spell copy effects): its target groups and the
     * constraint between their targets, which is part of the copied text (CR 707.2). A constraint already set
     * stays when the original has none, so targeting merged in for one retained ability keeps the copy's own.
     */
    public void copyTargetingFrom(Card original) {
        assertMutable();
        for (TargetGroup st : original.targetGroups) {
            targetGroups.add(st.atIndex(st.getIndex()));
        }
        original.effectTargetIndexMap.forEach((effect, targetIndices) ->
                effectTargetIndexMap.put(effect, new ArrayList<>(targetIndices)));
        opponentChosenSpellTargetIndices = original.opponentChosenSpellTargetIndices;
        castTimeTargetFilter = original.castTimeTargetFilter;
        allowSharedTargets = original.allowSharedTargets;
        if (original.multiTargetConstraint != null) {
            multiTargetConstraint = original.multiTargetConstraint;
        }
        syncSpellTargets();
    }

    // ── Effect management ───────────────────────────────────────────

    /**
     * The card's spell, triggered and static abilities, in the order they were added. Activated
     * abilities are in their own list ({@link #getActivatedAbilities()}).
     *
     * <p>{@link #addSpellEffect} and {@link #addSimultaneousSpellEffects} build the one
     * {@link SpellAbility}, and {@link #addStaticEffect} adds a {@link StaticAbility} for each effect.
     * {@link #addTrigger} and {@link #addTriggeredAbility} add the {@link TriggeredAbility}s.
     */
    public List<Ability> getAbilities() {
        return Collections.unmodifiableList(abilities);
    }

    /** The card's spell ability, if it has one (CR 113.3a). */
    public Optional<SpellAbility> getSpellAbility() {
        return Optional.ofNullable(spellAbilityOrNull());
    }

    /** The effects of the card's spell ability in the order they resolve; empty when it has none. */
    public List<CardEffect> getSpellEffects() {
        SpellAbility spell = spellAbilityOrNull();
        return spell == null ? List.of() : AbilityEffects.effectsOf(spell);
    }

    /** The registrations of the card's spell ability in the order they resolve; empty when it has none. */
    public List<EffectRegistration> getSpellEffectRegistrations() {
        SpellAbility spell = spellAbilityOrNull();
        return spell == null ? List.of() : spell.effects();
    }

    /**
     * The additional costs to cast this card (CR 601.2b, 601.2f), such as "as an additional cost to
     * cast this spell, sacrifice a creature", multikicker or delve. They are paid as the card is cast,
     * whatever its type, and are not part of its spell ability.
     */
    public List<CostEffect> getCastingCosts() {
        return Collections.unmodifiableList(castingCosts);
    }

    /**
     * The casting costs followed by the spell ability's effects, for the cast paths that take the
     * costs out of one list as the spell is cast ({@code AdditionalSpellCostService.extractAndRemove})
     * and put the rest on the stack.
     */
    public List<CardEffect> getCastingCostsAndSpellEffects() {
        List<CardEffect> spellEffects = getSpellEffects();
        if (castingCosts.isEmpty()) {
            return spellEffects;
        }
        List<CardEffect> all = new ArrayList<>(castingCosts.size() + spellEffects.size());
        all.addAll(castingCosts);
        all.addAll(spellEffects);
        return Collections.unmodifiableList(all);
    }

    /** Adds an additional cost to cast this card; see {@link #getCastingCosts()}. */
    public void addCastingCost(CostEffect cost) {
        assertMutable();
        castingCosts.add(java.util.Objects.requireNonNull(cost, "cost"));
    }

    /**
     * Adds the casting costs and spell effects of {@code source} that {@code keep} accepts, each spell
     * effect on its own, as the engine's copy paths copy every other ability's effects.
     */
    public void addCastingCostsAndSpellEffectsFrom(Card source, Predicate<CardEffect> keep) {
        assertMutable();
        for (CostEffect cost : source.castingCosts) {
            if (keep.test(cost)) {
                addCastingCost(cost);
            }
        }
        for (EffectRegistration registration : source.getSpellEffectRegistrations()) {
            if (keep.test(registration.effect())) {
                addSpellEffect(registration.effect());
            }
        }
    }

    /** Adds an effect to the end of the card's spell ability, creating it if it has none. */
    public void addSpellEffect(CardEffect effect) {
        assertMutable();
        addSpellRegistrations(List.of(new EffectRegistration(effect)));
    }

    /**
     * Adds spell effects that happen at the same time ("deals 4 damage to any target and 2 damage to
     * you"); see {@link #addSimultaneousEffects}.
     */
    public void addSimultaneousSpellEffects(CardEffect... effects) {
        assertMutable();
        addSpellRegistrations(simultaneousGroup(effects));
    }

    /**
     * Adds a static ability made of {@code effect} (CR 113.3d). It functions from the zones the effect
     * names ({@link CardEffect#staticAbilityZones()}): the battlefield (CR 113.6), unless its rule says
     * otherwise, as for kicker.
     */
    public void addStaticEffect(CardEffect effect) {
        addStaticEffect(effect.staticAbilityZones(), effect);
    }

    /**
     * Adds a static ability made of {@code effect} that functions from {@code zones}, such as an
     * Eminence ability that functions in the command zone and on the battlefield (CR 113.6b).
     */
    public void addStaticEffect(AbilityZones zones, CardEffect effect) {
        assertMutable();
        abilities.add(new StaticAbility(List.of(effect), zones));
        abilityIndex = null;
    }

    /** The card's static abilities, in the order they were added; each holds one effect. */
    public List<StaticAbility> getStaticAbilities() {
        return abilityIndex().staticAbilities();
    }

    /**
     * The effects of every static ability of the card, in the order they were added, whatever zones
     * they function from. The engine knows where it looks at a card and which effects it looks for,
     * so most readers use this; {@link #getStaticEffects(Zone)} filters by zone.
     */
    public List<CardEffect> getStaticEffects() {
        return abilityIndex().staticEffects();
    }

    /** The effects of the static abilities that function while the card is in {@code zone}, in order. */
    public List<CardEffect> getStaticEffects(Zone zone) {
        List<StaticAbility> statics = getStaticAbilities();
        if (statics.isEmpty()) {
            return List.of();
        }
        List<CardEffect> effects = new ArrayList<>();
        for (StaticAbility ability : statics) {
            if (ability.zones().functionsIn(zone)) {
                effects.addAll(ability.effects());
            }
        }
        return effects.isEmpty() ? List.of() : Collections.unmodifiableList(effects);
    }

    /**
     * Adds the static abilities of {@code source} whose effect {@code keep} accepts, with their zones,
     * as the engine's copy paths copy every ability's effects.
     */
    public void addStaticAbilitiesFrom(Card source, Predicate<CardEffect> keep) {
        assertMutable();
        for (StaticAbility ability : source.getStaticAbilities()) {
            for (CardEffect effect : ability.effects()) {
                if (keep.test(effect)) {
                    addStaticEffect(ability.zones(), effect);
                }
            }
        }
    }

    /**
     * Declares that the card prints {@code keyword} {@code 1 + extra} times ("Prowess, prowess"), so each instance
     * triggers separately (CR 702.108b).
     */
    public void addExtraPrintedKeywordInstances(Keyword keyword, int extra) {
        assertMutable();
        var mutable = new EnumMap<Keyword, Integer>(Keyword.class);
        mutable.putAll(extraPrintedKeywordInstances);
        mutable.merge(keyword, extra, Integer::sum);
        this.extraPrintedKeywordInstances = Map.copyOf(mutable);
    }

    public void removeKeyword(Keyword keyword) {
        assertMutable();
        if (keywords.contains(keyword)) {
            var mutable = EnumSet.copyOf(keywords);
            mutable.remove(keyword);
            this.keywords = mutable;
        }
    }

    /** Removes every registered effect matching {@code filter} from every ability, such as a copy exception's omissions. */
    public void removeEffectsIf(Predicate<CardEffect> filter) {
        removeAbilityEffectsIf((ability, effect) -> filter.test(effect));
    }

    /**
     * Removes every registered effect for which {@code filter} holds, given the ability that holds the
     * effect, which is {@code null} for a casting cost. An ability left without effects is removed; an effect that
     * was simultaneous with a removed one becomes the first of its ability, so it is no longer marked simultaneous.
     */
    public void removeAbilityEffectsIf(BiPredicate<Ability, CardEffect> filter) {
        assertMutable();
        List<Ability> kept = new ArrayList<>(abilities.size());
        for (Ability ability : abilities) {
            Ability rest = withoutEffects(ability, filter);
            if (rest != null) {
                kept.add(rest);
            }
        }
        abilities = kept;
        abilityIndex = null;
        castingCosts.removeIf(cost -> filter.test(null, cost));
        syncSpellTargets();
    }

    private List<EffectRegistration> simultaneousGroup(CardEffect[] effects) {
        if (effects.length < 2) {
            throw new IllegalArgumentException("Simultaneous effects need at least two effects, got " + effects.length);
        }
        List<EffectRegistration> group = new ArrayList<>(effects.length);
        for (int i = 0; i < effects.length; i++) {
            group.add(new EffectRegistration(effects[i], i > 0));
        }
        return group;
    }

    /**
     * Adds {@code ability}: a static ability as one static ability per effect, a triggered ability as
     * {@link #addTriggeredAbility} adds it, and a spell ability's effects to this card's spell ability.
     */
    public void addAbility(Ability ability) {
        assertMutable();
        if (ability instanceof StaticAbility statik) {
            // Each effect is a static ability of its own, as addStaticEffect adds it.
            statik.effects().forEach(effect -> addStaticEffect(statik.zones(), effect));
            return;
        }
        switch (ability) {
            case TriggeredAbility triggered -> addTriggeredAbility(triggered);
            // Its target groups are this card's first groups, so they follow from this card's own.
            case SpellAbility spell -> addSpellRegistrations(spell.effects());
            case StaticAbility statik -> throw new IllegalStateException("Added above");
            case ActivatedAbility activated -> throw new IllegalArgumentException(
                    "Activated abilities are added with addActivatedAbility");
        }
    }

    /**
     * Adds a triggered ability with one trigger condition, which functions from {@code trigger}'s default zones,
     * and no options. The effects are one ability (CR 603.3), in the order they resolve.
     */
    public void addTrigger(Trigger trigger, CardEffect... effects) {
        addTrigger(new TriggerCondition(trigger), TriggerOptions.DEFAULT, effects);
    }

    /**
     * Adds a triggered ability with one trigger condition and {@code options}: its intervening "if", limit and
     * multiplicity.
     */
    public void addTrigger(TriggerCondition condition, TriggerOptions options, CardEffect... effects) {
        addTriggeredAbility(new TriggeredAbility(List.of(condition), options,
                Arrays.stream(effects).map(EffectRegistration::new).toList()));
    }

    /**
     * Adds a triggered ability with one trigger condition, which functions from {@code trigger}'s default zones, and
     * {@code options}: "when this creature dies, if you have no cards in hand, …" is
     * {@code TriggerOptions.DEFAULT.withInterveningIf(…)} (CR 603.4).
     */
    public void addTrigger(Trigger trigger, TriggerOptions options, CardEffect... effects) {
        addTrigger(new TriggerCondition(trigger), options, effects);
    }

    /**
     * Adds one triggered ability with several trigger conditions, each functioning from its trigger's default zones,
     * and {@code options}: "whenever this creature attacks or blocks" is
     * {@code addTrigger(List.of(Triggers.attacks(), Triggers.blocks()), TriggerOptions.DEFAULT, effect)}. It triggers
     * when any of them is met, and each time it is one object on the stack (CR 603.3).
     */
    public void addTrigger(List<? extends Trigger> triggers, TriggerOptions options, CardEffect... effects) {
        addTriggeredAbility(new TriggeredAbility(triggers.stream().map(TriggerCondition::new).toList(), options,
                Arrays.stream(effects).map(EffectRegistration::new).toList()));
    }

    /** Adds one triggered ability with several trigger conditions and no options, as the method above says. */
    public void addTrigger(List<? extends Trigger> triggers, CardEffect... effects) {
        addTrigger(triggers, TriggerOptions.DEFAULT, effects);
    }

    /**
     * Adds a triggered ability with {@code trigger} whose effects happen at the same time, as
     * {@link #addSimultaneousEffects} adds them: "it deals 1 damage to any target and 1 damage to you".
     */
    public void addSimultaneousTrigger(Trigger trigger, CardEffect... effects) {
        addTriggeredAbility(new TriggeredAbility(trigger, TriggerOptions.DEFAULT,
                simultaneousGroup(effects)));
    }

    /**
     * Adds a triggered ability like {@link #addSimultaneousTrigger(Trigger, CardEffect...)} with {@code options}:
     * "whenever this becomes blocked by a creature, it deals 3 damage to that creature's controller and 3 damage to
     * that creature" is {@link TriggerOptions#EACH_BLOCKER} (CR 509.3d).
     */
    public void addSimultaneousTrigger(Trigger trigger, TriggerOptions options, CardEffect... effects) {
        addTriggeredAbility(new TriggeredAbility(trigger, options, simultaneousGroup(effects)));
    }

    /**
     * Adds {@code ability} as it is, for an ability with several trigger conditions or simultaneous effects.
     * A Saga's
     * chapter ability ({@link ChapterTrigger}) joins the card's ability of the same chapter when it has one, since a
     * Saga has one chapter ability per chapter number (CR 715.2b): its effects follow that ability's.
     */
    public void addTriggeredAbility(TriggeredAbility ability) {
        assertMutable();
        validateStateTriggerEffects(ability);
        int chapterIndex = ability.conditions().size() == 1
                && ability.conditions().getFirst().trigger() instanceof ChapterTrigger chapter
                ? indexOfChapterAbility(chapter) : -1;
        if (chapterIndex >= 0) {
            // A Saga has one chapter ability per chapter number (CR 715.2b), so a chapter's effects join it.
            TriggeredAbility chapterAbility = (TriggeredAbility) abilities.get(chapterIndex);
            abilities.set(chapterIndex,
                    chapterAbility.withEffects(concat(chapterAbility.effects(), ability.effects())));
        } else {
            abilities.add(asItsOwnInstance(ability));
        }
        abilityIndex = null;
    }

    /**
     * {@code ability} as an instance of its own among this card's abilities: a card that has the same ability more
     * than once has that many instances, each functioning independently (CR 113.2c), so each keeps its own limit and
     * "one or more" mark ({@link TriggeredAbility#limitKey()}).
     */
    private TriggeredAbility asItsOwnInstance(TriggeredAbility ability) {
        TriggeredAbility instance = ability;
        for (int copy = 2; abilities.contains(instance); copy++) {
            instance = ability.withInstance((ability.instance() == null ? "" : ability.instance() + ":")
                    + "instance:" + copy);
        }
        return instance;
    }

    /** The card's triggered abilities in the order they were added. */
    public List<TriggeredAbility> getTriggeredAbilities() {
        List<TriggeredAbility> triggered = new ArrayList<>();
        for (Ability ability : abilities) {
            if (ability instanceof TriggeredAbility triggeredAbility) {
                triggered.add(triggeredAbility);
            }
        }
        return triggered;
    }

    /**
     * The card's triggered abilities that have {@code trigger} as a trigger condition functioning in {@code zone}, in
     * the order they were added: {@code getTriggeredAbilities(Triggers.upkeep(ActivePlayer.YOU), Zone.GRAVEYARD)} for
     * the "at the beginning of your upkeep" abilities that trigger from the graveyard. For a reader that reads abilities
     * themselves and judges their options.
     */
    public List<TriggeredAbility> getTriggeredAbilities(Trigger trigger, Zone zone) {
        if (!abilityIndex().byTrigger().containsKey(trigger)) {
            return List.of();
        }
        List<TriggeredAbility> triggered = new ArrayList<>();
        for (TriggeredAbility ability : getTriggeredAbilities()) {
            if (ability.hasTrigger(trigger, zone)) {
                triggered.add(ability);
            }
        }
        return triggered;
    }

    /**
     * The card's triggered abilities that have {@code trigger} as a trigger condition, in whatever zone it functions,
     * in the order they were added: the abilities of a face-up plane, which are read wherever the plane is.
     */
    public List<TriggeredAbility> getTriggeredAbilities(Trigger trigger) {
        if (!abilityIndex().byTrigger().containsKey(trigger)) {
            return List.of();
        }
        List<TriggeredAbility> triggered = new ArrayList<>();
        for (TriggeredAbility ability : getTriggeredAbilities()) {
            if (ability.hasTrigger(trigger)) {
                triggered.add(ability);
            }
        }
        return triggered;
    }

    /** The effects of all the card's triggered abilities, in order. */
    public List<CardEffect> getTriggeredEffects() {
        List<CardEffect> effects = new ArrayList<>();
        for (TriggeredAbility ability : getTriggeredAbilities()) {
            ability.effects().forEach(registration -> effects.add(registration.effect()));
        }
        return effects;
    }

    /**
     * The effects of this card's triggered abilities that have {@code trigger} as one of their trigger conditions,
     * in the order the abilities were added: {@code getTriggerEffects(Triggers.dies(ObjectRelation.THIS))} for
     * its "when this dies" effects.
     */
    public List<CardEffect> getTriggerEffects(Trigger trigger) {
        TriggerView view = abilityIndex().byTrigger().get(trigger);
        return view == null ? List.of() : view.effects();
    }

    /**
     * The registrations of this card's triggered abilities that have {@code trigger} as one of their trigger
     * conditions, in the order the abilities were added, with their trigger modes.
     */
    public List<EffectRegistration> getTriggerEffectRegistrations(Trigger trigger) {
        TriggerView view = abilityIndex().byTrigger().get(trigger);
        return view == null ? List.of() : view.registrations();
    }

    /**
     * The effects of this card's "when this enters" abilities ({@link TriggeredAbility#hasOwnEntry()}, CR 603.6a), in
     * the order the abilities were added, each in the form {@link TriggeredAbility#ownEntryEffects()} gives: the
     * intervening "if" a {@code ConditionalEffect} around it. The "when this enters" collector and the code that
     * inspects a card's enters abilities (targeting, kicker and modal checks, the AI, the card view) read these. The
     * wrapped effects are built once, with the index, so they keep their
     * identity across calls.
     */
    public List<CardEffect> getOwnEntryEffects() {
        return abilityIndex().ownEntry().effects();
    }

    /**
     * The {@link #getOwnEntryEffects()} of the abilities that will trigger once this enters: those without an
     * intervening "if", or with one about a fact fixed by then ({@link EntryFactCondition}, "if it was kicked"). An
     * ability with another one ("if you control an artifact") chooses its targets only if it triggers (CR 603.4), so
     * what targets this card's enters abilities will want is read from these.
     */
    public List<CardEffect> getOwnEntryEffectsSureToTrigger() {
        return abilityIndex().ownEntrySureToTrigger();
    }

    /**
     * The registrations of this card's "when this enters" abilities, with their trigger modes, each effect in the form
     * {@link #getOwnEntryEffects()} says.
     */
    public List<EffectRegistration> getOwnEntryEffectRegistrations() {
        return abilityIndex().ownEntry().registrations();
    }

    /** This card's "when this enters" abilities ({@link TriggeredAbility#hasOwnEntry()}), in the order they were added. */
    public List<TriggeredAbility> getOwnEntryAbilities() {
        return getTriggeredAbilities().stream().filter(TriggeredAbility::hasOwnEntry).toList();
    }

    /**
     * Whether this card has more than one "when this enters" ability besides its evoke sacrifice: an evoked
     * permanent's abilities then trigger with that sacrifice as separate objects, which its controller orders
     * (CR 603.3b).
     */
    public boolean hasSeveralOwnEntryAbilities() {
        return getOwnEntryAbilities().stream()
                .filter(ability -> !ability.effects().stream().allMatch(
                        com.github.laxika.magicalvibes.model.effect.SacrificeSelfIfEvokedEffect.class::isInstance))
                .count() > 1;
    }

    /**
     * The registrations of {@code ability}, one of this card's "when this enters" abilities, in the form
     * {@link #getOwnEntryEffects()} says, with the identity those keep across calls: for the collector, which judges
     * each ability's limit before it reads its effects.
     */
    public List<EffectRegistration> getOwnEntryEffectRegistrations(TriggeredAbility ability) {
        List<EffectRegistration> ownEntry = abilityIndex().ownEntryByAbility().get(ability);
        return ownEntry != null ? ownEntry : ability.ownEntryEffects();
    }

    /**
     * The effects of this card's triggered abilities that have {@code trigger} as a trigger condition functioning in
     * {@code zone}, in the order the abilities were added: {@code getTriggerEffects(Triggers.upkeep(ActivePlayer.YOU),
     * Zone.GRAVEYARD)} for "at the beginning of your upkeep" abilities that trigger from the graveyard.
     */
    public List<CardEffect> getTriggerEffects(Trigger trigger, Zone zone) {
        return getTriggerEffectRegistrations(trigger, zone).stream().map(EffectRegistration::effect).toList();
    }

    /**
     * The registrations of this card's triggered abilities that have {@code trigger} as a trigger condition
     * functioning in {@code zone}, in the order the abilities were added, with their trigger modes.
     */
    public List<EffectRegistration> getTriggerEffectRegistrations(Trigger trigger, Zone zone) {
        if (!abilityIndex().byTrigger().containsKey(trigger)) {
            return List.of();
        }
        List<EffectRegistration> registrations = new ArrayList<>();
        for (TriggeredAbility ability : getTriggeredAbilities()) {
            if (ability.hasTrigger(trigger, zone)) {
                registrations.addAll(ability.effects());
            }
        }
        return registrations;
    }

    /** Whether {@code effect} is registered as happening at the same time as the effect before it. */
    public boolean isSimultaneousWithPrevious(CardEffect resolvingEffect) {
        CardEffect effect = TextChangedEffects.printed(resolvingEffect);
        for (EffectRegistration reg : getSpellEffectRegistrations()) {
            if (reg.effect() == effect) {
                return reg.simultaneousWithPrevious();
            }
        }
        for (TriggeredAbility ability : getTriggeredAbilities()) {
            for (EffectRegistration reg : ability.effects()) {
                if (reg.effect() == effect) {
                    return reg.simultaneousWithPrevious();
                }
            }
        }
        for (EffectRegistration reg : abilityIndex().ownEntry().registrations()) {
            if (reg.effect() == effect) {
                return reg.simultaneousWithPrevious();
            }
        }
        return false;
    }

    /**
     * A state trigger's game state is its {@link StateTrigger}'s components (CR 603.8), so it names one, is the only
     * condition of its ability, and has no {@link StateTriggerEffect} among the ability's effects: the state-trigger reader
     * builds that record from the ability.
     */
    private static void validateStateTriggerEffects(TriggeredAbility ability) {
        if (ability.conditions().stream().noneMatch(condition -> condition.trigger() instanceof StateTrigger)) {
            return;
        }
        if (ability.conditions().size() > 1) {
            throw new IllegalArgumentException("A state trigger is the only condition of its ability: "
                    + ability.conditions());
        }
        if (!(ability.conditions().getFirst().trigger() instanceof StateTrigger state) || !state.hasState()) {
            throw new IllegalArgumentException("A state trigger needs its game state, as Triggers.state(predicate), "
                    + "sourceState, battlefieldHasAtMost or battlefieldHasAtLeast build it");
        }
        for (EffectRegistration registration : ability.effects()) {
            if (registration.effect() instanceof StateTriggerEffect) {
                throw new IllegalArgumentException("A state trigger's game state is its StateTrigger's, not a "
                        + "StateTriggerEffect's");
            }
        }
    }

    /**
     * Adds {@code group}, one registration or a group of simultaneous ones, to the end of the spell
     * ability, which is created where the first one is added.
     */
    private void addSpellRegistrations(List<EffectRegistration> spellGroup) {
        int index = indexOfSpellAbility();
        if (index < 0) {
            abilities.add(new SpellAbility(spellGroup));
        } else {
            SpellAbility spell = (SpellAbility) abilities.get(index);
            abilities.set(index, spell.withEffects(concat(spell.effects(), spellGroup)));
        }
        syncSpellTargets();
    }

    private int indexOfSpellAbility() {
        for (int i = 0; i < abilities.size(); i++) {
            if (abilities.get(i) instanceof SpellAbility) {
                return i;
            }
        }
        return -1;
    }

    private SpellAbility spellAbilityOrNull() {
        for (Ability ability : abilities) {
            if (ability instanceof SpellAbility spell) {
                return spell;
            }
        }
        return null;
    }

    /**
     * Keeps the spell ability's target groups in step with the card's: they are the card's leading
     * groups that are bound to a spell effect or to no effect at all (a positional group another
     * effect reads), up to the first group bound only to other abilities' effects.
     */
    private void syncSpellTargets() {
        int index = indexOfSpellAbility();
        if (index < 0) {
            return;
        }
        SpellAbility spell = (SpellAbility) abilities.get(index);
        Set<Integer> spellBound = new java.util.HashSet<>();
        for (EffectRegistration registration : spell.effects()) {
            List<Integer> indices = effectTargetIndexMap.get(registration.effect());
            if (indices != null) {
                spellBound.addAll(indices);
            }
        }
        Set<Integer> bound = new java.util.HashSet<>();
        effectTargetIndexMap.values().forEach(bound::addAll);
        int count = 0;
        while (count < targetGroups.size() && (spellBound.contains(count) || !bound.contains(count))) {
            count++;
        }
        List<TargetGroup> targets = List.copyOf(targetGroups.subList(0, count));
        if (!targets.equals(spell.targets())) {
            abilities.set(index, spell.withTargets(targets));
        }
    }


    private static List<EffectRegistration> concat(List<EffectRegistration> head, List<EffectRegistration> tail) {
        List<EffectRegistration> all = new ArrayList<>(head.size() + tail.size());
        all.addAll(head);
        all.addAll(tail);
        return all;
    }

    /** {@code ability} without the effects {@code filter} removes, itself if none, or null if it has none left. */
    private static Ability withoutEffects(Ability ability, BiPredicate<Ability, CardEffect> filter) {
        return switch (ability) {
            case SpellAbility spell -> {
                List<EffectRegistration> kept = keptRegistrations(spell, spell.effects(), filter);
                yield kept == spell.effects() ? spell : kept.isEmpty() ? null : spell.withEffects(kept);
            }
            case TriggeredAbility triggered -> {
                List<EffectRegistration> kept = keptRegistrations(triggered, triggered.effects(), filter);
                yield kept == triggered.effects() ? triggered : kept.isEmpty() ? null : triggered.withEffects(kept);
            }
            case StaticAbility statik -> {
                List<CardEffect> kept = statik.effects().stream()
                        .filter(effect -> !filter.test(statik, effect))
                        .toList();
                yield kept.size() == statik.effects().size() ? statik
                        : kept.isEmpty() ? null : new StaticAbility(kept, statik.zones());
            }
            case ActivatedAbility activated -> activated;
        };
    }

    /**
     * The registrations of {@code ability} without those {@code filter} removes, the same list if it
     * removes none. The first one left is no longer marked simultaneous, since the effect before it is gone.
     */
    private static List<EffectRegistration> keptRegistrations(Ability ability,
                                                              List<EffectRegistration> registrations,
                                                              BiPredicate<Ability, CardEffect> filter) {
        List<EffectRegistration> kept = new ArrayList<>(registrations.size());
        for (EffectRegistration reg : registrations) {
            if (!filter.test(ability, reg.effect())) {
                kept.add(reg);
            }
        }
        if (kept.size() == registrations.size()) {
            return registrations;
        }
        if (!kept.isEmpty() && kept.getFirst().simultaneousWithPrevious()) {
            EffectRegistration first = kept.getFirst();
            kept.set(0, new EffectRegistration(first.effect(), false));
        }
        return kept;
    }

    private AbilityIndex abilityIndex() {
        AbilityIndex index = abilityIndex;
        if (index == null) {
            index = AbilityIndex.of(abilities);
            abilityIndex = index;
        }
        return index;
    }

    /** The registrations and effects of the abilities with one real trigger, in the order they were added. */
    private record TriggerView(List<EffectRegistration> registrations, List<CardEffect> effects) {
    }

    /**
     * The static abilities and their effects in the order they were added, and the registrations and effects of the
     * triggered abilities by trigger and of those that are their own stack entries. It is immutable and refers to no card, so frozen cards and
     * their copies can share it across threads; two threads that both build it build the same index.
     */
    private record AbilityIndex(List<StaticAbility> staticAbilities,
                             List<CardEffect> staticEffects, Map<Trigger, TriggerView> byTrigger,
                             TriggerView ownEntry, List<CardEffect> ownEntrySureToTrigger,
                             Map<TriggeredAbility, List<EffectRegistration>> ownEntryByAbility) {

        static AbilityIndex of(List<Ability> abilities) {
            List<StaticAbility> statics = new ArrayList<>();
            List<CardEffect> staticEffects = new ArrayList<>();
            Map<Trigger, List<EffectRegistration>> registrationsByTrigger = new LinkedHashMap<>();
            List<EffectRegistration> ownEntryRegistrations = new ArrayList<>();
            List<CardEffect> ownEntrySureToTrigger = new ArrayList<>();
            Map<TriggeredAbility, List<EffectRegistration>> ownEntryByAbility = new IdentityHashMap<>();
            for (Ability ability : abilities) {
                if (ability instanceof StaticAbility statik) {
                    statics.add(statik);
                    staticEffects.addAll(statik.effects());
                } else if (ability instanceof TriggeredAbility triggered) {
                    triggered.conditions().stream().map(TriggerCondition::trigger).distinct().forEach(trigger ->
                            registrationsByTrigger.computeIfAbsent(trigger, ignored -> new ArrayList<>())
                                    .addAll(triggered.effects()));
                    if (triggered.hasOwnEntry()) {
                        List<EffectRegistration> ownEntry = triggered.ownEntryEffects();
                        ownEntryByAbility.put(triggered, ownEntry);
                        ownEntryRegistrations.addAll(ownEntry);
                        Condition interveningIf = triggered.options().interveningIf();
                        if (interveningIf == null || EntryFactCondition.isEntryFact(interveningIf)) {
                            ownEntry.forEach(registration -> ownEntrySureToTrigger.add(registration.effect()));
                        }
                    }
                }
            }
            Map<Trigger, TriggerView> byTrigger = viewsByTrigger(registrationsByTrigger);
            TriggerView ownEntry = new TriggerView(List.copyOf(ownEntryRegistrations),
                    ownEntryRegistrations.stream().map(EffectRegistration::effect).toList());
            return new AbilityIndex(List.copyOf(statics), List.copyOf(staticEffects),
                    byTrigger, ownEntry, List.copyOf(ownEntrySureToTrigger), Collections.unmodifiableMap(ownEntryByAbility));
        }

        private static Map<Trigger, TriggerView> viewsByTrigger(
                Map<Trigger, List<EffectRegistration>> registrationsByTrigger) {
            Map<Trigger, TriggerView> views = new LinkedHashMap<>();
            registrationsByTrigger.forEach((trigger, registrations) -> views.put(trigger,
                    new TriggerView(List.copyOf(registrations),
                            registrations.stream().map(EffectRegistration::effect).toList())));
            return Collections.unmodifiableMap(views);
        }
    }

    public void addCastingOption(CastingOption option) {
        assertMutable();
        castingOptions.add(option);
    }

    public void setRoomDoorManaCosts(List<String> roomDoorManaCosts) {
        assertMutable();
        if (roomDoorManaCosts == null || roomDoorManaCosts.size() != 2
                || roomDoorManaCosts.stream().anyMatch(java.util.Objects::isNull)) {
            throw new IllegalArgumentException("A Room must have exactly two door mana costs");
        }
        this.roomDoorManaCosts = List.copyOf(roomDoorManaCosts);
    }

    /** Copies the door costs of the Room {@code source}: its halves are copiable values, unlocked doors aren't (CR 709.5b). */
    public void copyRoomDoorsFrom(Card source) {
        assertMutable();
        this.roomDoorManaCosts = source.roomDoorManaCosts;
    }

    public void setSelectedRoomDoor(int selectedRoomDoor) {
        assertMutable();
        if (selectedRoomDoor < 0 || selectedRoomDoor >= roomDoorManaCosts.size()) {
            throw new IllegalArgumentException("Invalid Room door index: " + selectedRoomDoor);
        }
        this.selectedRoomDoor = selectedRoomDoor;
    }

    /** Adds prototype with the mana cost, color, power and toughness the card may be cast with (CR 702.160a). */
    public void addPrototype(String manaCost, CardColor color, int power, int toughness) {
        assertMutable();
        addCastingOption(new PrototypeCast(manaCost, color, power, toughness));
    }

    /** Adds morph and its standard face-down alternate casting cost. */
    public void addMorph(String morphCost) {
        assertMutable();
        this.morphCost = morphCost;
        this.spellmorph = false;
        this.morphCostReduction = null;
        this.morphRevealCost = null;
        this.morphAdditionalCost = null;
        this.morphSacrificeCost = null;
        this.morphDiscardCost = null;
        this.morphLifeCost = null;
        addCastingOption(new AlternateHandCast(List.of(new ManaCastingCost("{3}"))));
    }

    /** Adds morph/disguise with a dynamic generic reduction to its face-up cost. */
    public void addMorph(String morphCost, DynamicAmount morphCostReduction) {
        assertMutable();
        this.morphCost = morphCost;
        this.spellmorph = false;
        this.morphCostReduction = morphCostReduction;
        this.morphRevealCost = null;
        this.morphAdditionalCost = null;
        this.morphSacrificeCost = null;
        this.morphDiscardCost = null;
        this.morphLifeCost = null;
        addCastingOption(new AlternateHandCast(List.of(new ManaCastingCost("{3}"))));
    }

    /** Adds morph with a permanent-return component to its face-up cost. */
    public void addMorph(String morphCost, ReturnPermanentsCost additionalCost) {
        assertMutable();
        this.morphCost = morphCost;
        this.spellmorph = false;
        this.morphCostReduction = null;
        this.morphRevealCost = null;
        this.morphAdditionalCost = additionalCost;
        this.morphSacrificeCost = null;
        this.morphDiscardCost = null;
        this.morphLifeCost = null;
        addCastingOption(new AlternateHandCast(List.of(new ManaCastingCost("{3}"))));
    }

    /** Adds morph whose face-up cost includes sacrificing matching permanents. */
    public void addMorph(String morphCost, SacrificePermanentsCost additionalCost) {
        assertMutable();
        this.morphCost = morphCost;
        this.spellmorph = false;
        this.morphCostReduction = null;
        this.morphRevealCost = null;
        this.morphAdditionalCost = null;
        this.morphSacrificeCost = additionalCost;
        this.morphDiscardCost = null;
        this.morphLifeCost = null;
        addCastingOption(new AlternateHandCast(List.of(new ManaCastingCost("{3}"))));
    }

    /** Adds morph whose face-up cost is discarding a card matching the supplied cost. */
    public void addMorph(String morphCost, DiscardCardTypeCost additionalCost) {
        assertMutable();
        this.morphCost = morphCost;
        this.spellmorph = false;
        this.morphCostReduction = null;
        this.morphRevealCost = null;
        this.morphAdditionalCost = null;
        this.morphSacrificeCost = null;
        this.morphDiscardCost = additionalCost;
        this.morphLifeCost = null;
        addCastingOption(new AlternateHandCast(List.of(new ManaCastingCost("{3}"))));
    }

    /** Adds morph whose face-up cost includes a life payment. */
    public void addMorph(String morphCost, LifeCastingCost additionalCost) {
        assertMutable();
        this.morphCost = morphCost;
        this.spellmorph = false;
        this.morphCostReduction = null;
        this.morphRevealCost = null;
        this.morphAdditionalCost = null;
        this.morphSacrificeCost = null;
        this.morphDiscardCost = null;
        this.morphLifeCost = additionalCost;
        addCastingOption(new AlternateHandCast(List.of(new ManaCastingCost("{3}"))));
    }

    /** Adds morph whose face-up cost is revealing a matching card from hand. */
    public void addMorphWithRevealCost(CardPredicate revealPredicate, String revealLabel) {
        assertMutable();
        this.morphCost = "{0}";
        this.spellmorph = false;
        this.morphCostReduction = null;
        this.morphRevealCost = new RevealCardsFromHandCastingCost(revealPredicate, revealLabel);
        this.morphAdditionalCost = null;
        this.morphSacrificeCost = null;
        this.morphDiscardCost = null;
        this.morphLifeCost = null;
        addCastingOption(new AlternateHandCast(List.of(new ManaCastingCost("{3}"))));
    }

    /** Adds spellmorph and its standard face-down alternate casting cost. */
    public void addSpellmorph(String spellmorphCost) {
        assertMutable();
        this.morphCost = spellmorphCost;
        this.spellmorph = true;
        this.morphCostReduction = null;
        this.morphRevealCost = null;
        this.morphAdditionalCost = null;
        this.morphSacrificeCost = null;
        this.morphDiscardCost = null;
        this.morphLifeCost = null;
        addCastingOption(new AlternateHandCast(List.of(new ManaCastingCost("{3}"))));
    }

    /**
     * Gives this copy {@code source}'s morph, spellmorph or disguise ability: its face-up cost and every component of
     * it. The ability is rules text, so it is one of the copiable values (CR 707.2), and a face-down copy can be turned
     * face up for it (CR 702.37e). The face-down casting option is not copied: a copy is never cast from a hand.
     */
    public void copyMorphFrom(Card source) {
        assertMutable();
        this.morphCost = source.morphCost;
        this.spellmorph = source.spellmorph;
        this.morphCostReduction = source.morphCostReduction;
        this.morphRevealCost = source.morphRevealCost;
        this.morphAdditionalCost = source.morphAdditionalCost;
        this.morphSacrificeCost = source.morphSacrificeCost;
        this.morphDiscardCost = source.morphDiscardCost;
        this.morphLifeCost = source.morphLifeCost;
    }

    public <T extends CastingOption> Optional<T> getCastingOption(Class<T> type) {
        return castingOptions.stream()
                .filter(type::isInstance)
                .map(type::cast)
                .findFirst();
    }

    /**
     * Whether this card may be cast as the spell in its inset frame, its other face: an Adventure (CR 716.3) or an Omen
     * (CR 721.3). A prepare spell isn't one: only a copy of it is cast ({@link #hasPrepareSpell}).
     */
    public boolean hasInsetSpell() {
        return backFaceCard != null
                && (getCastingOption(AdventureCast.class).isPresent() || getCastingOption(OmenCast.class).isPresent());
    }

    /**
     * Whether this card's other face is a prepare spell, the inset frame of a preparation card (CR 723.2a): an instant
     * or sorcery that is no Adventure, no Omen, no face of a modal double-faced card and not what a Siege transforms
     * into.
     */
    public boolean hasPrepareSpell() {
        return backFaceCard != null && !modalDoubleFaced && !hasInsetSpell()
                && !hasType(CardType.BATTLE) && !hasType(CardType.INSTANT) && !hasType(CardType.SORCERY)
                && (backFaceCard.hasType(CardType.INSTANT) || backFaceCard.hasType(CardType.SORCERY));
    }

    /** The characteristics this card has on a flipped permanent: a flip card's flipped half (CR 710.1b), else its own. */
    public Card flipped() {
        return flipCard ? backFaceCard : this;
    }

    /** The card a permanent this card represents transforms into, or {@code null}: a flip card has no back face (CR 710.1). */
    public Card getTransformedFace() {
        return flipCard ? null : backFaceCard;
    }

    /**
     * Whether this card has a back face that is a face of its own, as a double-faced card has, or the flipped half of a
     * flip card, not an inset frame, an aftermath half or the permanent it melds into.
     */
    public boolean hasOtherCardFace() {
        return backFaceCard != null && !meldCard && !hasInsetSpell() && !hasPrepareSpell() && !isAftermathSplitCard();
    }

    /**
     * Gives this copy the inset frame of {@code source}, unchanged by the copy's exceptions: the existence and values of
     * an Adventure, an Omen or a prepare spell are copiable values (CR 716.2b, 721.2b, 723.2b, 723.3c). The back face of
     * a double-faced card is no such frame, so it isn't given.
     */
    public void copyInsetFrameFrom(Card source) {
        if (!source.hasInsetSpell() && !source.hasPrepareSpell()) {
            return;
        }
        setBackFaceCard(source.backFaceCard);
        source.getCastingOption(AdventureCast.class).ifPresent(this::addCastingOption);
        source.getCastingOption(OmenCast.class).ifPresent(this::addCastingOption);
    }

    /** Whether this card's casting permissions prohibit casting it from every zone except graveyard. */
    public boolean isCastOnlyFromGraveyard() {
        return getCastingOption(GraveyardCast.class)
                .map(GraveyardCast::onlyFromGraveyard)
                .orElse(false);
    }

    /**
     * Flashback casting option on this card, or on its back face when only the back half is
     * castable from the graveyard (aftermath-style split cards such as Farm // Market).
     */
    public Optional<FlashbackCast> effectiveFlashbackCast() {
        Optional<FlashbackCast> own = getCastingOption(FlashbackCast.class);
        if (own.isPresent()) {
            return own;
        }
        return backFaceCard != null
                ? backFaceCard.getCastingOption(FlashbackCast.class)
                : Optional.empty();
    }

    /**
     * Half whose SPELL effects, type line, and targeting apply when casting via
     * {@link #effectiveFlashbackCast()}. For aftermath splits this is the back face; otherwise
     * this card. The physical card object in the graveyard / on the stack remains {@code this}
     * so exile disposition still moves the parent split card.
     */
    public Card graveyardCastHalf() {
        if (getCastingOption(FlashbackCast.class).isPresent()) {
            return this;
        }
        if (backFaceCard != null && backFaceCard.getCastingOption(FlashbackCast.class).isPresent()) {
            return backFaceCard;
        }
        return this;
    }

    /** The index of this card's chapter ability {@code trigger} in {@link #abilities}, or -1 when it has none. */
    private int indexOfChapterAbility(ChapterTrigger trigger) {
        for (int i = 0; i < abilities.size(); i++) {
            if (abilities.get(i) instanceof TriggeredAbility ability && ability.hasTrigger(trigger)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Every activated ability of this card in the order they were added, whatever zones they function
     * from (CR 113.6). Most readers want {@link #getActivatedAbilities(Zone)}.
     */
    public List<ActivatedAbility> getActivatedAbilities() {
        return Collections.unmodifiableList(activatedAbilities);
    }

    /**
     * The activated abilities that function while this card is in {@code zone} (CR 113.6), in the order
     * they were added: {@link Zone#BATTLEFIELD} for a permanent's abilities, mana abilities included,
     * {@link Zone#HAND} for cycling and ninjutsu, {@link Zone#GRAVEYARD} for unearth and the like,
     * {@link Zone#STACK} for a spell's and {@link Zone#EXILE} for an exiled card's.
     */
    public List<ActivatedAbility> getActivatedAbilities(Zone zone) {
        Map<Zone, List<ActivatedAbility>> byZone = activatedAbilitiesByZone;
        if (byZone == null) {
            Map<Zone, List<ActivatedAbility>> built = new EnumMap<>(Zone.class);
            for (ActivatedAbility ability : activatedAbilities) {
                for (Zone abilityZone : ability.getZones().zones()) {
                    built.computeIfAbsent(abilityZone, z -> new ArrayList<>()).add(ability);
                }
            }
            built.replaceAll((z, abilities) -> List.copyOf(abilities));
            byZone = Collections.unmodifiableMap(built);
            activatedAbilitiesByZone = byZone;
        }
        return byZone.getOrDefault(zone, List.of());
    }

    /** Adds an activated ability that functions from the zones the ability names, the battlefield by default. */
    public void addActivatedAbility(ActivatedAbility ability) {
        assertMutable();
        activatedAbilities.add(ability);
        activatedAbilitiesByZone = null;
    }

    /** Adds an activated ability that functions from {@code zones}, such as cycling from the hand. */
    public void addActivatedAbility(AbilityZones zones, ActivatedAbility ability) {
        addActivatedAbility(ability.withZones(zones));
    }

    /** Removes every activated ability, whatever zones it functions from. */
    public void clearActivatedAbilities() {
        removeActivatedAbilitiesIf(ability -> true);
    }

    /** Removes every activated ability that matches {@code filter}, whatever zones it functions from. */
    public void removeActivatedAbilitiesIf(Predicate<ActivatedAbility> filter) {
        assertMutable();
        if (activatedAbilities.removeIf(filter)) {
            activatedAbilitiesByZone = null;
        }
    }

    /**
     * Adds plain cycling for {@code cost} — "{@code Cost, Discard this card: Draw a card.}"
     *
     * <p>Both halves of this matter to the engine, which is why it is one call: cycling is only
     * activatable from hand, and {@link ActivatedAbility#isCyclingAbility()} recognises it by the
     * description beginning with "Cycling", so the reminder text is built from the cost here
     * rather than retyped per card.
     *
     * <p>Abilities triggered by cycling (such as the Sojourners and Resounding cycles) belong
     * in a {@code Triggers.youCycleThisCard()} ability; they trigger separately from the cycling draw ability.
     * Typecycling and landcycling instead use a hand activated ability that searches rather
     * than draws.
     */
    public void addCycling(String cost) {
        addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(false, cost,
                List.of(new DrawCardEffect(1)),
                "Cycling " + cost + " (" + cost + ", Discard this card: Draw a card.)"));
    }

    /**
     * Adds ninjutsu for {@code cost} — "{@code Cost, Reveal this card from your hand, Return an
     * unblocked attacking creature you control to its owner's hand: Put this card onto the
     * battlefield from your hand tapped and attacking.}" (CR 702.49a).
     *
     * <p>Like cycling this is one call because both halves matter to the engine: ninjutsu functions
     * only from hand, and {@link ActivatedAbility#isNinjutsuAbility()} is what makes the activation
     * path pay the return-an-attacker cost, leave the source in hand, and enter it attacking the
     * same defender the returned creature was attacking (CR 702.49c).
     */
    public void addNinjutsu(String cost) {
        addActivatedAbility(ninjutsuAbility(cost));
    }

    /** Builds a ninjutsu ability for a card in hand, including the engine's special activation flag. */
    public static ActivatedAbility ninjutsuAbility(String cost) {
        return new ActivatedAbility(false, cost,
                List.of(new NinjutsuEffect()),
                "Ninjutsu " + cost + " (" + cost + ", Return an unblocked attacker you control to hand: "
                        + "Put this card onto the battlefield from your hand tapped and attacking.)")
                .withNinjutsu()
                .withZones(AbilityZones.HAND);
    }

    /** Adds Sneak for {@code cost}. */
    public void addSneak(String cost) {
        addCastingOption(AlternateHandCast.sneak(cost));
    }

    /**
     * Adds unearth for {@code cost}: return this card from the graveyard to the battlefield with
     * haste, exiled at the beginning of the next end step, sorcery speed only.
     *
     * <p>Only for a card that has unearth itself. Sedris, the Traitor King grants unearth to
     * <em>other</em> creatures and is a different effect entirely.
     */
    public void addUnearth(String cost) {
        addActivatedAbility(unearthAbility(cost));
    }

    /** Builds the unearth graveyard-activated ability for {@code cost}. */
    public static ActivatedAbility unearthAbility(String cost) {
        return new ActivatedAbility(false, cost,
                List.of(ReturnCardFromGraveyardEffect.builder()
                        .destination(GraveyardChoiceDestination.BATTLEFIELD)
                        .filter(new CardIsSelfPredicate())
                        .returnAll(true)
                        .grantHaste(true)
                        .exileAtEndStep(true)
                        .exileIfLeavesBattlefield(true)
                        .unearth(true)
                        .build()),
                "Unearth " + cost,
                ActivationTimingRestriction.SORCERY_SPEED)
                .withZones(AbilityZones.GRAVEYARD);
    }

    /**
     * Adds embalm for {@code cost}: exile this card from the graveyard to create a token copy that
     * is a white Zombie with no mana cost, sorcery speed only.
     *
     * @param creatureTypes the card's own creature types as they read in the reminder text
     *                      ("Human Cleric", "Bird Warrior"). They cannot be derived here — the
     *                      subtypes are loaded from Scryfall after the constructor runs.
     */
    public void addEmbalm(String cost, String creatureTypes) {
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(false, cost,
                List.of(new ExileSelfFromGraveyardCost(),
                        embalmCopy()),
                "Embalm " + cost + " (" + cost + ", Exile this card from your graveyard: Create a token "
                        + "that's a copy of it, except it's a white Zombie " + creatureTypes
                        + " with no mana cost. Embalm only as a sorcery.)",
                ActivationTimingRestriction.SORCERY_SPEED));
    }

    /**
     * Builds an embalm graveyard-activated ability for {@code cost}. This form is used when a
     * permanent grants embalm to a card whose own creature types are not available in the granting
     * permanent's constructor.
     */
    public static ActivatedAbility embalmAbility(String cost) {
        return new ActivatedAbility(false, cost,
                List.of(new ExileSelfFromGraveyardCost(),
                        embalmCopy()),
                "Embalm " + cost + " (" + cost + ", Exile this card from your graveyard: Create a token "
                        + "that's a copy of it, except it's a white Zombie with no mana cost. Embalm only as a sorcery.)",
                ActivationTimingRestriction.SORCERY_SPEED)
                .withZones(AbilityZones.GRAVEYARD);
    }

    /**
     * Embalm's "create a token that's a copy of it, except it's a white Zombie [types] with no mana cost": the source
     * card copied as a white Zombie in addition to its creature types, with no mana cost (CR 707.9b).
     */
    public static CreateTokenCopyOfTargetPermanentEffect embalmCopy() {
        return new CreateTokenCopyOfTargetPermanentEffect(List.of(CardSubtype.ZOMBIE), Set.of(), null, null, Map.of(),
                CardColor.WHITE, Set.of()).withoutManaCost().ofSource();
    }

    /**
     * Eternalize's "create a token that's a copy of it, except it's a 4/4 black Zombie [types] with no mana cost": the
     * source card copied as a 4/4 black Zombie in addition to its creature types, with no mana cost (CR 707.9b).
     */
    public static CreateTokenCopyOfTargetPermanentEffect eternalizeCopy() {
        return new CreateTokenCopyOfTargetPermanentEffect(List.of(CardSubtype.ZOMBIE), Set.of(), 4, 4, Map.of(),
                CardColor.BLACK, Set.of()).withoutManaCost().ofSource();
    }

    /**
     * Adds eternalize for {@code cost}: like {@link #addEmbalm}, except the token is a 4/4 black
     * Zombie.
     *
     * @param creatureTypes the card's own creature types as they read in the reminder text
     */
    public void addEternalize(String cost, String creatureTypes) {
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(false, cost,
                List.of(new ExileSelfFromGraveyardCost(),
                        eternalizeCopy()),
                "Eternalize " + cost + " (" + cost + ", Exile this card from your graveyard: Create a token "
                        + "that's a copy of it, except it's a 4/4 black Zombie " + creatureTypes
                        + " with no mana cost. Eternalize only as a sorcery.)",
                ActivationTimingRestriction.SORCERY_SPEED));
    }

    /**
     * Adds scavenge for {@code cost} (CR 702.97a): "{@code Cost}, Exile this card from your
     * graveyard: Put a number of +1/+1 counters equal to the power of the card you exiled on target
     * creature. Activate only as a sorcery."
     *
     * <p>The count is {@link SourceCardPower} rather than {@code SourcePower} because the scavenged
     * card is exiled as an activation cost and never was a permanent — the number comes from the
     * card itself.
     */
    public void addScavenge(String cost) {
        addActivatedAbility(scavengeAbility(cost));
    }

    /**
     * Builds the scavenge graveyard-activated ability for {@code cost}. Shared by {@link
     * #addScavenge(String)} and by static effects that grant scavenge to cards in a graveyard
     * (Varolz, the Scar-Striped grants it with a cost equal to each card's mana cost).
     */
    public static ActivatedAbility scavengeAbility(String cost) {
        return new ActivatedAbility(false, cost,
                List.of(new ExileSelfFromGraveyardCost(),
                        new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new SourceCardPower())),
                "Scavenge " + cost + " (" + cost + ", Exile this card from your graveyard: Put a number of "
                        + "+1/+1 counters equal to this card's power on target creature. Scavenge only as a sorcery.)",
                TargetFilters.creature(), null, null, ActivationTimingRestriction.SORCERY_SPEED)
                .withScavenge()
                .withZones(AbilityZones.GRAVEYARD);
    }

    public String getBackFaceClassName() {
        return null;
    }

    public void setManaCost(String manaCost) {
        assertMutable();
        this.manaCost = manaCost;
        this.combinedManaValue = null;
        this.parsedManaCost = null;
    }

    /**
     * Returns a cached parsed {@link ManaCost} for this card's mana cost string.
     * Returns {@code null} if this card has no mana cost.
     */
    public ManaCost getParsedManaCost() {
        if (manaCost == null) return null;
        ManaCost cached = parsedManaCost;
        if (cached == null) {
            cached = new ManaCost(manaCost);
            parsedManaCost = cached;
        }
        return cached;
    }

    public int getManaValue() {
        return OracleData.manaValue(combinedManaValue, getParsedManaCost());
    }

    /**
     * The smallest mana value this card can have as a spell. Only the half of a split card being
     * cast is put onto the stack (CR 709.3a), so its cheaper half counts; any other card counts
     * with its own mana value.
     */
    public int getSmallestSpellManaValue() {
        return splitHalves.size() < 2 ? getManaValue() : splitHalves.stream()
                .mapToInt(half -> half.manaCost() == null ? 0 : new ManaCost(half.manaCost()).getManaValue())
                .min()
                .orElse(getManaValue());
    }

    public boolean hasType(CardType cardType) {
        return OracleData.hasType(type, additionalTypes, cardType);
    }

    /**
     * Whether this card has "If [this card] is your commander, choose a color before the game begins. [This card] is the
     * chosen color." The choice is made with the deck and kept in {@link GameData#commanderColorChoices} (CR 903.4b).
     */
    public boolean choosesColorAsCommander() {
        return cardText != null && cardText.contains("is your commander, choose a color before the game begins");
    }

    public boolean hasKeyword(Keyword keyword) {
        return keywords.contains(keyword)
                || (keyword == Keyword.CHANGELING && getStaticEffects().stream()
                .anyMatch(effect -> effect instanceof GrantAllCreatureTypesToOwnCreaturesEffect grant
                        && grant.subject() instanceof PermanentSubject.Source));
    }

    public boolean hasAllCardNames() {
        return getStaticEffects().stream().anyMatch(AllCardNamesEffect.class::isInstance);
    }

    /**
     * The names this card can be chosen by: each half's name for a split card, otherwise its one name
     * (CR 709.4a). The combined "A // B" name is never a name a player can choose.
     */
    public List<String> getNames() {
        return OracleData.names(name);
    }

    /**
     * Whether this card has the chosen name, including either half of a split card (CR 709.4a). Compare two cards with
     * {@link CardNames#share(Card, Card)}.
     */
    public boolean hasName(String chosenName) {
        return chosenName != null
                && (chosenName.equals(name) || CardNames.share(CardNames.of(this), List.of(chosenName)));
    }

    /**
     * Whether "this creature" triggers of this card ({@code Triggers.attacks()}, "deals combat damage to a player",
     * "becomes the target") are written for the object it is attached to, as "whenever enchanted (equipped) creature
     * attacks": true of an Aura, Equipment or Fortification card. A Vehicle that is an Equipment only through an effect
     * (Bludgeon Brawl) keeps speaking of itself.
     */
    public boolean triggersForAttachedObject() {
        return isAura() || getSubtypes().contains(CardSubtype.EQUIPMENT)
                || getSubtypes().contains(CardSubtype.FORTIFICATION);
    }

    public boolean isAura() {
        return subtypes.contains(CardSubtype.AURA);
    }

    public boolean isSaga() {
        return subtypes.contains(CardSubtype.SAGA);
    }

    /**
     * The Saga's final chapter number: the greatest value among its chapter abilities, or 0 when it has none
     * (CR 715.2d). 3 for a three-chapter Saga.
     */
    public int getSagaFinalChapter() {
        int finalChapter = 0;
        for (Ability ability : abilities) {
            if (ability instanceof TriggeredAbility triggered) {
                for (TriggerCondition condition : triggered.conditions()) {
                    if (condition.trigger() instanceof ChapterTrigger chapter) {
                        finalChapter = Math.max(finalChapter, chapter.chapter());
                    }
                }
            }
        }
        return finalChapter;
    }

    public boolean isEnchantPlayer() {
        return isAura() && (subtypes.contains(CardSubtype.CURSE) || enchantPlayer);
    }

    /** Whether this Aura needs a player/permanent attachment target when cast or entering. */
    public boolean isAuraThatRequiresAttachment() {
        return isAura() && !enchantZone;
    }

}
