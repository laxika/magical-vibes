package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardNameAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseSubtypeForSourceEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.effect.ManaSpendRestriction;
import com.github.laxika.magicalvibes.model.effect.PayFreeCastCostIncreaseEffect;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public sealed interface ChoiceContext {

    /**
     * The affected player selects the mana ability used by a resolving land drain.
     *
     * @param playerId         the drained player, whose lands are activated
     * @param delayedColorless the drained mana is lost and its controller adds that much {C} later
     *                         (Pygmy Hippo) instead of taking the mana (Drain Power)
     */
    record LandManaDrainAbilityChoice(StackEntry entry, UUID playerId, UUID landId,
                                      List<Integer> abilityIndices, List<UUID> remainingLandIds,
                                      boolean delayedColorless)
            implements ChoiceContext {
        public LandManaDrainAbilityChoice {
            entry = new StackEntry(entry);
            abilityIndices = List.copyOf(abilityIndices);
            remainingLandIds = List.copyOf(remainingLandIds);
        }
    }


    /**
     * The caster of a spell from the top of a library chooses which kind of counter to remove from a creature for
     * the permission's counter-removal cost (Falco Spara, Pactweaver); {@code cast} is the request to make again with
     * the kinds chosen so far.
     */
    record LibraryTopCastCounterTypeChoice(GameData.LibraryTopCastReplay cast) implements ChoiceContext {
    }

    /** Retains an exile cast while its controller chooses the types of counters to remove. */
    record ExileCastCounterTypeChoice(UUID exileCardId, Integer xValue, UUID targetId,
                                      List<UUID> counterPermanentIds, List<UUID> convokeCreatureIds,
                                      List<UUID> waterbendPermanentIds, boolean waterbendPaid,
                                      List<UUID> targetIds, boolean resolutionCast, boolean autoPass,
                                      boolean copy, boolean putOnBottom, boolean flashforwardCast,
                                      Zone sourceZoneOverride, boolean fromBattlefield,
                                      List<CounterType> chosenTypes, boolean castAsAdventure) implements ChoiceContext {
        public ExileCastCounterTypeChoice {
            counterPermanentIds = List.copyOf(counterPermanentIds);
            convokeCreatureIds = List.copyOf(convokeCreatureIds);
            waterbendPermanentIds = List.copyOf(waterbendPermanentIds);
            targetIds = List.copyOf(targetIds);
            chosenTypes = List.copyOf(chosenTypes);
        }
    }

    /** A controller chooses which of their exiled permanents is replaced next. */
    record PermanentReplacementOrder(List<UUID> permanentIds) implements ChoiceContext {
        public PermanentReplacementOrder {
            permanentIds = List.copyOf(permanentIds);
        }
    }


    /** The affected player chooses one overlapping creature-damage prevention shield. */
    record CreaturePreventionLifeGainChoice(int preventedDamage, List<UUID> shieldControllers)
            implements ChoiceContext {
        public CreaturePreventionLifeGainChoice {
            shieldControllers = List.copyOf(shieldControllers);
        }
    }


    /** The resolving mutating spell's controller chooses its position in the merged creature. */
    record MutateOrderChoice(StackEntry entry) implements ChoiceContext {
        public MutateOrderChoice {
            entry = new StackEntry(entry);
        }
    }

    /** Retains an activation while its controller chooses how to pay a forage cost. */
    record ActivatedAbilityForageCostChoice(UUID playerId, PendingAbilityActivation activation)
            implements ChoiceContext {}

    /**
     * Announces how a spell cast without paying its mana cost pays its "[A] or [B]" additional cost, before its targets
     * are chosen (CR 601.2b, 601.2c): {@code card} is the face cast from {@code zone}, the answer is kept by
     * {@code cardId} and the cast goes on as {@code resume} says.
     */
    record FreeCastCostWayChoice(UUID playerId, UUID cardId, Card card, Zone zone,
                                 com.github.laxika.magicalvibes.model.effect.PayFreeCastCostIncreaseEffect.PausedCast resume)
            implements ChoiceContext {}

    /**
     * Announces the X of a kicker with {X} a spell cast during a resolution may pay, or that it isn't kicked, before its
     * targets are chosen (CR 601.2b): {@code card} is the face cast from {@code zone}, the answer is kept by
     * {@code cardId} and the cast goes on as {@code resume} says.
     */
    record FreeCastKickerXChoice(UUID playerId, UUID cardId, Card card, Zone zone,
                                 com.github.laxika.magicalvibes.model.effect.PayFreeCastCostIncreaseEffect.PausedCast resume)
            implements ChoiceContext {}

    /** Chooses whether to discard or pay mana for a prepared spell cast without its mana cost. */
    record FreeCastAdditionalCostChoice(StackEntry entry) implements ChoiceContext {
        public FreeCastAdditionalCostChoice {
            entry = new StackEntry(entry);
        }
    }

    /** Chooses between a card's shuffle replacement and an applicable graveyard exile replacement. */
    record GraveyardShuffleOrExileReplacementChoice(UUID ownerId, Card card) implements ChoiceContext {}

    /**
     * CR 616.1: two or more graveyard exile replacements would exile {@code card}, on its way to {@code ownerId}'s
     * graveyard, with different outcomes, so the card's controller (its owner when it has none) chooses the one
     * that applies.
     */
    record GraveyardExileReplacementChoice(UUID ownerId, Card card, List<Option> options) implements ChoiceContext {

        public GraveyardExileReplacementChoice {
            options = List.copyOf(options);
        }

        /**
         * One outcome on offer.
         *
         * @param label             the option shown to the owner
         * @param rider             what happens to the card besides being exiled
         * @param sourcePermanentId the permanent the card is exiled with, for
         *                          {@link com.github.laxika.magicalvibes.model.effect.GraveyardExileReplacementEffect.Rider#EXILED_WITH_SOURCE}
         */
        public record Option(String label,
                             com.github.laxika.magicalvibes.model.effect.GraveyardExileReplacementEffect.Rider rider,
                             UUID sourcePermanentId) {}
    }

    /**
     * A discarded card with both its own madness ability and a granted one (CR 702.35a) is discarded
     * into exile under the madness cost its owner picks. {@code nativeCost} and {@code grantedCost} are
     * the two mana costs, in the order the choice offers them.
     */
    record MadnessCostChoice(UUID ownerId, Card card, String nativeCost, String grantedCost) implements ChoiceContext {}

    /**
     * CR 616.1: two or more replacement effects would put a resolving instant or sorcery spell somewhere other
     * than its owner's graveyard, with different outcomes, so the spell's controller picks the one that applies.
     * {@code card} is the spell's card, {@code physicalCard} the card that actually leaves the stack, and the card
     * stays out of every zone until the controller answers.
     */
    record ResolvingSpellReplacementChoice(UUID controllerId, UUID ownerId, Card card, Card physicalCard,
                                           List<Option> options) implements ChoiceContext {

        public ResolvingSpellReplacementChoice {
            options = List.copyOf(options);
        }

        /** What a chosen replacement does with the spell's card. */
        public enum Kind {
            /** Exiled with nothing else: flashback, or "exile it instead" (CR 702.34a). */
            EXILE,
            /** Exiled with rebound's delayed cast from exile (CR 702.88a). */
            REBOUND,
            /** Put on the bottom of its owner's library. */
            BOTTOM_OF_LIBRARY,
            /** Moved as {@link #triggered()} says. */
            TRIGGERED,
            /**
             * Exiled by a battlefield-wide graveyard exile replacement with a rider (exiled with its source, or with
             * a void counter), as {@link #staticExile()} says. A plain one is {@link #EXILE}.
             */
            STATIC_EXILE
        }

        /**
         * One outcome on offer.
         *
         * @param label       the option shown to the controller
         * @param kind        what the replacement does with the card
         * @param triggered   the trigger-created replacement, for {@link Kind#TRIGGERED} only
         * @param staticExile the static graveyard exile replacement's outcome, for {@link Kind#STATIC_EXILE} only
         */
        public record Option(String label, Kind kind, SpellExileReplacement triggered,
                             GraveyardExileReplacementChoice.Option staticExile) {

            /** An outcome that isn't a {@link Kind#STATIC_EXILE}. */
            public Option(String label, Kind kind, SpellExileReplacement triggered) {
                this(label, kind, triggered, null);
            }
        }
    }

    /**
     * The controller picks whether cards held out of every zone by a library look all go onto the
     * battlefield or all into hand (Green Sun's Twilight).
     */
    record HeldCardsZoneChoice(UUID controllerId, List<Card> cards) implements ChoiceContext {
        public HeldCardsZoneChoice {
            cards = List.copyOf(cards);
        }
    }

    /** Divides one source's shared combat-damage prevention among its recipients. */
    record CombatSharedDamagePreventionChoice(UUID preventionSourceId, UUID damageSourceId,
                                             UUID controllerId, int remaining,
                                             List<UUID> recipients, Map<UUID, Integer> damage)
            implements ChoiceContext {
        public CombatSharedDamagePreventionChoice {
            recipients = List.copyOf(recipients);
            damage = Map.copyOf(damage);
        }
    }

    /**
     * Which of several competing combat damage assignment effects (assign damage equal to mana value or to toughness)
     * a creature's controller applies to that creature's combat damage.
     */
    record CombatDamageAssignmentModeChoice(UUID creatureId, UUID controllerId) implements ChoiceContext {
        public static final String MANA_VALUE = "Mana value";
        public static final String TOUGHNESS = "Toughness";
    }

    /**
     * A separately applicable counter replacement, identified by its source.
     *
     * @param key    the stable answer key of its option, its number among the replacements
     * @param label  its source as the chooser reads it, numbered ("Hardened Scales (1)"); a face-down source is
     *               named only to a player who may look at it (CR 708.5, 708.6)
     * @param effect the replacement
     */
    record CounterReplacement(String key, GameText label, CardEffect effect) {

        /** Its option in the replacement-order prompt. */
        public ChoiceOption option() {
            return new ChoiceOption(key, label);
        }
    }

    /**
     * Retains counter placement while the affected permanent's controller orders replacements. {@code placerId} is the
     * player who puts the waiting placement's counters. What follows it is {@code subsequentTargets}, or, for counters
     * each chooser puts on what they chose, {@code subsequentChoices}. {@code placed} are the placements the effect
     * already made, one batch with those still to come (CR 603.2c).
     */
    record CounterReplacementOrder(StackEntry entry, UUID targetId, int count,
                                   List<CounterReplacement> remaining,
                                   com.github.laxika.magicalvibes.model.effect.PutCountersEffect effect,
                                   List<UUID> subsequentTargets, int originalCount,
                                   List<CounterPlacement> placed, UUID placerId,
                                   List<StepOutcome.Choice> subsequentChoices) implements ChoiceContext {
        public CounterReplacementOrder {
            remaining = List.copyOf(remaining);
            subsequentTargets = List.copyOf(subsequentTargets);
            placed = placed == null ? List.of() : List.copyOf(placed);
            subsequentChoices = subsequentChoices == null ? List.of() : List.copyOf(subsequentChoices);
        }
    }

    /**
     * One placement of a batch of counters: {@code count} counters {@code placerId} put on {@code permanentId}, which
     * {@code controllerId} controlled and which was a planeswalker ({@code planeswalker}) as they were put.
     */
    record CounterPlacement(UUID permanentId, UUID placerId, UUID controllerId, boolean planeswalker, int count) {}

    /**
     * A counter placement on an entering permanent that was applied with the default replacement
     * order, although the order of {@code replacements} changes how many counters it enters with.
     * {@code placedCount} is the number the default order put on it.
     */
    record EntryCounterPlacement(CounterType type, int count, int placedCount,
                                 List<CounterReplacement> replacements) {
        public EntryCounterPlacement {
            replacements = List.copyOf(replacements);
        }
    }

    /**
     * Holds a permanent's battlefield entry, after its counters were placed but before it is on the
     * battlefield, while its controller orders the counter replacements of {@code placements}' first
     * placement (CR 616.1). {@code count} is that placement's count after the replacements already
     * chosen, and {@code remaining} the replacements still to order.
     */
    record EntryCounterReplacementOrder(BattlefieldEntryRequest request, UUID controllerId,
                                        Map<CounterType, Integer> countersBeforeEntry,
                                        com.github.laxika.magicalvibes.model.effect.RevealSubtypeOrEntersTappedEffect revealEffect,
                                        com.github.laxika.magicalvibes.model.effect.RevealSubtypeOrEntersWithCountersEffect revealWithCountersEffect,
                                        List<EntryCounterPlacement> placements, int count,
                                        List<CounterReplacement> remaining) implements ChoiceContext {
        public EntryCounterReplacementOrder {
            countersBeforeEntry = Map.copyOf(countersBeforeEntry);
            placements = List.copyOf(placements);
            remaining = List.copyOf(remaining);
        }
    }

    /**
     * One "if it would die, ... instead" replacement offered to a dying creature's controller.
     * Effects whose outcomes are identical are offered as a single {@link Kind#PLAIN} option.
     *
     * @param key                the stable answer key of its option, its position among the options offered
     * @param label              what the choosing player reads; a face-down source is named only to a player who
     *                           may look at it (CR 708.5, 708.6), and the log line of the choice keeps it as
     *                           {@link GameText} so it is rendered per reader too
     * @param kind               what the replacement does instead of putting the creature into a graveyard
     * @param effect             the opponent-controlled replacement, for {@link Kind#OPPONENT}
     * @param sourceCard         the card generating the replacement, when it matters to the outcome
     * @param sourceControllerId the player controlling that card, for {@link Kind#OPPONENT}
     * @param sourcePermanentId  the permanent generating the replacement, when it matters to the outcome
     */
    record DeathExileReplacement(String key, GameText label, Kind kind,
                                 com.github.laxika.magicalvibes.model.effect.ExileOpponentCreaturesInsteadOfDyingEffect effect,
                                 Card sourceCard, UUID sourceControllerId, UUID sourcePermanentId) {

        /** A replacement read as {@code label}, keyed by its kind until {@link #withKey} gives its position. */
        public DeathExileReplacement(GameText label, Kind kind,
                                     com.github.laxika.magicalvibes.model.effect.ExileOpponentCreaturesInsteadOfDyingEffect effect,
                                     Card sourceCard, UUID sourceControllerId, UUID sourcePermanentId) {
            this(kind.name(), label, kind, effect, sourceCard, sourceControllerId, sourcePermanentId);
        }

        /** A replacement that names no object: {@code label} is also its key. */
        public DeathExileReplacement(String label, Kind kind,
                                     com.github.laxika.magicalvibes.model.effect.ExileOpponentCreaturesInsteadOfDyingEffect effect,
                                     Card sourceCard, UUID sourceControllerId, UUID sourcePermanentId) {
            this(label, GameText.plain(label), kind, effect, sourceCard, sourceControllerId, sourcePermanentId);
        }

        /** This replacement answered by {@code newKey}. */
        public DeathExileReplacement withKey(String newKey) {
            return new DeathExileReplacement(newKey, label, kind, effect, sourceCard, sourceControllerId,
                    sourcePermanentId);
        }

        /** Its option in the replacement prompt. */
        public ChoiceOption option() {
            return new ChoiceOption(key, label);
        }

        public enum Kind {
            /** Another replacement returns it to its owner's hand (Firestorm Phoenix). */
            RETURN_TO_HAND,
            /** Its own replacement puts it into its owner's library (Gravebane Zombie). */
            LIBRARY,
            /** Its card is revealed and put on the bottom of its owner's library (Wheel of Sun and Moon). */
            BOTTOM_OF_LIBRARY,
            /** Its own replacement reveals it and shuffles it into its owner's library (Progenitus). */
            SHUFFLE_INTO_LIBRARY,
            /** Exiles the creature with no further effect. */
            PLAIN,
            /** An opponent's replacement with a rider (Kalitas's Zombie, Gisa's tracking, ...). */
            OPPONENT,
            /** A spell's "exile it instead" that links the exiled card to its source. */
            TRACKED,
            /** A permanent's graveyard replacement that exiles the card with it (Void Maw, Valgavoth). */
            EXILED_WITH_PERMANENT,
            /** Exiles the card with a blood counter. */
            BLOOD_COUNTER,
            /** An opponent's graveyard replacement exiles the card with a void counter (Dauthi Voidwalker). */
            VOID_COUNTER,
            /** A face-up plane's exile replacement that also costs its controller life. */
            PLANAR,
            /** Exiles the permanent and returns it at the beginning of the next end step. */
            RETURN_AT_END_STEP,
            /** Its own replacement exiles it with egg counters (Darigaaz Reincarnated). */
            EGG_COUNTERS,
            /** Its own replacement exiles it and gives its controller an extra turn. */
            EXTRA_TURN,
            /** Its controller declined its only replacement, a "may" (Pulmonic Sliver); it dies normally. */
            NO_REPLACEMENT;

            /** Whether choosing it leaves the card in exile, so only its rider depends on the choice. */
            public boolean exiles() {
                return this != RETURN_TO_HAND && this != LIBRARY && this != BOTTOM_OF_LIBRARY
                        && this != SHUFFLE_INTO_LIBRARY && this != NO_REPLACEMENT;
            }
        }
    }

    /**
     * CR 616.1: the controller of the dying creature {@code permanentId} picks which of
     * {@code options} applies before the creature leaves the battlefield. For a creature of a departure
     * batch ({@code inDepartureBatch}) the choice is recorded on the pending batch, which is performed
     * once every such choice is made. Otherwise it was asked before the resolving effect or choice
     * completion changed anything: the choice is recorded and the effect is resolved again, its death
     * consuming the choice.
     */
    record DeathExileReplacementChoice(UUID permanentId, List<DeathExileReplacement> options,
                                       boolean inDepartureBatch) implements ChoiceContext {
        public DeathExileReplacementChoice {
            options = List.copyOf(options);
        }
    }

    /**
     * CR 616.1: the event's chooser picks which of {@code options} — the replacement and/or
     * prevention effects that currently apply to {@code event} — to apply next. {@code previews}
     * summarizes, per option, what choosing it can still lead to (empty when not computed).
     */
    record ReplacementEffectOrder(com.github.laxika.magicalvibes.model.replacement.ReplacementEvent event,
                                  List<com.github.laxika.magicalvibes.model.replacement.ReplacementOption> options,
                                  List<com.github.laxika.magicalvibes.model.replacement.ReplacementOptionPreview> previews)
            implements ChoiceContext {
        public ReplacementEffectOrder {
            options = List.copyOf(options);
            previews = List.copyOf(previews);
        }

    }

    /**
     * Chooses a legal front or Adventure spell face for a cast granted during resolution; {@code baseGenericCost} is
     * the generic mana it is cast for rather than its mana cost (CR 118.9), 0 for a cast without paying it.
     */
    record ExileFreeCastFaceChoice(UUID exileCardId, Map<String, Integer> faces,
                                  boolean grantHaste, boolean returnToHandIfUnable,
                                  boolean suspendHaste, boolean completeInput, int baseGenericCost)
            implements ChoiceContext {
        public ExileFreeCastFaceChoice {
            faces = Map.copyOf(faces);
        }

        public ExileFreeCastFaceChoice(UUID exileCardId, Map<String, Integer> faces, boolean grantHaste,
                                       boolean returnToHandIfUnable, boolean suspendHaste, boolean completeInput) {
            this(exileCardId, faces, grantHaste, returnToHandIfUnable, suspendHaste, completeInput, 0);
        }
    }

    /**
     * Chooses whether an exiled adventurer card a resolving "you may cast it" lets its controller cast, paying its
     * costs, is cast as the card or as its Adventure (CR 716.3), both being castable. {@code faces} maps each label to
     * whether it is the Adventure; the other components carry the cast it continues.
     */
    record ExileReducedCastFaceChoice(UUID cardId, int genericCostReduction,
                                      boolean putOnBottomOfOwnersLibraryInsteadOfGraveyard,
                                      Map<String, Boolean> faces) implements ChoiceContext {
        public ExileReducedCastFaceChoice {
            faces = Map.copyOf(faces);
        }
    }

    /**
     * Chooses whether an exiled adventurer card a resolving "you may cast that card. If you don't, X" lets its
     * controller cast for its mana cost ({@code CastCardEffect.ifNotCast}) is cast as the card or as its Adventure
     * (CR 716.3), both being castable. {@code faces} maps each label to whether it is the Adventure;
     * {@code ifNotCastEffect} resolves next if the cast can't be finished.
     */
    record PaidExileCastFaceChoice(UUID cardId, CardEffect ifNotCastEffect,
                                   Map<String, Boolean> faces) implements ChoiceContext {
        public PaidExileCastFaceChoice {
            faces = Map.copyOf(faces);
        }
    }

    /**
     * Chooses whether the free-cast queue's first card, an adventurer card both of whose faces the effect allows, is
     * cast as the card or as its Adventure (CR 716.3). {@code faces} maps each label to whether it is the Adventure.
     */
    record FreeCastQueueFaceChoice(UUID cardId, Map<String, Boolean> faces) implements ChoiceContext {
        public FreeCastQueueFaceChoice {
            faces = Map.copyOf(faces);
        }
    }

    /**
     * Chooses whether a card found or looked at in a library and cast from there without paying its mana cost, an
     * adventurer card both of whose faces the effect allows, is cast as the card or as its Adventure (CR 716.3). The
     * card has left its zone; {@code cast} says where it goes if it isn't cast. {@code faces} maps each label to
     * whether it is the Adventure.
     */
    record LibraryFreeCastFaceChoice(Card card, Zone sourceZone,
                                     PayFreeCastCostIncreaseEffect.LibraryCast cast,
                                     Map<String, Boolean> faces) implements ChoiceContext {
        public LibraryFreeCastFaceChoice {
            faces = Map.copyOf(faces);
        }
    }

    /**
     * Chooses the next mode of a modal spell played from the top of a library without paying its mana cost (Djinn of
     * Wishes), one at a time (CR 601.2b, 700.2): {@code modes} the modes offered next by label, {@code chosenModes}
     * those chosen so far, up to {@code maximumChoices}, and {@code mayStop} whether the caster may stop now. The card
     * stays on top until its cost increases are paid, after the modes and their targets (CR 601.2b, 601.2c, 601.2g);
     * {@code cast} is the play, answered as declined when they aren't.
     */
    record LibraryFreeCastModeChoice(UUID cardId, Map<String, Integer> modes,
                                     PayFreeCastCostIncreaseEffect.LibraryTopCast cast,
                                     List<Integer> chosenModes, int maximumChoices, boolean mayStop)
            implements ChoiceContext {
        /** The first mode choice of a spell that chooses one mode. */
        public LibraryFreeCastModeChoice(UUID cardId, Map<String, Integer> modes,
                                         PayFreeCastCostIncreaseEffect.LibraryTopCast cast) {
            this(cardId, modes, cast, List.of(), 1, false);
        }

        public LibraryFreeCastModeChoice {
            modes = Map.copyOf(modes);
            chosenModes = List.copyOf(chosenModes);
            Objects.requireNonNull(cast, "cast");
        }
    }

    /**
     * Chooses the next mode of a modal spell cast from a graveyard during resolution (Quistis Trepe), one at a time
     * (CR 601.2b, 700.2): {@code modes} the modes offered next by label, {@code chosenModes} those chosen so far, up
     * to {@code maximumChoices}, and {@code mayStop} whether the caster may stop now. {@code castEffect} is the
     * graveyard-cast permission being used and {@code chosenX} the X already announced for the cast, if any.
     */
    record GraveyardCastModeChoice(PendingMayAbility ability,
                                   CastCardEffect castEffect,
                                   Integer chosenX, Map<String, Integer> modes,
                                   List<Integer> chosenModes, int maximumChoices, boolean mayStop)
            implements ChoiceContext {
        /** The first mode choice of a spell that chooses one mode. */
        public GraveyardCastModeChoice(PendingMayAbility ability, CastCardEffect castEffect, Integer chosenX,
                                       Map<String, Integer> modes) {
            this(ability, castEffect, chosenX, modes, List.of(), 1, false);
        }

        public GraveyardCastModeChoice {
            modes = Map.copyOf(modes);
            chosenModes = List.copyOf(chosenModes);
        }
    }

    /** Chooses the mode of an exiled copy of a modal card as it is cast during resolution (Reenact the Crime). */
    record ExileCopyCastModeChoice(PendingMayAbility ability, Map<String, Integer> modes) implements ChoiceContext {
        public ExileCopyCastModeChoice {
            modes = Map.copyOf(modes);
        }
    }

    /** Adds chosen fixed-color mana before resolving the remaining effects of a mana ability. */
    record FixedManaColorThenEffectsChoice(UUID recipientPlayerId, List<ManaColor> colors,
                                           int amount, StackEntry followUp) implements ChoiceContext {
        public FixedManaColorThenEffectsChoice {
            colors = List.copyOf(colors);
            followUp = new StackEntry(followUp);
        }
    }

    /**
     * Orders the objects a player puts on the stack together, from the bottom of the stack upward: their simultaneous
     * triggered abilities (CR 603.3b), or the spell copies one effect puts there at once under their control.
     */
    record TriggerOrder(List<UUID> remainingIds, List<UUID> orderedIds) implements ChoiceContext {
        public TriggerOrder {
            remainingIds = List.copyOf(remainingIds);
            orderedIds = List.copyOf(orderedIds);
        }
    }

    /**
     * Arranges cards put into {@code ownerId}'s graveyard at the same time (CR 404.3), from the bottom upward: each
     * answer picks the next card to put in, which ends up below the cards picked after it.
     */
    record GraveyardArrangement(UUID ownerId, List<UUID> remainingIds, List<UUID> orderedIds) implements ChoiceContext {
        public GraveyardArrangement {
            remainingIds = List.copyOf(remainingIds);
            orderedIds = List.copyOf(orderedIds);
        }
    }

    /** Chooses the result of conflicting tapped and untapped entry replacements. */
    record TappedEntryStateChoice(BattlefieldEntryRequest request) implements ChoiceContext {
        public TappedEntryStateChoice {
            request = request.deepCopy();
        }
    }

    /**
     * Orders several "enters as a copy of ..." replacement effects (CR 616.1). {@code sourceIds} lines up
     * with the prompt's options: the chosen source is the effect applied last, so its copy is the result.
     */
    record EnterAsCopyOrderChoice(BattlefieldEntryRequest request, List<UUID> sourceIds) implements ChoiceContext {
        public EnterAsCopyOrderChoice {
            request = request.deepCopy();
            sourceIds = List.copyOf(sourceIds);
        }
    }

    /** Positions an entering creature, or an existing creature whose controller has changed. */
    record CreaturePositionChoice(BattlefieldEntryRequest request, UUID permanentId,
                                  List<String> options) implements ChoiceContext {
        public CreaturePositionChoice {
            request = request == null ? null : request.deepCopy();
            options = List.copyOf(options);
        }
    }

    /** Chooses between the printed creature mana cost and its morph cost for a manifested or cloaked card. */
    record TurnFaceUpCostChoice(UUID permanentId) implements ChoiceContext {}

    /** The controller chooses a dungeon or an outgoing room while resolving venture. */
    record VentureChoice(StackEntry sourceEntry, Dungeon dungeon, Map<String, Integer> rooms)
            implements ChoiceContext {
        public VentureChoice {
            sourceEntry = new StackEntry(sourceEntry);
            rooms = Map.copyOf(rooms);
        }
    }

    /**
     * Chooses the destruction replacement (CR 614.8) that saves {@code permanentId}, a permanent of a departure
     * batch. It is asked in the batch's gather stage, before anything leaves, and recorded on the pending batch,
     * which applies it once every question of the batch is answered. {@code shields} maps each option's answer key to
     * the destruction replacement option it applies.
     */
    record RegenerationShieldChoice(UUID permanentId, Map<String, String> shields) implements ChoiceContext {
        public RegenerationShieldChoice {
            shields = Map.copyOf(shields);
        }
    }

    record CappedCounterAmountChoice(UUID sourcePermanentId) implements ChoiceContext {}

    /** A Saga chapter's counter division; {@code triggerRecord} is the entry the stack door parked. */
    record SagaChapterCounterAssignment(Card sourceCard, UUID controllerId, List<CardEffect> effects,
                                         UUID sourcePermanentId, String chapterName, CounterType counterType,
                                         List<UUID> targetIds, Map<UUID, Integer> assignments, int total,
                                         int nextTargetIndex, StackEntry triggerRecord) implements ChoiceContext {

        public SagaChapterCounterAssignment {
            effects = List.copyOf(effects);
            targetIds = List.copyOf(targetIds);
            assignments = Map.copyOf(new java.util.LinkedHashMap<>(assignments));
        }
    }

    /**
     * Division before a spell or triggered ability is stacked; a null counter type denotes damage.
     * A non-null {@code stackEntryId} names a triggered ability already on the stack whose division
     * is being announced before any player receives priority; the answer is recorded on that entry
     * instead of pushing a new one. {@code entryTargetIds} and {@code entryTargetGroupSizes}, when
     * set, are every target of an ETB ability whose counters are divided among only one of its target
     * groups (Rhino, Terrible Trampler also destroys a target land), so the ability's stack entry
     * keeps all of its targets while only {@code targetIds} receive counters.
     */
    record CounterDistributionAssignment(Card sourceCard, UUID controllerId, List<CardEffect> effects,
                                          UUID sourcePermanentId, CounterType counterType,
                                          List<UUID> targetIds, Map<UUID, Integer> assignments, int total,
                                          int nextTargetIndex, boolean allowsPartialDistribution,
                                          PermanentChoiceContext.HandCastSpellTarget spellCast,
                                          UUID stackEntryId, List<UUID> entryTargetIds,
                                          List<Integer> entryTargetGroupSizes,
                                          StackEntry triggerRecord) implements ChoiceContext {

        public CounterDistributionAssignment(Card sourceCard, UUID controllerId, List<CardEffect> effects,
                                              UUID sourcePermanentId, CounterType counterType,
                                              List<UUID> targetIds, Map<UUID, Integer> assignments, int total,
                                              int nextTargetIndex, boolean allowsPartialDistribution,
                                              PermanentChoiceContext.HandCastSpellTarget spellCast,
                                              UUID stackEntryId, List<UUID> entryTargetIds,
                                              List<Integer> entryTargetGroupSizes) {
            this(sourceCard, controllerId, effects, sourcePermanentId, counterType, targetIds, assignments,
                    total, nextTargetIndex, allowsPartialDistribution, spellCast, stackEntryId, entryTargetIds,
                    entryTargetGroupSizes, null);
        }

        /**
         * This division for {@code record}, the triggered ability the stack door parked for its targets and division,
         * which the division finishes.
         */
        public CounterDistributionAssignment withTriggerRecord(StackEntry record) {
            return new CounterDistributionAssignment(sourceCard, controllerId, effects, sourcePermanentId,
                    counterType, targetIds, assignments, total, nextTargetIndex, allowsPartialDistribution,
                    spellCast, stackEntryId, entryTargetIds, entryTargetGroupSizes,
                    record);
        }

        public CounterDistributionAssignment(Card sourceCard, UUID controllerId, List<CardEffect> effects,
                                              UUID sourcePermanentId, CounterType counterType,
                                              List<UUID> targetIds, Map<UUID, Integer> assignments, int total,
                                              int nextTargetIndex, boolean allowsPartialDistribution,
                                              PermanentChoiceContext.HandCastSpellTarget spellCast,
                                              UUID stackEntryId) {
            this(sourceCard, controllerId, effects, sourcePermanentId, counterType, targetIds, assignments,
                    total, nextTargetIndex, allowsPartialDistribution, spellCast, stackEntryId, null, null);
        }

        public CounterDistributionAssignment(Card sourceCard, UUID controllerId, List<CardEffect> effects,
                                              UUID sourcePermanentId, CounterType counterType,
                                              List<UUID> targetIds, Map<UUID, Integer> assignments, int total,
                                              int nextTargetIndex, boolean allowsPartialDistribution,
                                              PermanentChoiceContext.HandCastSpellTarget spellCast) {
            this(sourceCard, controllerId, effects, sourcePermanentId, counterType, targetIds, assignments,
                    total, nextTargetIndex, allowsPartialDistribution, spellCast, null);
        }

        public CounterDistributionAssignment(Card sourceCard, UUID controllerId, List<CardEffect> effects,
                                              UUID sourcePermanentId, CounterType counterType,
                                              List<UUID> targetIds, Map<UUID, Integer> assignments, int total,
                                              int nextTargetIndex, boolean allowsPartialDistribution) {
            this(sourceCard, controllerId, effects, sourcePermanentId, counterType, targetIds, assignments,
                    total, nextTargetIndex, allowsPartialDistribution, null);
        }

        public CounterDistributionAssignment(Card sourceCard, UUID controllerId, List<CardEffect> effects,
                                              UUID sourcePermanentId, CounterType counterType,
                                              List<UUID> targetIds, Map<UUID, Integer> assignments, int total,
                                              int nextTargetIndex) {
            this(sourceCard, controllerId, effects, sourcePermanentId, counterType, targetIds, assignments,
                    total, nextTargetIndex, false);
        }

        public CounterDistributionAssignment {
            effects = List.copyOf(effects);
            targetIds = List.copyOf(targetIds);
            assignments = Map.copyOf(new java.util.LinkedHashMap<>(assignments));
            entryTargetIds = entryTargetIds == null ? null : List.copyOf(entryTargetIds);
            entryTargetGroupSizes = entryTargetGroupSizes == null ? null : List.copyOf(entryTargetGroupSizes);
        }

        /**
         * The same prompt advanced to another target of the division, keeping the targets and target
         * group sizes of the whole ability.
         */
        public CounterDistributionAssignment withProgress(Map<UUID, Integer> newAssignments, int newNextTargetIndex) {
            return new CounterDistributionAssignment(sourceCard, controllerId, effects, sourcePermanentId,
                    counterType, targetIds, newAssignments, total, newNextTargetIndex, allowsPartialDistribution,
                    spellCast, stackEntryId, entryTargetIds, entryTargetGroupSizes, triggerRecord);
        }
    }

    /**
     * The first word of a text change (CR 612.1) on {@code targetId}; {@code sourceCardName} and
     * {@code sourcePermanentId} name the spell or ability making it, for the floating effect it becomes.
     */
    record TextChangeFromWord(UUID targetId, boolean untilEndOfTurn,
                             CardSubtype excludedReplacementCreatureType,
                             CardSubtype fixedReplacementCreatureType,
                             String sourceCardName, UUID sourcePermanentId) implements ChoiceContext {
    }

    /** The replacement word of a text change begun by a {@link TextChangeFromWord}, with its source. */
    record TextChangeToWord(UUID targetId, String fromWord, boolean isColor, boolean untilEndOfTurn,
                            boolean isCreatureType, CardSubtype excludedReplacementCreatureType,
                            String sourceCardName, UUID sourcePermanentId) implements ChoiceContext {

    }

    record ManaColorSpellChoice(UUID playerId, int amount, Set<CardSubtype> subtypes,
                                boolean anyColorCombination) implements ChoiceContext {
        public ManaColorSpellChoice {
            subtypes = Set.copyOf(subtypes);
        }

        public ManaColorSpellChoice(UUID playerId, int amount, Set<CardSubtype> subtypes) {
            this(playerId, amount, subtypes, false);
        }

        public static ManaColorSpellChoice anyColorCombination(UUID playerId, int amount,
                                                                Set<CardSubtype> subtypes) {
            return new ManaColorSpellChoice(playerId, amount, subtypes, true);
        }
    }

    record CommanderCounterManaColorChoice(UUID playerId, int amount, UUID recipientPlayerId) implements ChoiceContext {
        public CommanderCounterManaColorChoice(UUID playerId, int amount) {
            this(playerId, amount, null);
        }
        public CommanderCounterManaColorChoice withRecipientPlayerId(UUID recipientPlayerId) {
            return new CommanderCounterManaColorChoice(playerId, amount, recipientPlayerId);
        }
    }

    record SingleColorSubtypeSpellOrAbilityManaChoice(UUID playerId, int amount,
                                                       CardSubtype subtype, boolean fromCreature,
                                                       UUID sourcePermanentId, UUID recipientPlayerId,
                                                       boolean fromSnowSource, boolean fromCaveSource,
                                                       boolean fromDesertSource)
            implements ChoiceContext {

        public SingleColorSubtypeSpellOrAbilityManaChoice(UUID playerId, int amount,
                                                            CardSubtype subtype, boolean fromCreature) {
            this(playerId, amount, subtype, fromCreature, null, null, false, false, false);
        }

        public SingleColorSubtypeSpellOrAbilityManaChoice withSourcePermanentId(UUID sourcePermanentId) {
            return new SingleColorSubtypeSpellOrAbilityManaChoice(playerId, amount, subtype, fromCreature,
                    sourcePermanentId, recipientPlayerId, fromSnowSource, fromCaveSource, fromDesertSource);
        }

        public SingleColorSubtypeSpellOrAbilityManaChoice withRecipientPlayerId(UUID recipientPlayerId) {
            return new SingleColorSubtypeSpellOrAbilityManaChoice(playerId, amount, subtype, fromCreature,
                    sourcePermanentId, recipientPlayerId, fromSnowSource, fromCaveSource, fromDesertSource);
        }

        public SingleColorSubtypeSpellOrAbilityManaChoice withSnowSource(boolean fromSnowSource) {
            return new SingleColorSubtypeSpellOrAbilityManaChoice(playerId, amount, subtype, fromCreature,
                    sourcePermanentId, recipientPlayerId, fromSnowSource, fromCaveSource, fromDesertSource);
        }

        public SingleColorSubtypeSpellOrAbilityManaChoice withCaveSource(boolean fromCaveSource) {
            return new SingleColorSubtypeSpellOrAbilityManaChoice(playerId, amount, subtype, fromCreature,
                    sourcePermanentId, recipientPlayerId, fromSnowSource, fromCaveSource, fromDesertSource);
        }

        public SingleColorSubtypeSpellOrAbilityManaChoice withDesertSource(boolean fromDesertSource) {
            return new SingleColorSubtypeSpellOrAbilityManaChoice(playerId, amount, subtype, fromCreature,
                    sourcePermanentId, recipientPlayerId, fromSnowSource, fromCaveSource, fromDesertSource);
        }
    }

    record RestrictedManaColorChoice(UUID playerId, int amount, boolean fromCreature,
                                     List<ManaColor> fixedColorOptions,
                                     ManaRestriction restriction, boolean sameColor,
                                     boolean replacementsApplied) implements ChoiceContext {
        public RestrictedManaColorChoice(UUID playerId, int amount, boolean fromCreature,
                                         List<ManaColor> fixedColorOptions,
                                         ManaRestriction restriction, boolean sameColor) {
            this(playerId, amount, fromCreature, fixedColorOptions, restriction, sameColor, false);
        }
        public RestrictedManaColorChoice(UUID playerId, int amount, boolean fromCreature,
                                         List<ManaColor> fixedColorOptions,
                                         ManaRestriction restriction) {
            this(playerId, amount, fromCreature, fixedColorOptions, restriction, false);
        }
        public RestrictedManaColorChoice(UUID playerId, boolean fromCreature, int amount, List<ManaColor> fixedColorOptions, ManaRestriction restriction) {
            this(playerId, amount, fromCreature, fixedColorOptions, restriction, false);
        }

        public RestrictedManaColorChoice {
            fixedColorOptions = List.copyOf(fixedColorOptions);
        }

        /** The chosen color is the land's final mana; its replacement effects were already applied. */
        public RestrictedManaColorChoice withReplacementsApplied() {
            return new RestrictedManaColorChoice(playerId, amount, fromCreature, fixedColorOptions, restriction,
                    sameColor, true);
        }

    }

    record KickedSpellManaColorChoice(UUID playerId, int amount) implements ChoiceContext {}

    record PersistentManaColorChoice(UUID playerId, int amount) implements ChoiceContext {}
    record PersistentSpellOnlyManaColorChoice(UUID playerId, int amount, boolean anyColorCombination)
            implements ChoiceContext {}
    record TreasureManaColorChoice(UUID playerId, int amount) implements ChoiceContext {}
    record NonHumanCreatureCounterManaColorChoice(UUID playerId, boolean fromCreature, int amount)
            implements ChoiceContext {}
    record CreatureCounterManaColorChoice(UUID playerId, boolean fromCreature, int amount)
            implements ChoiceContext {}
    record ExiledSpellManaColorChoice(UUID playerId, boolean fromCreature, int amount)
            implements ChoiceContext {}
    record GraveyardManaColorChoice(UUID playerId, boolean fromCreature, int amount) implements ChoiceContext {}
    record OutsideStartingDeckSpellManaColorChoice(UUID playerId, boolean fromCreature, int amount,
                                                    boolean anyColorCombination) implements ChoiceContext {}
    record CommanderManaColorChoice(UUID playerId, boolean fromCreature, int amount,
                                    UUID recipientPlayerId) implements ChoiceContext {

        public CommanderManaColorChoice(UUID playerId, boolean fromCreature, int amount) {
            this(playerId, fromCreature, amount, null);
        }

        public CommanderManaColorChoice withRecipientPlayerId(UUID recipientPlayerId) {
            return new CommanderManaColorChoice(playerId, fromCreature, amount, recipientPlayerId);
        }
    }
    record CommanderIdentityManaColorChoice(UUID playerId, int amount,
                                            List<ManaColor> fixedColorOptions) implements ChoiceContext {
        public CommanderIdentityManaColorChoice {
            fixedColorOptions = List.copyOf(fixedColorOptions);
        }
    }
    /**
     * @param replacementsApplied the mana's type is final: replacement effects that change it were
     *                            already applied, so the chosen color is added as is
     */
    record SpellOnlyManaColorChoice(UUID playerId, boolean fromCreature, int amount,
                                    boolean anyColorCombination, UUID recipientPlayerId,
                                    boolean replacementsApplied)
            implements ChoiceContext {

        public SpellOnlyManaColorChoice(UUID playerId, boolean fromCreature, int amount,
                                        boolean anyColorCombination) {
            this(playerId, fromCreature, amount, anyColorCombination, null, false);
        }

        public SpellOnlyManaColorChoice(UUID playerId, boolean fromCreature, int amount,
                                        boolean anyColorCombination, UUID recipientPlayerId) {
            this(playerId, fromCreature, amount, anyColorCombination, recipientPlayerId, false);
        }

        public SpellOnlyManaColorChoice withRecipientPlayerId(UUID recipientPlayerId) {
            return new SpellOnlyManaColorChoice(playerId, fromCreature, amount,
                    anyColorCombination, recipientPlayerId, replacementsApplied);
        }

        public SpellOnlyManaColorChoice withReplacementsApplied() {
            return new SpellOnlyManaColorChoice(playerId, fromCreature, amount,
                    anyColorCombination, recipientPlayerId, true);
        }
    }

    record MulticoloredSpellManaColorChoice(UUID playerId, boolean fromCreature, int amount,
                                             boolean anyColorCombination, UUID recipientPlayerId,
                                             boolean fromSnowSource, boolean fromCaveSource,
                                             boolean fromDesertSource)
            implements ChoiceContext {

        public MulticoloredSpellManaColorChoice(UUID playerId, boolean fromCreature, int amount,
                                                boolean anyColorCombination) {
            this(playerId, fromCreature, amount, anyColorCombination, null, false, false, false);
        }

        public MulticoloredSpellManaColorChoice withRecipientPlayerId(UUID recipientPlayerId) {
            return new MulticoloredSpellManaColorChoice(playerId, fromCreature, amount,
                    anyColorCombination, recipientPlayerId, fromSnowSource, fromCaveSource, fromDesertSource);
        }

        public MulticoloredSpellManaColorChoice withSnowSource(boolean fromSnowSource) {
            return new MulticoloredSpellManaColorChoice(playerId, fromCreature, amount,
                    anyColorCombination, recipientPlayerId, fromSnowSource, fromCaveSource, fromDesertSource);
        }

        public MulticoloredSpellManaColorChoice withCaveSource(boolean fromCaveSource) {
            return new MulticoloredSpellManaColorChoice(playerId, fromCreature, amount,
                    anyColorCombination, recipientPlayerId, fromSnowSource, fromCaveSource, fromDesertSource);
        }

        public MulticoloredSpellManaColorChoice withDesertSource(boolean fromDesertSource) {
            return new MulticoloredSpellManaColorChoice(playerId, fromCreature, amount,
                    anyColorCombination, recipientPlayerId, fromSnowSource, fromCaveSource, fromDesertSource);
        }
    }

    record ChosenPlayerManaColorChoice(UUID playerId, UUID sourceControllerId, UUID recipientPlayerId,
                                       boolean fromCreature, int amount) implements ChoiceContext {}

    record EnchantedManaCostChoice(UUID playerId, List<List<ManaCost.ManaProductionOption>> choices,
                                   boolean fromCreature) implements ChoiceContext {
        public EnchantedManaCostChoice {
            choices = choices.stream().map(List::copyOf).toList();
        }
    }

    record ManaColorChoice(UUID playerId, boolean fromCreature, int amount, CardSubtype restrictedToCreatureSubtype,
                           boolean flashbackOnly, boolean instantSorceryOnly, boolean spellOrAbilitySubtype,
                           boolean creatureSourceSpellOrAbility,
                           List<ManaColor> fixedColorOptions, boolean creatureSpellOnly,
                           boolean artifactSpellOrAbilityOnly,
                           boolean grantsUncounterable, boolean manaValueAtLeastFour,
                           boolean creatureSpellOrAbilityOnly,
                           UUID sourcePermanentId,
                           Set<CardSubtype> restrictedToSpellOrAbilitySubtypes,
                           boolean abilityOnly,
                           UUID recipientPlayerId,
                           boolean grantsAdditionalPlusOneCounter,
                           boolean fromSnowSource,
                           boolean fromCaveSource,
                           boolean grantsRiot,
                           ManaRestriction.SubtypeOrPlaneswalkerSpells restrictedToSubtypeSpell,
                           boolean differentColors,
                           boolean planeswalkerSpellOnly,
                           boolean fromBasicLandSource,
                           boolean creatureSpellManaValueAtLeastFourOrXOnly, boolean fromTreasureSource,
                           boolean fromArtifactSource,
                           boolean tracksSourceForSpellCastTriggers,
                           boolean fromDesertSource,
                           boolean replacementsApplied) implements ChoiceContext {
        public ManaColorChoice(UUID playerId, boolean fromCreature, int amount, CardSubtype restrictedToCreatureSubtype,
                           boolean flashbackOnly, boolean instantSorceryOnly, boolean spellOrAbilitySubtype,
                           boolean creatureSourceSpellOrAbility,
                           List<ManaColor> fixedColorOptions, boolean creatureSpellOnly,
                           boolean artifactSpellOrAbilityOnly,
                           boolean grantsUncounterable, boolean manaValueAtLeastFour,
                           boolean creatureSpellOrAbilityOnly,
                           UUID sourcePermanentId,
                           Set<CardSubtype> restrictedToSpellOrAbilitySubtypes,
                           boolean abilityOnly,
                           UUID recipientPlayerId,
                           boolean grantsAdditionalPlusOneCounter,
                           boolean fromSnowSource,
                           boolean fromCaveSource,
                           boolean grantsRiot,
                           ManaRestriction.SubtypeOrPlaneswalkerSpells restrictedToSubtypeSpell,
                           boolean differentColors,
                           boolean planeswalkerSpellOnly,
                           boolean fromBasicLandSource,
                           boolean creatureSpellManaValueAtLeastFourOrXOnly, boolean fromTreasureSource,
                           boolean fromArtifactSource) {
            this(playerId, fromCreature, amount, restrictedToCreatureSubtype, flashbackOnly, instantSorceryOnly, spellOrAbilitySubtype, creatureSourceSpellOrAbility, fixedColorOptions, creatureSpellOnly, artifactSpellOrAbilityOnly, grantsUncounterable, manaValueAtLeastFour, creatureSpellOrAbilityOnly, sourcePermanentId, restrictedToSpellOrAbilitySubtypes, abilityOnly, recipientPlayerId, grantsAdditionalPlusOneCounter, fromSnowSource, fromCaveSource, grantsRiot, restrictedToSubtypeSpell, differentColors, planeswalkerSpellOnly, fromBasicLandSource, creatureSpellManaValueAtLeastFourOrXOnly, fromTreasureSource, fromArtifactSource, false, false, false);
        }

        public ManaColorChoice(UUID playerId, boolean fromCreature, int amount, CardSubtype restrictedToCreatureSubtype,
                           boolean flashbackOnly, boolean instantSorceryOnly, boolean spellOrAbilitySubtype,
                           boolean creatureSourceSpellOrAbility,
                           List<ManaColor> fixedColorOptions, boolean creatureSpellOnly,
                           boolean artifactSpellOrAbilityOnly,
                           boolean grantsUncounterable, boolean manaValueAtLeastFour,
                           boolean creatureSpellOrAbilityOnly,
                           UUID sourcePermanentId,
                           Set<CardSubtype> restrictedToSpellOrAbilitySubtypes,
                           boolean abilityOnly,
                           UUID recipientPlayerId,
                           boolean grantsAdditionalPlusOneCounter,
                           boolean fromSnowSource,
                           boolean fromCaveSource,
                           boolean grantsRiot,
                           ManaRestriction.SubtypeOrPlaneswalkerSpells restrictedToSubtypeSpell,
                           boolean differentColors,
                           boolean planeswalkerSpellOnly,
                           boolean fromBasicLandSource,
                           boolean creatureSpellManaValueAtLeastFourOrXOnly) {
            this(playerId, fromCreature, amount, restrictedToCreatureSubtype, flashbackOnly, instantSorceryOnly, spellOrAbilitySubtype, creatureSourceSpellOrAbility, fixedColorOptions, creatureSpellOnly, artifactSpellOrAbilityOnly, grantsUncounterable, manaValueAtLeastFour, creatureSpellOrAbilityOnly, sourcePermanentId, restrictedToSpellOrAbilitySubtypes, abilityOnly, recipientPlayerId, grantsAdditionalPlusOneCounter, fromSnowSource, fromCaveSource, grantsRiot, restrictedToSubtypeSpell, differentColors, planeswalkerSpellOnly, fromBasicLandSource, creatureSpellManaValueAtLeastFourOrXOnly, false, false);
        }

        public ManaColorChoice(UUID playerId, boolean fromCreature, int amount,
                               CardSubtype restrictedToCreatureSubtype, boolean flashbackOnly,
                               boolean instantSorceryOnly, boolean spellOrAbilitySubtype,
                               boolean creatureSourceSpellOrAbility, List<ManaColor> fixedColorOptions,
                               boolean creatureSpellOnly, boolean artifactSpellOrAbilityOnly,
                               boolean grantsUncounterable, boolean manaValueAtLeastFour,
                               boolean creatureSpellOrAbilityOnly, UUID sourcePermanentId,
                               Set<CardSubtype> restrictedToSpellOrAbilitySubtypes,
                               boolean abilityOnly, UUID recipientPlayerId,
                               boolean grantsAdditionalPlusOneCounter, boolean fromSnowSource,
                               boolean fromCaveSource, boolean grantsRiot,
                               ManaRestriction.SubtypeOrPlaneswalkerSpells restrictedToSubtypeSpell,
                               boolean differentColors, boolean planeswalkerSpellOnly) {
            this(playerId, fromCreature, amount, restrictedToCreatureSubtype, flashbackOnly,
                    instantSorceryOnly, spellOrAbilitySubtype, creatureSourceSpellOrAbility,
                    fixedColorOptions, creatureSpellOnly, artifactSpellOrAbilityOnly,
                    grantsUncounterable, manaValueAtLeastFour, creatureSpellOrAbilityOnly,
                    sourcePermanentId, restrictedToSpellOrAbilitySubtypes, abilityOnly,
                    recipientPlayerId, grantsAdditionalPlusOneCounter, fromSnowSource,
                    fromCaveSource, grantsRiot, restrictedToSubtypeSpell, differentColors,
                    planeswalkerSpellOnly, false, false, false, false);
        }

        public ManaColorChoice(UUID playerId, boolean fromCreature, int amount,
                               CardSubtype restrictedToCreatureSubtype, boolean flashbackOnly,
                               boolean instantSorceryOnly, boolean spellOrAbilitySubtype,
                               boolean creatureSourceSpellOrAbility, List<ManaColor> fixedColorOptions,
                               boolean creatureSpellOnly, boolean artifactSpellOrAbilityOnly,
                               boolean grantsUncounterable, boolean manaValueAtLeastFour,
                               boolean creatureSpellOrAbilityOnly, UUID sourcePermanentId,
                               Set<CardSubtype> restrictedToSpellOrAbilitySubtypes, boolean abilityOnly,
                               UUID recipientPlayerId, boolean grantsAdditionalPlusOneCounter,
                               boolean fromSnowSource, boolean grantsRiot) {
            this(playerId, fromCreature, amount, restrictedToCreatureSubtype, flashbackOnly,
                    instantSorceryOnly, spellOrAbilitySubtype, creatureSourceSpellOrAbility,
                    fixedColorOptions, creatureSpellOnly, artifactSpellOrAbilityOnly,
                    grantsUncounterable, manaValueAtLeastFour, creatureSpellOrAbilityOnly,
                     sourcePermanentId, restrictedToSpellOrAbilitySubtypes, abilityOnly,
                     recipientPlayerId, grantsAdditionalPlusOneCounter, fromSnowSource, false, grantsRiot,
                     null, false, false);
         }

        public ManaColorChoice(UUID playerId, boolean fromCreature, int amount,
                               CardSubtype restrictedToCreatureSubtype, boolean flashbackOnly,
                               boolean instantSorceryOnly, boolean spellOrAbilitySubtype,
                               boolean creatureSourceSpellOrAbility, List<ManaColor> fixedColorOptions,
                               boolean creatureSpellOnly, boolean artifactSpellOrAbilityOnly,
                               boolean grantsUncounterable, boolean manaValueAtLeastFour,
                               boolean creatureSpellOrAbilityOnly, UUID sourcePermanentId,
                               Set<CardSubtype> restrictedToSpellOrAbilitySubtypes, boolean abilityOnly,
                               UUID recipientPlayerId, boolean grantsAdditionalPlusOneCounter,
                               boolean fromSnowSource) {
            this(playerId, fromCreature, amount, restrictedToCreatureSubtype, flashbackOnly,
                    instantSorceryOnly, spellOrAbilitySubtype, creatureSourceSpellOrAbility,
                    fixedColorOptions, creatureSpellOnly, artifactSpellOrAbilityOnly,
                    grantsUncounterable, manaValueAtLeastFour, creatureSpellOrAbilityOnly,
                    sourcePermanentId, restrictedToSpellOrAbilitySubtypes, abilityOnly,
                    recipientPlayerId, grantsAdditionalPlusOneCounter, fromSnowSource,
                    false, false, null, false, false);
        }

        public ManaColorChoice(UUID playerId, boolean fromCreature, int amount,
                               CardSubtype restrictedToCreatureSubtype, boolean flashbackOnly,
                               boolean instantSorceryOnly, boolean spellOrAbilitySubtype,
                               boolean creatureSourceSpellOrAbility, List<ManaColor> fixedColorOptions,
                               boolean creatureSpellOnly, boolean artifactSpellOrAbilityOnly,
                               boolean grantsUncounterable, boolean manaValueAtLeastFour,
                               boolean creatureSpellOrAbilityOnly, UUID sourcePermanentId,
                               Set<CardSubtype> restrictedToSpellOrAbilitySubtypes,
                               boolean abilityOnly, UUID recipientPlayerId,
                               boolean grantsAdditionalPlusOneCounter) {
            this(playerId, fromCreature, amount, restrictedToCreatureSubtype, flashbackOnly,
                    instantSorceryOnly, spellOrAbilitySubtype, creatureSourceSpellOrAbility,
                    fixedColorOptions, creatureSpellOnly, artifactSpellOrAbilityOnly,
                    grantsUncounterable, manaValueAtLeastFour, creatureSpellOrAbilityOnly,
                    sourcePermanentId, restrictedToSpellOrAbilitySubtypes, abilityOnly,
                    recipientPlayerId, grantsAdditionalPlusOneCounter, false,
                    false, false, null, false, false);
        }

        /**
         * Marks the mana's type as final: replacement effects that change it, such as "colored mana
         * becomes white", were already applied (CR 616.1), so the chosen color is added as is.
         */
        public ManaColorChoice withReplacementsApplied() {
            return new ManaColorChoice(playerId, fromCreature, amount, restrictedToCreatureSubtype,
                    flashbackOnly, instantSorceryOnly, spellOrAbilitySubtype,
                    creatureSourceSpellOrAbility, fixedColorOptions, creatureSpellOnly,
                    artifactSpellOrAbilityOnly, grantsUncounterable, manaValueAtLeastFour,
                    creatureSpellOrAbilityOnly, sourcePermanentId, restrictedToSpellOrAbilitySubtypes,
                    abilityOnly, recipientPlayerId, grantsAdditionalPlusOneCounter, fromSnowSource,
                    fromCaveSource, grantsRiot, restrictedToSubtypeSpell,
                    differentColors, planeswalkerSpellOnly, fromBasicLandSource,
                    creatureSpellManaValueAtLeastFourOrXOnly, fromTreasureSource, fromArtifactSource,
                    tracksSourceForSpellCastTriggers, fromDesertSource, true);
        }

        public ManaColorChoice withAmount(int amount) {
            return new ManaColorChoice(playerId, fromCreature, amount, restrictedToCreatureSubtype,
                    flashbackOnly, instantSorceryOnly, spellOrAbilitySubtype,
                    creatureSourceSpellOrAbility, fixedColorOptions, creatureSpellOnly,
                    artifactSpellOrAbilityOnly, grantsUncounterable, manaValueAtLeastFour,
                    creatureSpellOrAbilityOnly, sourcePermanentId, restrictedToSpellOrAbilitySubtypes,
                    abilityOnly, recipientPlayerId, grantsAdditionalPlusOneCounter, fromSnowSource,
                    fromCaveSource, grantsRiot, restrictedToSubtypeSpell,
                    differentColors, planeswalkerSpellOnly, fromBasicLandSource,
                    creatureSpellManaValueAtLeastFourOrXOnly, fromTreasureSource, fromArtifactSource,
                    tracksSourceForSpellCastTriggers, fromDesertSource, replacementsApplied);
        }

        public ManaColorChoice withSnowSource(boolean fromSnowSource) {
            return new ManaColorChoice(playerId, fromCreature, amount, restrictedToCreatureSubtype,
                    flashbackOnly, instantSorceryOnly, spellOrAbilitySubtype,
                    creatureSourceSpellOrAbility, fixedColorOptions, creatureSpellOnly,
                    artifactSpellOrAbilityOnly, grantsUncounterable, manaValueAtLeastFour,
                    creatureSpellOrAbilityOnly, sourcePermanentId, restrictedToSpellOrAbilitySubtypes,
                    abilityOnly, recipientPlayerId, grantsAdditionalPlusOneCounter, fromSnowSource,
                    fromCaveSource, grantsRiot, restrictedToSubtypeSpell,
                    differentColors, planeswalkerSpellOnly, fromBasicLandSource,
                    creatureSpellManaValueAtLeastFourOrXOnly, fromTreasureSource, fromArtifactSource, tracksSourceForSpellCastTriggers, fromDesertSource, replacementsApplied);
        }

        public ManaColorChoice withTreasureSource(boolean fromTreasureSource) {
            return new ManaColorChoice(playerId, fromCreature, amount, restrictedToCreatureSubtype,
                    flashbackOnly, instantSorceryOnly, spellOrAbilitySubtype,
                    creatureSourceSpellOrAbility, fixedColorOptions, creatureSpellOnly,
                    artifactSpellOrAbilityOnly, grantsUncounterable, manaValueAtLeastFour,
                    creatureSpellOrAbilityOnly, sourcePermanentId, restrictedToSpellOrAbilitySubtypes,
                    abilityOnly, recipientPlayerId, grantsAdditionalPlusOneCounter, fromSnowSource,
                    fromCaveSource, grantsRiot, restrictedToSubtypeSpell,
                    differentColors, planeswalkerSpellOnly, fromBasicLandSource,
                    creatureSpellManaValueAtLeastFourOrXOnly, fromTreasureSource, fromArtifactSource, tracksSourceForSpellCastTriggers, fromDesertSource, replacementsApplied);
        }

        public ManaColorChoice withArtifactSource(boolean fromArtifactSource) {
            return new ManaColorChoice(playerId, fromCreature, amount, restrictedToCreatureSubtype,
                    flashbackOnly, instantSorceryOnly, spellOrAbilitySubtype,
                    creatureSourceSpellOrAbility, fixedColorOptions, creatureSpellOnly,
                    artifactSpellOrAbilityOnly, grantsUncounterable, manaValueAtLeastFour,
                    creatureSpellOrAbilityOnly, sourcePermanentId, restrictedToSpellOrAbilitySubtypes,
                    abilityOnly, recipientPlayerId, grantsAdditionalPlusOneCounter, fromSnowSource,
                    fromCaveSource, grantsRiot, restrictedToSubtypeSpell,
                    differentColors, planeswalkerSpellOnly, fromBasicLandSource,
                    creatureSpellManaValueAtLeastFourOrXOnly, fromTreasureSource, fromArtifactSource, tracksSourceForSpellCastTriggers, fromDesertSource, replacementsApplied);
        }

        public ManaColorChoice withCaveSource(boolean fromCaveSource) {
            return new ManaColorChoice(playerId, fromCreature, amount, restrictedToCreatureSubtype,
                    flashbackOnly, instantSorceryOnly, spellOrAbilitySubtype,
                    creatureSourceSpellOrAbility, fixedColorOptions, creatureSpellOnly,
                    artifactSpellOrAbilityOnly, grantsUncounterable, manaValueAtLeastFour,
                    creatureSpellOrAbilityOnly, sourcePermanentId, restrictedToSpellOrAbilitySubtypes,
                    abilityOnly, recipientPlayerId, grantsAdditionalPlusOneCounter, fromSnowSource,
                    fromCaveSource, grantsRiot, restrictedToSubtypeSpell,
                    differentColors, planeswalkerSpellOnly, fromBasicLandSource,
                    creatureSpellManaValueAtLeastFourOrXOnly, fromTreasureSource, fromArtifactSource, tracksSourceForSpellCastTriggers, fromDesertSource, replacementsApplied);
        }

        public ManaColorChoice withDesertSource(boolean fromDesertSource) {
            return new ManaColorChoice(playerId, fromCreature, amount, restrictedToCreatureSubtype,
                    flashbackOnly, instantSorceryOnly, spellOrAbilitySubtype,
                    creatureSourceSpellOrAbility, fixedColorOptions, creatureSpellOnly,
                    artifactSpellOrAbilityOnly, grantsUncounterable, manaValueAtLeastFour,
                    creatureSpellOrAbilityOnly, sourcePermanentId, restrictedToSpellOrAbilitySubtypes,
                    abilityOnly, recipientPlayerId, grantsAdditionalPlusOneCounter, fromSnowSource,
                    fromCaveSource, grantsRiot, restrictedToSubtypeSpell,
                    differentColors, planeswalkerSpellOnly, fromBasicLandSource,
                    creatureSpellManaValueAtLeastFourOrXOnly, fromTreasureSource, fromArtifactSource,
                    tracksSourceForSpellCastTriggers, fromDesertSource, replacementsApplied);
        }

        public ManaColorChoice(UUID playerId, boolean fromCreature, int amount, CardSubtype restrictedToCreatureSubtype,
                               boolean flashbackOnly, boolean instantSorceryOnly, boolean spellOrAbilitySubtype,
                               List<ManaColor> fixedColorOptions, boolean creatureSpellOnly,
                               boolean artifactSpellOrAbilityOnly, boolean grantsUncounterable,
                               boolean manaValueAtLeastFour, UUID sourcePermanentId,
                               Set<CardSubtype> restrictedToSpellOrAbilitySubtypes, boolean abilityOnly) {
            this(playerId, fromCreature, amount, restrictedToCreatureSubtype, flashbackOnly, instantSorceryOnly,
                    spellOrAbilitySubtype, false, fixedColorOptions, creatureSpellOnly, artifactSpellOrAbilityOnly,
                    grantsUncounterable, manaValueAtLeastFour, false, sourcePermanentId,
                    restrictedToSpellOrAbilitySubtypes, abilityOnly, null, false);
        }

        public ManaColorChoice(UUID playerId, boolean fromCreature, int amount, CardSubtype restrictedToCreatureSubtype,
                               boolean flashbackOnly, boolean instantSorceryOnly, boolean spellOrAbilitySubtype,
                               List<ManaColor> fixedColorOptions, boolean creatureSpellOnly,
                               boolean artifactSpellOrAbilityOnly, boolean grantsUncounterable,
                               boolean manaValueAtLeastFour, UUID sourcePermanentId,
                               Set<CardSubtype> restrictedToSpellOrAbilitySubtypes) {
            this(playerId, fromCreature, amount, restrictedToCreatureSubtype, flashbackOnly, instantSorceryOnly,
                    spellOrAbilitySubtype, false, fixedColorOptions, creatureSpellOnly, artifactSpellOrAbilityOnly,
                    grantsUncounterable, manaValueAtLeastFour, false, sourcePermanentId,
                    restrictedToSpellOrAbilitySubtypes, false, null, false);
        }

        public ManaColorChoice(UUID playerId, boolean fromCreature, int amount,
                               CardSubtype restrictedToCreatureSubtype, boolean flashbackOnly,
                               boolean instantSorceryOnly, boolean spellOrAbilitySubtype,
                               boolean creatureSourceSpellOrAbility, List<ManaColor> fixedColorOptions,
                               boolean creatureSpellOnly, boolean artifactSpellOrAbilityOnly,
                               boolean grantsUncounterable, boolean manaValueAtLeastFour,
                               boolean creatureSpellOrAbilityOnly, UUID sourcePermanentId,
                               Set<CardSubtype> restrictedToSpellOrAbilitySubtypes,
                               boolean grantsAdditionalPlusOneCounter) {
            this(playerId, fromCreature, amount, restrictedToCreatureSubtype, flashbackOnly,
                    instantSorceryOnly, spellOrAbilitySubtype, creatureSourceSpellOrAbility,
                    fixedColorOptions, creatureSpellOnly, artifactSpellOrAbilityOnly,
                    grantsUncounterable, manaValueAtLeastFour, creatureSpellOrAbilityOnly,
                    sourcePermanentId, restrictedToSpellOrAbilitySubtypes, false, null,
                    grantsAdditionalPlusOneCounter);
        }

        public ManaColorChoice(UUID playerId, boolean fromCreature, int amount,
                               CardSubtype restrictedToCreatureSubtype, boolean flashbackOnly,
                               boolean instantSorceryOnly, boolean spellOrAbilitySubtype,
                               boolean creatureSourceSpellOrAbility, List<ManaColor> fixedColorOptions,
                               boolean creatureSpellOnly, boolean artifactSpellOrAbilityOnly,
                               boolean grantsUncounterable, boolean manaValueAtLeastFour,
                               boolean creatureSpellOrAbilityOnly, UUID sourcePermanentId,
                               Set<CardSubtype> restrictedToSpellOrAbilitySubtypes,
                               boolean abilityOnly, UUID recipientPlayerId) {
            this(playerId, fromCreature, amount, restrictedToCreatureSubtype, flashbackOnly,
                    instantSorceryOnly, spellOrAbilitySubtype, creatureSourceSpellOrAbility,
                    fixedColorOptions, creatureSpellOnly, artifactSpellOrAbilityOnly,
                    grantsUncounterable, manaValueAtLeastFour, creatureSpellOrAbilityOnly,
                    sourcePermanentId, restrictedToSpellOrAbilitySubtypes, abilityOnly,
                    recipientPlayerId, false);
        }

        public ManaColorChoice(UUID playerId, boolean fromCreature, int amount, CardSubtype restrictedToCreatureSubtype,
                               boolean flashbackOnly, boolean instantSorceryOnly, boolean spellOrAbilitySubtype,
                               List<ManaColor> fixedColorOptions, boolean creatureSpellOnly,
                               boolean artifactSpellOrAbilityOnly, boolean grantsUncounterable,
                               boolean manaValueAtLeastFour, boolean creatureSpellOrAbilityOnly,
                               UUID sourcePermanentId) {
            this(playerId, fromCreature, amount, restrictedToCreatureSubtype, flashbackOnly, instantSorceryOnly,
                    spellOrAbilitySubtype, false, fixedColorOptions, creatureSpellOnly,
                    artifactSpellOrAbilityOnly, grantsUncounterable, manaValueAtLeastFour,
                    creatureSpellOrAbilityOnly, sourcePermanentId, null, false);
        }

        public ManaColorChoice(UUID playerId, boolean fromCreature, int amount, CardSubtype restrictedToCreatureSubtype,
                               boolean flashbackOnly, boolean instantSorceryOnly, boolean spellOrAbilitySubtype,
                               List<ManaColor> fixedColorOptions, boolean creatureSpellOnly) {
            this(playerId, fromCreature, amount, restrictedToCreatureSubtype, flashbackOnly, instantSorceryOnly,
                    spellOrAbilitySubtype, false, fixedColorOptions, creatureSpellOnly,
                    false, false, false, false, null, null, false);
        }

        public ManaColorChoice(UUID playerId, boolean fromCreature, int amount, CardSubtype restrictedToCreatureSubtype,
                               boolean flashbackOnly, boolean instantSorceryOnly, boolean spellOrAbilitySubtype) {
            this(playerId, fromCreature, amount, restrictedToCreatureSubtype, flashbackOnly, instantSorceryOnly,
                    spellOrAbilitySubtype, false, null, false, false, false, false, false, null, null, false);
        }

        public ManaColorChoice withSourcePermanentId(UUID sourcePermanentId) {
            return new ManaColorChoice(playerId, fromCreature, amount, restrictedToCreatureSubtype,
                    flashbackOnly, instantSorceryOnly, spellOrAbilitySubtype, creatureSourceSpellOrAbility,
                    fixedColorOptions,
                    creatureSpellOnly, artifactSpellOrAbilityOnly, grantsUncounterable,
                    manaValueAtLeastFour, creatureSpellOrAbilityOnly, sourcePermanentId,
                    restrictedToSpellOrAbilitySubtypes, abilityOnly, recipientPlayerId,
                    grantsAdditionalPlusOneCounter, fromSnowSource, fromCaveSource, grantsRiot,
                    restrictedToSubtypeSpell, differentColors, planeswalkerSpellOnly,
                    fromBasicLandSource, creatureSpellManaValueAtLeastFourOrXOnly, fromTreasureSource, fromArtifactSource, tracksSourceForSpellCastTriggers, fromDesertSource, replacementsApplied);
        }

        public ManaColorChoice withSourceTracking() {
            return new ManaColorChoice(playerId, fromCreature, amount, restrictedToCreatureSubtype,
                    flashbackOnly, instantSorceryOnly, spellOrAbilitySubtype, creatureSourceSpellOrAbility,
                    fixedColorOptions, creatureSpellOnly, artifactSpellOrAbilityOnly, grantsUncounterable,
                    manaValueAtLeastFour, creatureSpellOrAbilityOnly, sourcePermanentId,
                    restrictedToSpellOrAbilitySubtypes, abilityOnly, recipientPlayerId,
                    grantsAdditionalPlusOneCounter, fromSnowSource, fromCaveSource, grantsRiot,
                    restrictedToSubtypeSpell, differentColors, planeswalkerSpellOnly, fromBasicLandSource,
                    creatureSpellManaValueAtLeastFourOrXOnly, fromTreasureSource, fromArtifactSource, true, fromDesertSource, replacementsApplied);
        }

        public ManaColorChoice withAdditionalPlusOneCounter() {
            return new ManaColorChoice(playerId, fromCreature, amount, restrictedToCreatureSubtype,
                    flashbackOnly, instantSorceryOnly, spellOrAbilitySubtype, creatureSourceSpellOrAbility,
                    fixedColorOptions, creatureSpellOnly, artifactSpellOrAbilityOnly, grantsUncounterable,
                    manaValueAtLeastFour, creatureSpellOrAbilityOnly, sourcePermanentId,
                    restrictedToSpellOrAbilitySubtypes, abilityOnly, recipientPlayerId, true,
                    fromSnowSource, fromCaveSource, grantsRiot, restrictedToSubtypeSpell,
                    differentColors, planeswalkerSpellOnly, fromBasicLandSource,
                    creatureSpellManaValueAtLeastFourOrXOnly, fromTreasureSource, fromArtifactSource, tracksSourceForSpellCastTriggers, fromDesertSource, replacementsApplied);
        }

        public ManaColorChoice withRiot() {
            return new ManaColorChoice(playerId, fromCreature, amount, restrictedToCreatureSubtype,
                    flashbackOnly, instantSorceryOnly, spellOrAbilitySubtype, creatureSourceSpellOrAbility,
                    fixedColorOptions, creatureSpellOnly, artifactSpellOrAbilityOnly, grantsUncounterable,
                    manaValueAtLeastFour, creatureSpellOrAbilityOnly, sourcePermanentId,
                    restrictedToSpellOrAbilitySubtypes, abilityOnly, recipientPlayerId,
                    grantsAdditionalPlusOneCounter, fromSnowSource, fromCaveSource, true,
                    restrictedToSubtypeSpell, differentColors, planeswalkerSpellOnly,
                    fromBasicLandSource, creatureSpellManaValueAtLeastFourOrXOnly, fromTreasureSource, fromArtifactSource, tracksSourceForSpellCastTriggers, fromDesertSource, replacementsApplied);
        }

        public ManaColorChoice withRecipientPlayerId(UUID recipientPlayerId) {
            return new ManaColorChoice(playerId, fromCreature, amount, restrictedToCreatureSubtype,
                    flashbackOnly, instantSorceryOnly, spellOrAbilitySubtype, creatureSourceSpellOrAbility,
                    fixedColorOptions,
                    creatureSpellOnly, artifactSpellOrAbilityOnly, grantsUncounterable,
                    manaValueAtLeastFour, creatureSpellOrAbilityOnly, sourcePermanentId,
                    restrictedToSpellOrAbilitySubtypes, abilityOnly, recipientPlayerId,
                    grantsAdditionalPlusOneCounter, fromSnowSource, fromCaveSource, grantsRiot,
                    restrictedToSubtypeSpell, differentColors, planeswalkerSpellOnly,
                    fromBasicLandSource, creatureSpellManaValueAtLeastFourOrXOnly, fromTreasureSource, fromArtifactSource, tracksSourceForSpellCastTriggers, fromDesertSource, replacementsApplied);
        }

        public ManaColorChoice withPlaneswalkerSpellOnly() {
            return new ManaColorChoice(playerId, fromCreature, amount, restrictedToCreatureSubtype,
                    flashbackOnly, instantSorceryOnly, spellOrAbilitySubtype, creatureSourceSpellOrAbility,
                    fixedColorOptions, creatureSpellOnly, artifactSpellOrAbilityOnly, grantsUncounterable,
                    manaValueAtLeastFour, creatureSpellOrAbilityOnly, sourcePermanentId,
                    restrictedToSpellOrAbilitySubtypes, abilityOnly, recipientPlayerId,
                    grantsAdditionalPlusOneCounter, fromSnowSource, fromCaveSource, grantsRiot,
                    restrictedToSubtypeSpell, differentColors, true, fromBasicLandSource,
                    creatureSpellManaValueAtLeastFourOrXOnly, fromTreasureSource, fromArtifactSource, tracksSourceForSpellCastTriggers, fromDesertSource, replacementsApplied);
        }

        public ManaColorChoice withBasicLandSource(boolean fromBasicLandSource) {
            return new ManaColorChoice(playerId, fromCreature, amount, restrictedToCreatureSubtype,
                    flashbackOnly, instantSorceryOnly, spellOrAbilitySubtype, creatureSourceSpellOrAbility,
                    fixedColorOptions, creatureSpellOnly, artifactSpellOrAbilityOnly, grantsUncounterable,
                    manaValueAtLeastFour, creatureSpellOrAbilityOnly, sourcePermanentId,
                    restrictedToSpellOrAbilitySubtypes, abilityOnly, recipientPlayerId,
                    grantsAdditionalPlusOneCounter, fromSnowSource, fromCaveSource, grantsRiot,
                    restrictedToSubtypeSpell, differentColors, planeswalkerSpellOnly,
                    fromBasicLandSource, creatureSpellManaValueAtLeastFourOrXOnly, fromTreasureSource, fromArtifactSource, tracksSourceForSpellCastTriggers, fromDesertSource, replacementsApplied);
        }

        public ManaColorChoice(UUID playerId, boolean fromCreature) {
            this(playerId, fromCreature, 1, null, false, false, false);
        }

        public ManaColorChoice(UUID playerId, boolean fromCreature, int amount) {
            this(playerId, fromCreature, amount, null, false, false, false);
        }

        public ManaColorChoice(UUID playerId, boolean fromCreature, int amount, CardSubtype restrictedToCreatureSubtype) {
            this(playerId, fromCreature, amount, restrictedToCreatureSubtype, false, false, false);
        }

        public ManaColorChoice(UUID playerId, boolean fromCreature, int amount, CardSubtype restrictedToCreatureSubtype, boolean flashbackOnly) {
            this(playerId, fromCreature, amount, restrictedToCreatureSubtype, flashbackOnly, false, false);
        }

        public ManaColorChoice(UUID playerId, boolean fromCreature, int amount, CardSubtype restrictedToCreatureSubtype, boolean flashbackOnly, boolean instantSorceryOnly) {
            this(playerId, fromCreature, amount, restrictedToCreatureSubtype, flashbackOnly, instantSorceryOnly, false);
        }

        /** "Add N mana of any one color, spendable only to cast instant/sorcery spells" (e.g. Resonating Lute). */
        public static ManaColorChoice instantSorceryOnly(UUID playerId, int amount) {
            return new ManaColorChoice(playerId, false, amount, null, false, true, false);
        }

        /**
         * "Add N mana in any combination of colors, spendable only to cast spells of {@code subtype}
         * or activate abilities of permanents of that subtype" (e.g. Smokebraider). Each mana's color
         * is chosen individually (any combination).
         */
        public static ManaColorChoice subtypeSpellOrAbility(UUID playerId, int amount, CardSubtype subtype) {
            return new ManaColorChoice(playerId, false, amount, subtype, false, false, true);
        }

        public static ManaColorChoice subtypeSpellOrAbility(UUID playerId, int amount, Set<CardSubtype> subtypes) {
            return new ManaColorChoice(playerId, false, amount, null, false, false, true,
                    false, null, false, false, false, false, false, null, subtypes, false);
        }

        /** "Add one mana of any color" restricted to the four party creature types. */
        public static ManaColorChoice partySpellOrAbility(UUID playerId, int amount) {
            return new ManaColorChoice(playerId, false, amount, null, false, false, true,
                    false, null, false, false, false, false, false, null,
                    Set.of(CardSubtype.CLERIC, CardSubtype.ROGUE, CardSubtype.WARRIOR, CardSubtype.WIZARD), false);
        }

        /**
         * "Add N mana of any color, spendable only to cast creature spells of the chosen type or
         * activate abilities of creature sources of the chosen type" (Secluded Courtyard).
         */
        public static ManaColorChoice creatureSourceSpellOrAbility(UUID playerId, int amount,
                                                                     CardSubtype subtype) {
            return new ManaColorChoice(playerId, false, amount, subtype, false, false, false,
                    true, null, false, false, false, false, false, null, null, false);
        }

        /**
         * "Add N mana, each chosen individually from a fixed list of colors" (filter lands such as
         * Fire-Lit Thicket's "Add {R}{R}, {R}{G}, or {G}{G}"). Each mana's color is picked separately
         * from {@code colors}, re-prompting until all {@code amount} have been chosen.
         */
        public static ManaColorChoice fixedColorCombination(UUID playerId, boolean fromCreature, int amount, List<ManaColor> colors) {
            return new ManaColorChoice(playerId, fromCreature, amount, null, false, false, false, colors, false);
        }

        /** "Add N mana in any combination of colors", spendable only to cast creature spells. */
        public static ManaColorChoice creatureSpellOnlyColorCombination(UUID playerId, boolean fromCreature,
                                                                         int amount, List<ManaColor> colors) {
            return new ManaColorChoice(
                    playerId, fromCreature, amount, null, false, false, false, false, colors,
                    true, false, false, false, false, null, null, false, null, false,
                    false, false, false, null, false, false);
        }

        public static ManaColorChoice riotColorCombination(UUID playerId, boolean fromCreature,
                                                            int amount, List<ManaColor> colors) {
            return fixedColorCombination(playerId, fromCreature, amount, colors).withRiot();
        }

        /** "Add N mana of different colors." Each subsequent pick excludes previous picks. */
        public static ManaColorChoice differentColors(UUID playerId, boolean fromCreature, int amount,
                                                       List<ManaColor> colors) {
            return new ManaColorChoice(playerId, fromCreature, amount, null, false, false, false,
                    false, colors, false, false, false, false, false, null, null, false, null,
                    false, false, false, false, null, true, false);
        }

        /** "Add N mana of different colors, spendable only to cast planeswalker spells." */
        public static ManaColorChoice planeswalkerSpellOnly(UUID playerId, int amount) {
            return new ManaColorChoice(playerId, false, amount).withPlaneswalkerSpellOnly();
        }

        /**
         * "Add N mana of any one color, spendable only to cast a creature spell of any type"
         * (Ancient Ziggurat). The color is chosen at activation; the mana routes to the pool's
         * creature-spell-only bucket.
         */
        public static ManaColorChoice creatureSpellOnly(UUID playerId, boolean fromCreature, int amount) {
            return new ManaColorChoice(playerId, fromCreature, amount, null, false, false, false, null, true);
        }

        /** "Add N mana of any one color, spendable only to cast creature spells or activate abilities of creature sources" (Gwenna, Eyes of Gaea). */
        public static ManaColorChoice creatureSpellOrAbilityOnly(UUID playerId, int amount) {
            return creatureSpellOrAbilityOnly(playerId, false, amount);
        }

        public static ManaColorChoice creatureSpellOrAbilityOnly(UUID playerId, boolean fromCreature, int amount) {
            return new ManaColorChoice(
                    playerId, fromCreature, amount, null, false, false, false, false, null,
                    false, false, false, false, true, null, null, false, null);
        }

        /** "Add one mana of any of this creature's colors, spendable only to activate creature abilities." */
        public static ManaColorChoice creatureAbilityOnly(UUID playerId, boolean fromCreature, int amount,
                                                          List<ManaColor> colors) {
            return new ManaColorChoice(
                    playerId, fromCreature, amount, null, false, false, false, false, colors,
                    false, false, false, false, false, null, null, true, null);
        }

        /** "Add N mana of any one color, spendable only to activate abilities." */
        public static ManaColorChoice abilityOnly(UUID playerId, int amount) {
            return new ManaColorChoice(playerId, false, amount, null, false, false, false, false,
                    null, false, false, false, false, false, null, null, true, null);
        }

        /** "Add N mana of any one color, spendable only to cast artifact spells or activate abilities of artifacts". */
        public static ManaColorChoice artifactSpellOrAbilityOnly(UUID playerId, int amount) {
            return new ManaColorChoice(
                    playerId, false, amount, null, false, false, false, false, null,
                    false, true, false, false, false, null, null, false);
        }

        /**
         * "Add one mana of any color, spendable only to cast a creature spell of the chosen type, and
         * that spell can't be countered" (Cavern of Souls). The mana routes to the pool's
         * subtype-creature bucket and is additionally marked as uncounterable-granting.
         */
        public static ManaColorChoice chosenSubtypeCreatureUncounterable(UUID playerId, int amount, CardSubtype subtype) {
            return new ManaColorChoice(
                    playerId, false, amount, subtype, false, false, false, false, null,
                    false, false, true, false, false, null, null, false);
        }

        /** "Add N mana of any one color, spendable only to cast spells with mana value 4 or greater." */
        public static ManaColorChoice manaValueAtLeastFour(UUID playerId, int amount) {
            return new ManaColorChoice(
                    playerId, false, amount, null, false, false, false, false, null,
                    false, false, false, true, false, null, null, false);
        }

        public static ManaColorChoice creatureSpellManaValueAtLeastFourOrXOnly(UUID playerId, int amount) {
            return new ManaColorChoice(
                    playerId, false, amount, null, false, false, false, false, null,
                    false, false, false, false, false, null, null, false, null, false,
                    false, false, false, null, false, false, false, true, false, false);
        }
    }

    record DifferentColorManaChoice(UUID playerId, int amount, ManaSpendRestriction restriction,
                                    ManaColor firstColor) implements ChoiceContext {}

    record CreatureAbilityManaColorChoice(UUID playerId, int amount, List<ManaColor> fixedColorOptions,
                                           UUID recipientPlayerId) implements ChoiceContext {
        public CreatureAbilityManaColorChoice(UUID playerId, int amount, List<ManaColor> fixedColorOptions) {
            this(playerId, amount, fixedColorOptions, null);
        }

        public CreatureAbilityManaColorChoice withRecipientPlayerId(UUID recipientPlayerId) {
            return new CreatureAbilityManaColorChoice(playerId, amount, fixedColorOptions, recipientPlayerId);
        }
    }

    /** A mana ability that adds mana equal to the chosen color's devotion. */
    record DevotionManaColorChoice(UUID playerId, UUID sourcePermanentId, boolean fromCreature,
                                   int manaMultiplier, boolean sourcePlanar) implements ChoiceContext {
        public DevotionManaColorChoice(UUID playerId, UUID sourcePermanentId, boolean fromCreature,
                                       int manaMultiplier) {
            this(playerId, sourcePermanentId, fromCreature, manaMultiplier, false);
        }
    }

    /**
     * The affected player picks which of several competing exile-instead-of-draw replacement effects
     * applies to one draw (CR 616.1); keys are the option keys (their positions), values the source permanents.
     */
    record DrawReplacementSourceChoice(UUID playerId, java.util.Map<String, UUID> sourcePermanentIds)
            implements ChoiceContext {
        public DrawReplacementSourceChoice {
            sourcePermanentIds = java.util.Collections.unmodifiableMap(new java.util.LinkedHashMap<>(sourcePermanentIds));
        }
    }
    /**
     * The player who would draw a card chooses which of the opponents' "instead" replacements of an extra draw
     * (Notion Thief's draw, Hullbreacher's Treasure) applies to it (CR 616.1; Notion Thief's ruling).
     * {@code originalDrawerId} is the player whose draw it first was, {@code appliedCardIds} the sources already
     * applied to it (CR 614.5); keys are the option keys (their positions), values the source permanents.
     */
    record ExtraDrawRedirectChoice(UUID playerId, UUID originalDrawerId, java.util.Set<UUID> appliedCardIds,
                                   java.util.Map<String, UUID> sourcePermanentIds) implements ChoiceContext {
        public ExtraDrawRedirectChoice {
            appliedCardIds = java.util.Set.copyOf(appliedCardIds);
            sourcePermanentIds = java.util.Collections.unmodifiableMap(new java.util.LinkedHashMap<>(sourcePermanentIds));
        }
    }
    /**
     * Krark's Thumb: the flipping player chooses which result of a replaced coin flip to keep when the
     * physical flips disagree. {@code coinIndex} is the logical flip's position in
     * {@link GameData#recordedCoinFlips}, and {@code playerId} is the player who flipped it.
     */
    record CoinFlipResultChoice(UUID playerId, int coinIndex) implements ChoiceContext {
        public static final String HEADS = "Heads";
        public static final String TAILS = "Tails";
    }

    record CardNameChoice(Card card, UUID controllerId, List<CardType> excludedTypes,
                          boolean nonbasicLandOnly, UUID attachedTo, CardType requiredType,
                          Zone landPlayZone, Permanent preparedPermanent,
                          boolean revealedNamesOnly) implements ChoiceContext {
        public CardNameChoice(Card card, UUID controllerId, List<CardType> excludedTypes,
                              boolean nonbasicLandOnly, UUID attachedTo, CardType requiredType, Zone landPlayZone,
                              Permanent preparedPermanent) {
            this(card, controllerId, excludedTypes, nonbasicLandOnly, attachedTo, requiredType, landPlayZone,
                    preparedPermanent, false);
        }

        public CardNameChoice(Card card, UUID controllerId, List<CardType> excludedTypes,
                              boolean nonbasicLandOnly, UUID attachedTo, CardType requiredType, Zone landPlayZone) {
            this(card, controllerId, excludedTypes, nonbasicLandOnly, attachedTo, requiredType, landPlayZone, null);
        }

        public CardNameChoice(Card card, UUID controllerId, List<CardType> excludedTypes,
                              boolean nonbasicLandOnly, UUID attachedTo, CardType requiredType) {
            this(card, controllerId, excludedTypes, nonbasicLandOnly, attachedTo, requiredType, null);
        }

        public CardNameChoice(Card card, UUID controllerId, List<CardType> excludedTypes,
                              boolean nonbasicLandOnly, UUID attachedTo) {
            this(card, controllerId, excludedTypes, nonbasicLandOnly, attachedTo, null);
        }

        public CardNameChoice(Card card, UUID controllerId, List<CardType> excludedTypes) {
            this(card, controllerId, excludedTypes, false, null);
        }

    }

    record CardTypeOnEnterChoice(Card card, UUID controllerId, List<CardType> excludedTypes,
                                 Permanent preparedPermanent) implements ChoiceContext {
    }

    record CraftedCardTypeOnEnterChoice(Permanent permanent, UUID controllerId,
                                         List<CardType> allowedTypes) implements ChoiceContext {}

    /**
     * "You and an opponent each choose a card name other than a basic land card name" as the source
     * enters (Null Chamber). {@code choosingPlayerId} is whoever is being asked right now:
     * {@code firstChosenName} is {@code null} on the controller's pick and holds it on the
     * opponent's follow-up pick, after which the permanent enters carrying both names.
     */
    record DualCardNameChoice(Card card, UUID controllerId, UUID choosingPlayerId,
                              String firstChosenName) implements ChoiceContext {}

    record KeywordGrantChoice(UUID targetId, List<Keyword> options,
                              Duration duration, String sourceCardName,
                              UUID sourcePermanentId) implements ChoiceContext {
        public KeywordGrantChoice(UUID targetId, List<Keyword> options) {
            this(targetId, options, Duration.UNTIL_END_OF_TURN, null, null);
        }
    }

    /** The owner of a Secret Mission conspiracy secretly chooses one of its missions before the game. */
    record SecretMissionChoice(Card sourceCard, List<String> missions) implements ChoiceContext {
        public SecretMissionChoice {
            missions = List.copyOf(missions);
        }
    }

    record LegacyWordChoice(Card sourceCard, List<String> options) implements ChoiceContext {
        public LegacyWordChoice {
            options = List.copyOf(options);
        }
    }

    /** Choosing a basic land type for a plain landwalk grant until end of turn. */
    record LandwalkGrantChoice(UUID targetId) implements ChoiceContext {}

    /**
     * @param followUpSubtypeChoice when non-null, the source's creature-subtype choice that is made right after the
     *                              name is chosen (an "as this becomes attached" choice pair that is not put on
     *                              the stack)
     */
    record ChooseCardNameAtResolutionChoice(Card sourceCard, UUID controllerId, UUID sourcePermanentId,
                                             ChooseCardNameAtResolutionEffect choice,
                                             ChooseSubtypeForSourceEffect followUpSubtypeChoice) implements ChoiceContext {
    }

    record CreateTokenWithChosenNameChoice(Card sourceCard, UUID controllerId, CreateTokenEffect tokenTemplate,
                                           int amount, int power, int toughness) implements ChoiceContext {}

    /**
     * First half of Mindblaze: the controller picks a card name. The answer chains into
     * {@link RevealLibraryNumberGuessChoice}, which asks for the number.
     */
    record RevealLibraryNameGuessChoice(UUID targetPlayerId, UUID controllerId,
                                        List<CardType> excludedTypes, int damage,
                                        Card sourceCard) implements ChoiceContext {}

    /**
     * Second half of Mindblaze: the controller picks a number greater than 0 for the already
     * chosen {@code chosenName}. On the answer {@code targetPlayerId} reveals their library, takes
     * {@code damage} damage if it holds exactly that many cards with that name, and shuffles.
     */
    record RevealLibraryNumberGuessChoice(UUID targetPlayerId, UUID controllerId, String chosenName,
                                          int damage, Card sourceCard) implements ChoiceContext {}

    /** The controller names a card, then the targeted opponent guesses whether that name is in the controller's hand. */
    record LiarsPendulumChoice(UUID controllerId, UUID targetPlayerId, UUID sourcePermanentId,
                               Card sourceCard, String chosenName) implements ChoiceContext {}

    /**
     * A single protection choice that applies to every permanent in {@code targetIds} and every player in
     * {@code playerIds} — one pick covering all of a spell's targets ("X target creatures gain protection from the
     * chosen color", Prismatic Boon), or "you and each permanent you control" (Faith's Shield).
     */
    record ProtectionColorChoice(List<UUID> targetIds, List<UUID> playerIds, boolean includeArtifacts,
                                 boolean includeColorless) implements ChoiceContext {

        public ProtectionColorChoice(UUID targetId, boolean includeArtifacts) {
            this(List.of(targetId), List.of(), includeArtifacts, false);
        }

        public ProtectionColorChoice(List<UUID> targetIds, boolean includeArtifacts) {
            this(targetIds, List.of(), includeArtifacts, false);
        }
    }

    record PreventDamageToTargetFromChosenColorChoice(UUID targetId) implements ChoiceContext {}


    record SubtypeChoice(UUID permanentId, boolean landPlay, boolean continueGameStart,
                         boolean buddyListChoice) implements ChoiceContext {
        public SubtypeChoice(UUID permanentId) {
            this(permanentId, false, false, false);
        }

    }

    /** The controller chooses one of the newly encountered creature types for their buddy list. */
    record BuddyListChoice(UUID playerId) implements ChoiceContext {}

    record SourceSubtypeChoice(UUID permanentId) implements ChoiceContext {}

    /**
     * The controller chooses a creature type at resolution for a spell/ability that has no
     * permanent to store it on (e.g. Coordinated Barrage). The answer is stored on
     * {@code GameData.chosenSpellSubtype} and effect resolution resumes.
     */
    record SpellCreatureTypeChoice(UUID controllerId) implements ChoiceContext {}

    /** Choosing a nonbasic land type at resolution for a spell with no permanent to store it on. */
    record SpellNonbasicLandTypeChoice(UUID controllerId) implements ChoiceContext {}

    /**
     * The controller chooses a planeswalker type as a spell or ability resolves (Leori, Sparktouched Hunter). The
     * answer is stored on {@code GameData.chosenSpellSubtype} and effect resolution resumes.
     */
    record SpellPlaneswalkerTypeChoice(UUID controllerId) implements ChoiceContext {}

    /** Choosing a card type at resolution for a spell with no permanent to store it on. */
    record SpellCardTypeChoice(UUID controllerId) implements ChoiceContext {}

    /** Choosing a color at resolution for a spell with no permanent to store it on. */
    record SpellColorChoice(UUID controllerId) implements ChoiceContext {}

    /** Choosing a number at resolution for a spell with no permanent to store it on, among the offered numbers. */
    record SpellNumberChoice(UUID controllerId) implements ChoiceContext {}

    /** Choosing odd or even at resolution for a spell with no permanent to store it on. */
    record SpellManaValueParityChoice(UUID controllerId) implements ChoiceContext {}

    /** Choosing odd or even "as this permanent enters" (Ashling's Prerogative). */
    record ManaValueParityChoice(UUID permanentId, Card creatureCard, UUID targetId,
                                 boolean wasCastFromHand, int etbMode, int xValue, boolean kicked,
                                 List<UUID> targetIds, List<String> repeatedAdditionalCosts,
                                 List<UUID> convokeCreatureIds) implements ChoiceContext {
        public ManaValueParityChoice {
            targetIds = List.copyOf(targetIds);
            repeatedAdditionalCosts = List.copyOf(repeatedAdditionalCosts);
            convokeCreatureIds = List.copyOf(convokeCreatureIds);
        }

        public ManaValueParityChoice(UUID permanentId) {
            this(permanentId, null, null, false, 0, 0, false, List.of(), List.of(), List.of());
        }
    }

    /**
     * Choosing a number in an inclusive range for {@code permanentId} (e.g. Shapeshifter's "choose a
     * number between 0 and 7", both as it enters and at each upkeep). The answer is stored on the
     * permanent via {@code Permanent.setChosenNumber(int)}.
     */
    /**
     * Krark's Thumb: the controller of {@code permanentId} chooses which result to keep of the coin flipped as it
     * entered (Molten Sentry, CR 614.1c) when the physical flips disagree. On the answer the result fixes the
     * permanent's form and the deferred enter-the-battlefield abilities of {@code card} are processed with the rest of
     * this context. Answered with {@link CoinFlipResultChoice#HEADS} or {@link CoinFlipResultChoice#TAILS}.
     */
    record EntryCoinFlipResultChoice(UUID permanentId, UUID controllerId, Card card, UUID targetId,
                                     boolean wasCastFromHand, int etbMode, int xValue, boolean kicked,
                                     List<UUID> targetIds, List<String> repeatedAdditionalCosts,
                                     List<UUID> convokeCreatureIds) implements ChoiceContext {
        public EntryCoinFlipResultChoice {
            targetIds = targetIds == null ? List.of() : List.copyOf(targetIds);
            repeatedAdditionalCosts = repeatedAdditionalCosts == null ? List.of() : List.copyOf(repeatedAdditionalCosts);
            convokeCreatureIds = convokeCreatureIds == null ? List.of() : List.copyOf(convokeCreatureIds);
        }
    }

    record NumberChoice(UUID permanentId) implements ChoiceContext {}

    /**
     * "As this creature enters, pay any amount of life" (Minion of the Wastes). The controller
     * picks 0..the offered maximum as {@code permanentId} enters; on the answer that much life is
     * paid, the amount is stored via {@code Permanent.setChosenNumber(int)}, and the deferred
     * enter-the-battlefield triggers of {@code card} are processed.
     */
    record PayAnyAmountOfLifeAsEnters(UUID permanentId, UUID controllerId, Card card, UUID targetId,
                                      boolean wasCastFromHand, int etbMode,
                                      boolean kicked) implements ChoiceContext {}

    /**
     * The controller chooses counter types for a creature's as-enters replacement, {@code exiledCardCount} more times.
     * A choice asked before the permanent enters carries its paused {@code entryRequest}: each answer instructs the
     * permanent to enter with that counter, and the last resumes the entry. Without one the permanent is already on
     * the battlefield and each answer puts the counter on it.
     */
    record AsEntersCounterTypeChoice(UUID permanentId, UUID controllerId, Card card, UUID targetId,
                                     boolean wasCastFromHand, int etbMode, int xValue, boolean kicked,
                                     List<UUID> targetIds, int exiledCardCount,
                                     List<CounterType> counterTypes,
                                     boolean requireDifferentCounterTypes,
                                     BattlefieldEntryRequest entryRequest) implements ChoiceContext {
        public AsEntersCounterTypeChoice(UUID permanentId, UUID controllerId, Card card, UUID targetId,
                                         boolean wasCastFromHand, int etbMode, int xValue, boolean kicked,
                                         List<UUID> targetIds, int exiledCardCount,
                                         List<CounterType> counterTypes, boolean requireDifferentCounterTypes) {
            this(permanentId, controllerId, card, targetId, wasCastFromHand, etbMode, xValue, kicked,
                    targetIds, exiledCardCount, counterTypes, requireDifferentCounterTypes, null);
        }

        /** A choice asked before {@code entryRequest}'s permanent enters. */
        public static AsEntersCounterTypeChoice beforeEntry(BattlefieldEntryRequest entryRequest, UUID controllerId,
                                                            int choicesLeft, List<CounterType> counterTypes) {
            Permanent entering = entryRequest.permanent();
            return new AsEntersCounterTypeChoice(entering.getId(), controllerId, entering.getCard(), null, false, 0,
                    entryRequest.xValue(), entryRequest.kicked(), List.of(), choicesLeft, counterTypes, false,
                    entryRequest);
        }

        /** The next of this choice's answers, offering {@code counterTypes}. */
        public AsEntersCounterTypeChoice next(List<CounterType> counterTypes) {
            return new AsEntersCounterTypeChoice(permanentId, controllerId, card, targetId, wasCastFromHand, etbMode,
                    xValue, kicked, targetIds, exiledCardCount - 1, counterTypes, requireDifferentCounterTypes,
                    entryRequest);
        }

        public AsEntersCounterTypeChoice {
            targetIds = List.copyOf(targetIds);
            counterTypes = List.copyOf(counterTypes);
        }

        public static String label(CounterType counterType) {
            return switch (counterType) {
                case PLUS_TWO_PLUS_ZERO -> "+2/+0";
                case PLUS_ONE_PLUS_ONE -> "+1/+1";
                case PLUS_ZERO_PLUS_TWO -> "+0/+2";
                default -> counterType.name().toLowerCase().replace('_', ' ');
            };
        }
    }

    /**
     * Choosing how many {@code counterType} counters to remove from {@code permanentId} as a
     * storage land's mana ability resolves (0..the count present). On resume the chosen number of
     * counters is removed and that much mana of {@code color} is added to {@code playerId}'s pool
     * (times {@code manaMultiplier} for static mana replacement effects; {@code fromCreature}
     * marks creature mana).
     * Used by the storage-land cycle via {@code RemoveCountersForManaEffect}.
     */
    record RemoveCountersForManaChoice(UUID playerId, UUID permanentId, List<ManaColor> colors,
                                       CounterType counterType, boolean fromCreature,
                                       int manaMultiplier) implements ChoiceContext {

        public RemoveCountersForManaChoice {
            colors = List.copyOf(colors);
        }

        public RemoveCountersForManaChoice(UUID playerId, UUID permanentId, ManaColor color,
                                           CounterType counterType, boolean fromCreature,
                                           int manaMultiplier) {
            this(playerId, permanentId, List.of(color), counterType, fromCreature, manaMultiplier);
        }
    }

    /**
     * "Move any number of counters" / "remove any number of counters from among" / "remove up to N / N counters from
     * target permanent or player": the controller answers one slot at a time how many counters of the slot's kind to
     * move from its first permanent onto its second, or to remove from its permanent or player when the slot has no
     * second (0..what is there now, and no more than {@code totalLimit} over all the slots). {@code requiredTotal} is
     * how many a removal must remove in all ("remove X counters", already lowered to what was there): a slot's lowest
     * answer is what the later slots can no longer make up. {@code moved} holds the answered counts, slot by slot. A
     * move's answer removes the counters at once and, once every slot is answered, the counters are put on each
     * destination together, one placement per destination and kind; a removal's counters all come off once every
     * slot is answered.
     */
    record MoveCountersAmountChoice(List<CounterMoveSlot> slots, int index, List<Integer> moved,
                                    String sourceCardName, int totalLimit, int requiredTotal) implements ChoiceContext {
        public MoveCountersAmountChoice {
            slots = List.copyOf(slots);
            moved = List.copyOf(moved);
            if (totalLimit < 0) {
                throw new IllegalArgumentException("totalLimit must not be negative");
            }
            if (requiredTotal < 0 || requiredTotal > totalLimit) {
                throw new IllegalArgumentException("requiredTotal must be between 0 and totalLimit");
            }
        }

        /** A move with no total limit. */
        public MoveCountersAmountChoice(List<CounterMoveSlot> slots, int index, List<Integer> moved,
                                        String sourceCardName) {
            this(slots, index, moved, sourceCardName, Integer.MAX_VALUE, 0);
        }

        /** Whether the slot asked is a removal (it has no destination). */
        public boolean removal() {
            return slots.get(index).toPermanentId() == null;
        }

        /** How many counters the answered slots moved or removed. */
        public int answeredTotal() {
            int total = 0;
            for (int count : moved) {
                total += count;
            }
            return total;
        }
    }

    /**
     * One "how many" question of a {@link MoveCountersAmountChoice}: counters of {@code counterType} from one permanent
     * onto another, or removed from it when {@code toPermanentId} is {@code null}; or, when {@code playerCounterType}
     * is set, that kind of counter removed from the player {@code fromPlayerId} (no permanent, no destination).
     */
    record CounterMoveSlot(UUID fromPermanentId, UUID toPermanentId, CounterType counterType, UUID fromPlayerId,
                           PlayerCounterType playerCounterType) {

        public CounterMoveSlot(UUID fromPermanentId, UUID toPermanentId, CounterType counterType) {
            this(fromPermanentId, toPermanentId, counterType, null, null);
        }

        /** A removal of {@code kind} counters from the player {@code playerId}. */
        public static CounterMoveSlot fromPlayer(UUID playerId, PlayerCounterType kind) {
            return new CounterMoveSlot(null, null, null, playerId, kind);
        }

        /** Whether the counters are a player's. */
        public boolean isPlayerSlot() {
            return playerCounterType != null;
        }
    }

    /** Choosing one of Primal Clay's three shapes "as this creature enters". */
    record PrimalClayFormChoice(UUID permanentId) implements ChoiceContext {}

    /** Choosing a base power/toughness form as a permanent enters or is turned face up. */
    record PowerToughnessFormChoice(UUID permanentId, List<PowerToughnessForm> forms,
                                     boolean turnFaceUp) implements ChoiceContext {
        public PowerToughnessFormChoice {
            forms = List.copyOf(forms);
        }
    }

    /**
     * Choosing a basic land type "as ~ enters". When {@code chainSecondAfter} is true, answering
     * the first pick immediately begins a second pick ({@code isSecondChoice=true}) for cards that
     * choose two types (Illusionary Terrain). The second pick stores into
     * {@code Permanent.secondChosenSubtype}. {@code allowedTypes} narrows the offered types for
     * cards that only allow some of them ("choose Island or Swamp" — Roots of Life); an empty list
     * offers all five.
     */
    record BasicLandTypeChoice(UUID permanentId, boolean isSecondChoice, boolean chainSecondAfter,
                               List<CardSubtype> allowedTypes) implements ChoiceContext {
        public BasicLandTypeChoice(UUID permanentId) {
            this(permanentId, false, false, List.of());
        }

    }

    /**
     * Choosing a basic land type for lands: either added "in addition to its other types"
     * (Navigator's Compass) or, when {@code replacing} is {@code true}, replacing the lands' other
     * types and mana ability per rule 305.7 (Tideshaper Mystic, Elsewhere Flask). The lands were
     * found as the effect resolved (CR 611.2c): a target land, or each land a set names.
     *
     * @param landIds      the lands that gain/become the chosen basic land type
     * @param duration     how long the granted/overriding type lasts
     * @param replacing    {@code true} to replace the land's types, {@code false} to add
     * @param allowedTypes the offered basic land types; an empty list offers all five
     */
    record AddBasicLandTypeChoice(List<UUID> landIds, Duration duration, boolean replacing,
                                  List<CardSubtype> allowedTypes) implements ChoiceContext {

        public AddBasicLandTypeChoice {
            landIds = List.copyOf(landIds);
            allowedTypes = allowedTypes == null ? List.of() : List.copyOf(allowedTypes);
        }

        public AddBasicLandTypeChoice(UUID targetLandId, Duration duration, boolean replacing,
                                      List<CardSubtype> allowedTypes) {
            this(List.of(targetLandId), duration, replacing, allowedTypes);
        }

    }

    /**
     * Choosing the land type for a snow landwalk grant: the target creature can't be blocked as
     * long as the defending player controls a land that is both snow and of the chosen type
     * (CR 702.14c), until end of turn. Barbarian Guides.
     *
     * @param targetId the target creature that gains snow landwalk of the chosen type
     */
    record SnowLandwalkGrantChoice(UUID targetId) implements ChoiceContext {
    }

    /**
     * Vision Charm land mode: choose a land type, then a basic land type; each land of the first
     * type becomes the second until end of turn (rule 305.7). When {@code fromType} is null this
     * is the first pick; after answering, a second pick is begun with {@code fromType} set.
     *
     * @param controllerId the resolving controller making both picks
     * @param fromType     null while choosing the land type; the chosen land type while choosing
     *                     the destination basic land type
     */
    record LandsOfTypeBecomeBasicTypeChoice(UUID controllerId, CardSubtype fromType) implements ChoiceContext {
        public LandsOfTypeBecomeBasicTypeChoice(UUID controllerId) {
            this(controllerId, null);
        }
    }

    /**
     * Sphinx Ambassador: the damaged player names a card after the controller has selected
     * a card from their library. The selected card is stored in
     * the queued {@code PendingSphinxAmbassadorChoice} interaction.
     */
    record SphinxAmbassadorNameChoice(UUID namingPlayerId, UUID controllerId) implements ChoiceContext {}

    /** The damaged player guesses the mana-value range of a card chosen from the controller's hand. */
    record MasterOfPredicamentsGuessChoice(UUID controllerId, Card sourceCard, Card selectedCard,
                                           int guessThreshold, CardEffect incorrectGuessDeclineEffect)
            implements ChoiceContext {
    }

    /**
     * The target player names a card, then reveals the top card of their library. If it matches
     * the named card it goes to their hand; otherwise it goes to their graveyard and the source
     * ({@code sourcePermanentId}) deals {@code damageOnMiss} damage to them ({@code 0} for no
     * damage). Used by Vexing Arcanix.
     */
    record TargetPlayerNameCardRevealTopChoice(UUID controllerId, UUID targetPlayerId, UUID sourcePermanentId,
                                               int damageOnMiss, Card sourceCard) implements ChoiceContext {
        public TargetPlayerNameCardRevealTopChoice(UUID controllerId, UUID targetPlayerId,
                                                   UUID sourcePermanentId, int damageOnMiss) {
            this(controllerId, targetPlayerId, sourcePermanentId, damageOnMiss, null);
        }
    }

    /**
     * The controller chooses a permanent type at resolution time (e.g. Creeping Renaissance),
     * then all cards of that type are returned from the controller's graveyard.
     */
    record PermanentTypeChoice(UUID controllerId, GraveyardChoiceDestination destination,
                               String entryDescription) implements ChoiceContext {}

    /**
     * Distributes {@code remaining} mana among a fixed set of colors, one mana per answer, for "add N
     * mana in any combination of {R} and/or {G}" (Grand Warlord Radha). Each answer adds one mana of
     * the chosen color that doesn't empty from the pool until end of turn, then re-prompts until all
     * of it has been assigned.
     *
     * @param playerId  the player who chooses and receives the mana
     * @param remaining how much mana is still to be assigned a color
     * @param colors    the colors each mana may be
     */
    record PersistentManaDistributionChoice(UUID playerId, int remaining, List<ManaColor> colors)
            implements ChoiceContext {
        public PersistentManaDistributionChoice {
            colors = List.copyOf(colors);
        }

        /** The color prompt that assigns the next mana of this distribution. */
        public PendingInteraction.ColorChoice prompt() {
            return new PendingInteraction.ColorChoice(playerId, null, null, this,
                    colors.stream().map(Enum::name).toList(),
                    "Choose a color for the next mana (" + remaining + " left to add).");
        }
    }

    /**
     * The controller chooses a color at resolution, then {@code targetPlayerId} reveals their hand
     * and discards every card of that color (Persecute).
     */
    record DiscardChosenColorChoice(UUID controllerId, UUID targetPlayerId) implements ChoiceContext {}

    /**
     * Jinnie Fay's Cat, Dog or original tokens choice as her replacement applies to {@code event}, a token creation
     * event (blueprint or token-copy) whose other replacements are ordered with hers (CR 616.1); the event continues
     * with the chosen tokens through the replacement order once the player answers.
     */
    record JinnieFayTokenChoice(UUID controllerId, Card sourceCard,
                                com.github.laxika.magicalvibes.model.replacement.TokenCreationEvent event)
            implements ChoiceContext {}

    /** The controller chooses a color at resolution, then gains one life per matching permanent. */
    record GainLifePerPermanentOfChosenColorChoice(UUID controllerId, Card sourceCard,
                                                   StackEntryType sourceEntryType) implements ChoiceContext {}

    /**
     * Hall of Gemstone: {@code playerId} (the player whose upkeep it is) chooses a color; until end
     * of turn every land tapped for mana produces that color instead of any other color.
     */
    record AllLandsProduceChosenColorChoice(UUID playerId, String sourceCardName, UUID sourcePermanentId,
                                            UUID controllerId) implements ChoiceContext {}

    /** The controller is choosing the two distinct colors stored by Tablet of the Guilds. */
    record ChooseTwoColorsOnEnterChoice(UUID permanentId, UUID etbTargetId,
                                        List<CardColor> chosen) implements ChoiceContext {}

    /** The controller is choosing up to two colors represented by cards in hand. */
    record ChooseUpToTwoColorsOnEnterChoice(UUID permanentId, UUID etbTargetId,
                                            List<CardColor> allowedColors,
                                            List<CardColor> chosen) implements ChoiceContext {
        public ChooseUpToTwoColorsOnEnterChoice {
            allowedColors = List.copyOf(allowedColors);
            chosen = List.copyOf(chosen);
        }
    }

    /**
     * Storage Matrix: during {@code playerId}'s untap step the active player chooses artifact,
     * creature, or land; only permanents of the chosen type untap this step.
     */
    record StorageMatrixUntapChoice(UUID playerId) implements ChoiceContext {}

    /**
     * Teferi's Realm: {@code playerId} (the player whose upkeep it is) chooses artifact, creature,
     * land, or non-Aura enchantment; all nontoken permanents of that type then phase out.
     *
     * @param playerId   the choosing (active) player
     * @param sourceCard the Teferi's Realm permanent's card (for logging / phase-out source)
     */
    record TeferisRealmTypeChoice(UUID playerId, Card sourceCard) implements ChoiceContext {}

    /**
     * The controller chooses the colors {@code targetIds} become for {@code duration}, one choice for all of them
     * ({@code BecomeColorsEffect}). With {@code oneColor} one color is picked ("the color of your
     * choice"); otherwise colors are picked one at a time, with a "DONE" option once at least one is chosen ("the color
     * or colors of your choice"), and {@code chosen} accumulates the picks so far.
     *
     * @param targetIds      the permanents that become the chosen colors, found as the effect resolved
     * @param sourceCardName name of the source as the players may see it (for display)
     * @param chosen         the colors picked so far
     * @param duration       how long the color set lasts
     * @param oneColor       whether exactly one color is chosen
     */
    record BecomeChosenColorsChoice(List<UUID> targetIds, String sourceCardName,
                                    List<CardColor> chosen,
                                    Duration duration, boolean oneColor) implements ChoiceContext {}

    /**
     * Quarry Hauler: "for each kind of counter on target permanent, put another counter of that kind
     * on it or remove one from it." The controller answers {@link #ADD}/{@link #REMOVE} once for the
     * first entry of {@code remainingKinds}; the answer is applied to {@code targetId} and, if any
     * kinds are left, the choice re-prompts for the next one until every kind has been resolved.
     *
     * @param targetId       the permanent whose counters are being adjusted
     * @param controllerId   the player making the add/remove decisions
     * @param source         the ability's source as the prompt and the log name it, a face-down source only to the
     *                       players who may look at it
     * @param remainingKinds the counter kinds still awaiting a decision (first is the current one)
     */
    record AdjustCounterKindChoice(UUID targetId, UUID controllerId, GameText source,
                                   List<CounterType> remainingKinds) implements ChoiceContext {

        public static final String ADD = "ADD";
        public static final String REMOVE = "REMOVE";
        public static final List<String> OPTIONS = List.of(ADD, REMOVE);
    }

    /**
     * Clockspinning's and Jhoira's Timebug's choice of a counter on a permanent or suspended card; {@code optional}
     * ("you may", Timebug) lets the following add-or-remove choice skip.
     */
    record AdjustChosenCounterTypeChoice(UUID targetId, Zone targetZone, UUID controllerId,
                                         String sourceCardName, List<CounterType> counterTypes, boolean optional)
            implements ChoiceContext {

        public AdjustChosenCounterTypeChoice {
            counterTypes = List.copyOf(counterTypes);
        }

        public List<String> options() {
            return counterTypes.stream().map(AdjustChosenCounterTypeChoice::counterLabel).toList();
        }

        public static String counterLabel(CounterType counterType) {
            return switch (counterType) {
                case PLUS_ONE_PLUS_ONE -> "+1/+1 counters";
                case MINUS_ONE_MINUS_ONE -> "-1/-1 counters";
                default -> counterType.name().toLowerCase().replace('_', ' ') + " counters";
            };
        }
    }

    /**
     * The choice to add or remove the selected counter; {@link #SKIP} is offered only when the text says "may"
     * ({@code optional}, Jhoira's Timebug), never for Clockspinning.
     */
    record AdjustChosenCounterActionChoice(UUID targetId, Zone targetZone, UUID controllerId,
                                           String sourceCardName, CounterType counterType, boolean optional)
            implements ChoiceContext {

        public static final String ADD = "ADD";
        public static final String REMOVE = "REMOVE";
        public static final String SKIP = "SKIP";

        public List<String> options() {
            return optional ? List.of(ADD, REMOVE, SKIP) : List.of(ADD, REMOVE);
        }
    }

    /**
     * Choice of a counter kind to add to the target: one of {@code counterTypes} on a permanent, or one of
     * {@code playerCounterTypes}, the kinds of counters a target player has (CR 122.1).
     */
    record AddAnotherCounterTypeChoice(UUID targetId, UUID controllerId, String sourceCardName,
                                       List<CounterType> counterTypes, List<PlayerCounterType> playerCounterTypes)
            implements ChoiceContext {

        public AddAnotherCounterTypeChoice {
            counterTypes = List.copyOf(counterTypes);
            playerCounterTypes = List.copyOf(playerCounterTypes);
        }

        public List<String> options() {
            List<String> options = new ArrayList<>(counterTypes.stream()
                    .map(AddAnotherCounterTypeChoice::counterLabel).toList());
            playerCounterTypes.forEach(kind -> options.add(playerCounterLabel(kind)));
            return options;
        }

        /** The option naming {@code kind}, such as "poison counters". */
        public static String playerCounterLabel(PlayerCounterType kind) {
            return kind.name().toLowerCase() + " counters";
        }

        public static String counterLabel(CounterType counterType) {
            return counterType.choiceLabel();
        }
    }

    /** Bribe Taker's optional counter choice for the next controlled counter kind. */
    record ChooseCounterForEachControlledCounterKindChoice(
            UUID sourcePermanentId, UUID controllerId, String sourceCardName,
            List<CounterType> remainingKinds) implements ChoiceContext {

        public static final String SKIP = "Don't put a counter";

        public ChooseCounterForEachControlledCounterKindChoice {
            remainingKinds = List.copyOf(remainingKinds);
        }

        public CounterType currentKind() {
            return remainingKinds.getFirst();
        }

        public List<String> options() {
            List<String> options = new ArrayList<>();
            options.add(SKIP);
            options.add(counterLabel(CounterType.PLUS_ONE_PLUS_ONE));
            if (currentKind() != CounterType.PLUS_ONE_PLUS_ONE) {
                options.add(counterLabel(currentKind()));
            }
            return options;
        }

        public static String counterLabel(CounterType counterType) {
            return switch (counterType) {
                case PLUS_ONE_PLUS_ONE -> "+1/+1 counters";
                case MINUS_ONE_MINUS_ONE -> "-1/-1 counters";
                default -> counterType.name().toLowerCase().replace('_', ' ') + " counters";
            };
        }
    }

    /** Invoke the Ancients: choose a keyword counter for the next created Spirit token. */
    record CreateTokenCounterChoice(Card sourceCard, UUID controllerId, UUID tokenId,
                                   List<UUID> remainingTokenIds, List<CounterType> counterTypes)
            implements ChoiceContext {

        public CreateTokenCounterChoice {
            remainingTokenIds = List.copyOf(remainingTokenIds);
            counterTypes = List.copyOf(counterTypes);
        }

        public List<String> options() {
            return counterTypes.stream().map(CreateTokenCounterChoice::counterLabel).toList();
        }

        public static String counterLabel(CounterType counterType) {
            return counterType.name().toLowerCase().replace('_', ' ');
        }
    }

    record CounterSelection(UUID permanentId, CounterType counterType) {
    }

    /**
     * The payer of a resolution ransom "remove N counters from among permanents you control" chooses, one counter at a
     * time, the permanent and the kind of the next counter removed ({@code ResolutionCostPaymentService}); the asking
     * resolution resumes once {@code remaining} reaches zero.
     *
     * @param payerId           who pays
     * @param cost              the ransom
     * @param sourcePermanentId the asking entry's source, left out when the cost says so
     * @param remaining         the counters still to remove, this pick included
     * @param permanentOptions  each option's permanent and counter kind, by option key
     */
    record ResolutionCostCounterRemoval(UUID payerId,
                                        com.github.laxika.magicalvibes.model.effect.RemoveCounterFromControlledPermanentCost cost,
                                        UUID sourcePermanentId, int remaining,
                                        Map<String, CounterSelection> permanentOptions)
            implements ChoiceContext {

        public ResolutionCostCounterRemoval {
            permanentOptions = java.util.Collections.unmodifiableMap(
                    new java.util.LinkedHashMap<>(permanentOptions));
        }

        public List<String> options() {
            return List.copyOf(permanentOptions.keySet());
        }
    }

    record RemoveOneCounterChoice(UUID targetId, UUID controllerId, String sourceCardName,
                                  List<CounterType> counterTypes, boolean requireControl)
            implements ChoiceContext {

        public RemoveOneCounterChoice {
            counterTypes = List.copyOf(counterTypes);
        }

        /** A counter kind as an option label ("+1/+1 counters", "charge counters"). */
        public static String counterLabel(CounterType counterType) {
            return switch (counterType) {
                case PLUS_ONE_PLUS_ONE -> "+1/+1 counters";
                case MINUS_ONE_MINUS_ONE -> "-1/-1 counters";
                default -> counterType.name().toLowerCase().replace('_', ' ') + " counters";
            };
        }

        public List<String> options() {
            return counterTypes.stream()
                    .map(RemoveOneCounterChoice::counterLabel)
                    .toList();
        }
    }

    /** "Move a counter": the choice of which kind moves from one permanent onto the other (CR 608.2d). */
    record MoveOneCounterChoice(UUID sourcePermanentId, UUID targetId, UUID controllerId,
                                String sourceCardName, List<CounterType> counterTypes)
            implements ChoiceContext {

        public MoveOneCounterChoice {
            counterTypes = List.copyOf(counterTypes);
        }

        public List<String> options() {
            return counterTypes.stream()
                    .map(RemoveOneCounterChoice::counterLabel)
                    .toList();
        }
    }

    /**
     * The controller picks which kind of counter a "remove a counter from this permanent" activation
     * cost spends when the source holds several kinds. Carries the suspended activation so it can be
     * re-entered with the chosen kind. When the cost removes several counters ({@code required} above
     * one) the kinds are picked one counter at a time and {@code chosenSoFar} holds the earlier picks.
     */
    record SourceCounterCostTypeChoice(UUID sourcePermanentId, Integer abilityIndex, Integer xValue,
                                       UUID targetId, Zone targetZone, List<UUID> targetIds,
                                       Map<UUID, Integer> damageAssignments,
                                       List<CounterType> counterTypes, int required,
                                       List<CounterType> chosenSoFar) implements ChoiceContext {

        public SourceCounterCostTypeChoice {
            targetIds = targetIds != null ? List.copyOf(targetIds) : null;
            damageAssignments = damageAssignments != null ? Map.copyOf(damageAssignments) : null;
            counterTypes = List.copyOf(counterTypes);
            chosenSoFar = List.copyOf(chosenSoFar);
        }

        public List<String> options() {
            return counterTypes.stream().map(AdjustChosenCounterTypeChoice::counterLabel).toList();
        }
    }

    /**
     * The controller picks which kind of counter to remove from the permanent they chose to pay a
     * "remove a counter from a creature you control" activation cost with. Carries the suspended
     * permanent-choice context so payment can resume with the chosen kind. When the cost removes
     * several counters from that permanent ({@code required} above one, Moxite Refinery's "remove X
     * counters") the kinds are picked one counter at a time and {@code chosenSoFar} holds the earlier picks.
     */
    record ControlledCounterCostTypeChoice(PermanentChoiceContext.ActivatedAbilityCostChoice costChoice,
                                           UUID chosenPermanentId,
                                           List<CounterType> counterTypes, int required,
                                           List<CounterType> chosenSoFar) implements ChoiceContext {

        public ControlledCounterCostTypeChoice {
            counterTypes = List.copyOf(counterTypes);
            chosenSoFar = List.copyOf(chosenSoFar);
        }

        public List<String> options() {
            return counterTypes.stream().map(AdjustChosenCounterTypeChoice::counterLabel).toList();
        }
    }

    /**
     * Mode announcement for a modal triggered ability that is already on the stack but whose mode
     * has not been chosen yet (CR 603.3c). {@code stackEntryId} is the entry's
     * {@link StackEntry#getTargetableId()}; {@code effect} holds only the modes that can legally be
     * chosen.
     */
    record StackedModalTriggerModeChoice(UUID stackEntryId, UUID chooserId, Card sourceCard,
                                         ChooseOneEffect effect) implements ChoiceContext {}

    /**
     * A modal triggered ability's "choose one" mode pick, made as the ability resolves (the engine
     * has no cast-time modal machinery for triggered abilities). {@code sourceCard} is the ability's
     * source (used for logging), {@code controllerId} chooses the mode, and {@code effect} carries the
     * {@link ChooseOneEffect}'s options; the chosen mode's effects are spliced into the paused
     * resolution. Used by non-targeting modal upkeep triggers such as Etherwrought Page.
     *
     * <p>{@code sourcePermanentId} identifies the permanent whose consumed modes are recorded when
     * {@code consumeMode} is set. {@code asEnters} records a named mode on a permanent before its ETB
     * abilities are collected. {@code secret} is a choice the other players don't learn, a card drafted into a hand
     * among modes named after the cards (CR 400.2): the chosen mode isn't logged.
     *
     * <p>A mode is answered by its {@link ChooseOneEffect.ChooseOneOption#label()}, its key. {@code shownLabels} gives
     * a mode built as the ability resolves that names an object the text its reader reads instead ("Exile" and a
     * face-down permanent, named only to who may look at it, CR 708.6); the chosen mode is logged with that text too.
     */
    record ChooseModeChoice(Card sourceCard, UUID controllerId, ChooseOneEffect effect,
                            UUID sourcePermanentId, boolean consumeMode,
                            List<String> chosenLabels, boolean asEnters, boolean secret,
                            Map<String, GameText> shownLabels) implements ChoiceContext {

        public ChooseModeChoice {
            chosenLabels = chosenLabels == null ? List.of() : List.copyOf(chosenLabels);
            shownLabels = shownLabels == null ? Map.of() : Map.copyOf(shownLabels);
        }

        public ChooseModeChoice(Card sourceCard, UUID controllerId, ChooseOneEffect effect,
                                UUID sourcePermanentId, boolean consumeMode,
                                List<String> chosenLabels, boolean asEnters, boolean secret) {
            this(sourceCard, controllerId, effect, sourcePermanentId, consumeMode, chosenLabels, asEnters, secret,
                    Map.of());
        }

        public ChooseModeChoice(Card sourceCard, UUID controllerId, ChooseOneEffect effect,
                                UUID sourcePermanentId, boolean consumeMode,
                                List<String> chosenLabels, boolean asEnters) {
            this(sourceCard, controllerId, effect, sourcePermanentId, consumeMode, chosenLabels, asEnters, false);
        }

        /** What a reader reads for the mode {@code label}: its shown text, or the label itself. */
        public GameText shownLabel(String label) {
            return shownLabels.getOrDefault(label, GameText.plain(label));
        }
    }

    /** Prisoner's Dilemma: the current opponent secretly chooses silence or snitch. */
    record PrisonersDilemmaChoice(UUID currentPlayerId, List<UUID> remainingOpponentIds,
                                  Map<UUID, String> choices, String sourceName) implements ChoiceContext {
        public static final String SILENCE = "Silence";
        public static final String SNITCH = "Snitch";
        public static final List<String> OPTIONS = List.of(SILENCE, SNITCH);

        public PrisonersDilemmaChoice {
            remainingOpponentIds = List.copyOf(remainingOpponentIds);
            choices = Map.copyOf(new java.util.LinkedHashMap<>(choices));
        }
    }

    /**
     * A {@code VoteEffect}'s vote: the voter answering chooses one of {@code options} (CR 701.38a); the votes cast
     * before it, {@code votes}, are kept here until the last one is cast, as a secret vote's are hidden until then.
     *
     * @param effectControllerId the vote's controller, whose "players finish voting" event it is
     * @param remainingVoterIds  the players still to vote after this answer, in voting order
     * @param votes              the votes cast so far
     * @param options            the words voted for
     * @param secret             whether the votes are revealed only after the last one
     * @param sourceName         the vote's source as every player reads it
     */
    record VoteChoice(UUID effectControllerId, List<UUID> remainingVoterIds, List<StepOutcome.Vote> votes,
                      List<String> options, boolean secret, String sourceName)
            implements ChoiceContext, VoteChoiceContext {

        public VoteChoice {
            remainingVoterIds = List.copyOf(remainingVoterIds);
            votes = List.copyOf(votes);
            options = List.copyOf(options);
        }

        @Override
        public VoteChoice withRemainingVoterIds(List<UUID> remainingVoterIds) {
            return new VoteChoice(effectControllerId, remainingVoterIds, votes, options, secret, sourceName);
        }
    }

    /**
     * A {@code ChooseOptionEffect}'s choice: the chooser answering chooses one of {@code options}; the choices made so
     * far, {@code choices}, are kept here until the last one is made.
     *
     * @param remainingChooserIds the players still to choose after this answer, in choosing order
     * @param choices             the choices made so far, in order
     * @param options             the options offered
     * @param sourceName          the choice's source as every player reads it
     */
    record OptionChoice(List<UUID> remainingChooserIds, List<StepOutcome.Choice> choices, List<String> options,
                        String sourceName) implements ChoiceContext {

        public OptionChoice {
            remainingChooserIds = List.copyOf(remainingChooserIds);
            choices = List.copyOf(choices);
            options = List.copyOf(options);
        }
    }

    /**
     * "While voting, you may vote an additional time": the voter who just answered {@code answeredVote}
     * with {@code answer} (a word vote) or {@code selectedIds} (a vote for objects or players) chooses
     * whether to vote again before that vote is counted.
     */
    record AdditionalVoteChoice(UUID voterId, PendingInteraction answeredVote, String answer,
                                List<UUID> selectedIds, String sourceName) implements ChoiceContext {
        public static final String VOTE_AGAIN = "Vote again";
        public static final String CONTINUE = "Continue voting";
        public static final List<String> OPTIONS = List.of(VOTE_AGAIN, CONTINUE);

        public AdditionalVoteChoice {
            selectedIds = selectedIds == null ? List.of() : List.copyOf(selectedIds);
        }
    }

    /** Zndrsplt's Judgment: the current player chooses friend or foe. */
    record ZndrsplatsJudgmentChoice(UUID choosingPlayerId, List<UUID> remainingPlayerIds,
                                    List<UUID> chosenPlayerIds, List<UUID> friendPlayerIds,
                                    List<UUID> foePlayerIds,
                                    String sourceName) implements ChoiceContext {
        public static final String FRIEND = "Friend";
        public static final String FOE = "Foe";
        public static final List<String> OPTIONS = List.of(FRIEND, FOE);

        public ZndrsplatsJudgmentChoice {
            remainingPlayerIds = List.copyOf(remainingPlayerIds);
            chosenPlayerIds = List.copyOf(chosenPlayerIds);
            friendPlayerIds = List.copyOf(friendPlayerIds);
            foePlayerIds = List.copyOf(foePlayerIds);
        }
    }

    /** Each player chooses a mode for a face-up planar object. */
    record EachPlayerChoosesPlanarModeChoice(
            com.github.laxika.magicalvibes.model.effect.EachPlayerChoosesPlanarModeEffect effect,
            UUID planarObjectId, List<UUID> remainingPlayerIds, String sourceName) implements ChoiceContext {

        public EachPlayerChoosesPlanarModeChoice {
            remainingPlayerIds = List.copyOf(remainingPlayerIds);
        }
    }

    /**
     * Choice of a door of a Room for an effect that unlocks one for free: a locked door, or with {@code lockOrUnlock}
     * either door, an unlocked one being locked.
     */
    record UnlockRoomDoorChoice(Card sourceCard, UUID controllerId, List<RoomDoor> choices, boolean lockOrUnlock)
            implements ChoiceContext {

        public UnlockRoomDoorChoice {
            choices = List.copyOf(choices);
        }

        /**
         * One door to choose.
         *
         * @param label what the controller reads; a face-down Room is named only to who may look at it (CR 708.6)
         */
        public record RoomDoor(UUID roomPermanentId, int doorIndex, GameText label) {

            /** The stable answer key: the Room's id and the door's index. */
            public String key() {
                return roomPermanentId + ":" + doorIndex;
            }

            /** Its option in the door prompt. */
            public ChoiceOption option() {
                return new ChoiceOption(key(), label);
            }
        }
    }

    /**
     * The modes of a modal spell being cast by an effect (a free cast), chosen one at a time (CR 601.2b, 700.2):
     * {@code effect} is the spell's modal as the caster chooses from it, {@code modeIndices} the modes offered next,
     * {@code chosenModeIndices} those chosen so far, up to {@code maximumChoices}; with {@code requiredOrAllModes} the
     * caster stops only at the number specified or at every mode (entwine, CR 702.42a). {@code sourceZone} is the zone
     * the card is cast from, carried here until the spell is put onto the stack, whose entry and cast triggers then use
     * it. {@code freeCast} is the free cast whose cost increases are paid once the modes and their targets are chosen
     * (CR 601.2b, 601.2c, 601.2g), answered as declined when they aren't; null for a cast whose mana cost is paid.
     */
    record LibraryCastModeChoice(Card cardToCast, UUID controllerId, ChooseOneEffect effect,
                                 StackEntryType spellType, List<Integer> modeIndices,
                                 Integer discoverValue, Zone sourceZone,
                                 PayFreeCastCostIncreaseEffect.PausedCast freeCast,
                                 List<Integer> chosenModeIndices, int maximumChoices,
                                 boolean requiredOrAllModes) implements ChoiceContext {

        /** The first mode choice of a spell that chooses the number of modes its modal specifies. */
        public LibraryCastModeChoice(Card cardToCast, UUID controllerId, ChooseOneEffect effect,
                                     StackEntryType spellType, List<Integer> modeIndices,
                                     Integer discoverValue, Zone sourceZone,
                                     PayFreeCastCostIncreaseEffect.PausedCast freeCast) {
            this(cardToCast, controllerId, effect, spellType, modeIndices, discoverValue, sourceZone, freeCast,
                    List.of(), effect.choicesMax(), false);
        }

        public LibraryCastModeChoice(Card cardToCast, UUID controllerId, ChooseOneEffect effect,
                                     StackEntryType spellType, List<Integer> modeIndices,
                                     Integer discoverValue) {
            this(cardToCast, controllerId, effect, spellType, modeIndices, discoverValue, Zone.LIBRARY, null);
        }

        public LibraryCastModeChoice {
            modeIndices = List.copyOf(modeIndices);
            chosenModeIndices = List.copyOf(chosenModeIndices);
        }

        /** Whether the caster may stop choosing after {@code chosenModes} modes. */
        public boolean mayStopAt(int chosenModes) {
            return chosenModes >= effect.choicesRequired()
                    && (!requiredOrAllModes || chosenModes == effect.choicesRequired()
                    || chosenModes >= maximumChoices);
        }

        /** This choice after {@code chosen}, offering {@code offered} next. */
        public LibraryCastModeChoice next(List<Integer> chosen, List<Integer> offered) {
            return new LibraryCastModeChoice(cardToCast, controllerId, effect, spellType, offered, discoverValue,
                    sourceZone, freeCast, chosen, maximumChoices, requiredOrAllModes);
        }

        public LibraryCastModeChoice(Card cardToCast, UUID controllerId, ChooseOneEffect effect,
                                     StackEntryType spellType, List<Integer> modeIndices) {
            this(cardToCast, controllerId, effect, spellType, modeIndices, null);
        }
    }

    /**
     * The modes of a modal spell cast during a resolution, chosen one at a time. With {@code requiredOrAllModes} the
     * caster stops only at the number of modes the spell specifies or at {@code maximumChoices} (every mode): an
     * entwine cost is paid for choosing all modes instead of the number specified, never for a count in between
     * (CR 702.42a).
     */
    record ExileFreeCastModeChoice(Card cardToCast, UUID controllerId, ChooseOneEffect effect,
                                   StackEntryType spellType, List<Integer> chosenModeIndices,
                                   List<Integer> offeredModeIndices, int maximumChoices,
                                   boolean copy, boolean payManaCost, boolean requiredOrAllModes)
            implements ChoiceContext {

        public ExileFreeCastModeChoice(Card cardToCast, UUID controllerId, ChooseOneEffect effect,
                                       StackEntryType spellType, List<Integer> chosenModeIndices,
                                       List<Integer> offeredModeIndices, int maximumChoices,
                                       boolean copy) {
            this(cardToCast, controllerId, effect, spellType, chosenModeIndices,
                    offeredModeIndices, maximumChoices, copy, false, false);
        }

        /** Whether the caster may stop choosing after {@code chosenModes} modes. */
        public boolean mayStopAt(int chosenModes) {
            return chosenModes >= effect.choicesRequired()
                    && (!requiredOrAllModes || chosenModes == effect.choicesRequired()
                    || chosenModes >= maximumChoices);
        }

        public ExileFreeCastModeChoice {
            chosenModeIndices = List.copyOf(chosenModeIndices);
            offeredModeIndices = List.copyOf(offeredModeIndices);
        }
    }

    /** Chooses which half of a split card a hand or graveyard free cast casts (CR 709.3). */
    record SplitFreeCastHalfChoice(SplitCardCast cast, ChooseOneEffect effect,
                                   List<Integer> offeredModeIndices) implements ChoiceContext {

        public SplitFreeCastHalfChoice {
            offeredModeIndices = List.copyOf(offeredModeIndices);
        }
    }

    /** Chooses whether a split half cast for free takes another of its optional targets. */
    /** Announces the value of X for a split card half whose cost has {X}, before its targets (CR 601.2b). */
    record SplitCastXValueChoice(SplitCardCast.Targeting targeting) implements ChoiceContext {
    }

    record SplitFreeCastMoreTargetsChoice(SplitCardCast.Targeting targeting,
                                          List<UUID> candidates) implements ChoiceContext {

        public SplitFreeCastMoreTargetsChoice {
            candidates = List.copyOf(candidates);
        }
    }

    record TriggeredModalChoice(Card sourceCard, UUID controllerId, ChooseOneEffect effect,
                                UUID sourcePermanentId, boolean modesResetEachTurn, boolean consumeModes,
                                List<ChooseOneEffect.ChooseOneOption> chosenModes,
                                UUID triggeringCardId, UUID attackedTargetId,
                                UUID triggeringPermanentId,
                                boolean rememberLastChosenMode,
                                StackEntry triggerRecord) implements ChoiceContext {

        public TriggeredModalChoice {
            chosenModes = List.copyOf(chosenModes);
        }

        public TriggeredModalChoice(Card sourceCard, UUID controllerId, ChooseOneEffect effect,
                                    UUID sourcePermanentId, boolean modesResetEachTurn, boolean consumeModes,
                                    List<ChooseOneEffect.ChooseOneOption> chosenModes,
                                    UUID triggeringCardId, UUID attackedTargetId,
                                    UUID triggeringPermanentId,
                                    boolean rememberLastChosenMode) {
            this(sourceCard, controllerId, effect, sourcePermanentId, modesResetEachTurn, consumeModes, chosenModes,
                    triggeringCardId, attackedTargetId, triggeringPermanentId, rememberLastChosenMode, null);
        }

    }

    record RedistributePlayerLifeTotalsChoice(Map<String, Map<UUID, Integer>> choices) implements ChoiceContext {

        public RedistributePlayerLifeTotalsChoice {
            Map<String, Map<UUID, Integer>> copy = new java.util.LinkedHashMap<>();
            choices.forEach((label, totals) -> copy.put(label, Map.copyOf(totals)));
            choices = java.util.Collections.unmodifiableMap(copy);
        }
    }

    /**
     * Torment of Hailfire: {@code affectedPlayerId} (an opponent) chooses one of "sacrifice a nonland
     * permanent", "discard a card", or "lose N life" for one iteration of the effect. The offered
     * options are pruned to what the player can actually do (life is always offered); the "lose life"
     * label is dynamic ({@code "Lose N life"}), so a chosen value that is neither {@link #SACRIFICE}
     * nor {@link #DISCARD} means the life-loss outcome. Answered via {@code handleListChoice}.
     */
    record TormentPenaltyChoice(UUID affectedPlayerId, String sourceCardName) implements ChoiceContext {

        public static final String SACRIFICE = "Sacrifice a nonland permanent";
        public static final String DISCARD = "Discard a card";

        public static String discard(int count) {
            return count == 1 ? DISCARD : "Discard " + count + " cards";
        }

        public static String sacrifice(String description) {
            return "Sacrifice " + description;
        }
    }

    /**
     * Forbidden Ritual: the targeted opponent chooses one of "sacrifice a permanent", "discard a
     * card", or "lose N life" for one cycle. Offered options are pruned to what the player can do
     * (life is always offered); lands are legal sacrifices (unlike {@link TormentPenaltyChoice}).
     * The "lose life" label is dynamic ({@code "Lose N life"}), so a chosen value that is neither
     * {@link #SACRIFICE} nor {@link #DISCARD} means the life-loss outcome. Answered via
     * {@code handleListChoice}.
     */
    record ForbiddenRitualPenaltyChoice(UUID affectedPlayerId, String sourceCardName) implements ChoiceContext {

        public static final String SACRIFICE = "Sacrifice a permanent";
        public static final String DISCARD = "Discard a card";
    }


    /**
     * Each-player discard-or-sacrifice effect: the affected player chooses to sacrifice a permanent
     * or discard a card. Offered options are pruned to what they can do.
     */
    record EachPlayerSacrificeOrDiscardChoice(UUID affectedPlayerId, String sourceCardName)
            implements ChoiceContext {

        public static final String SACRIFICE = "Sacrifice a permanent";
        public static final String DISCARD = "Discard a card";
    }

    /** Dr. Eggman's villainous choice between discarding and letting its controller put a card in. */
    record VillainousChoice(UUID affectedPlayerId, String sourceCardName, String putOption)
            implements ChoiceContext {

        public static final String DISCARD = "Discard a card";
        public static final String DRAW = "You draw a card";
    }

    /**
     * Winter's Chill: the controller of {@code targetPermanentId} chooses pay {2}, pay {1}, or pay
     * nothing for that attacking creature. Offered options are pruned to what the player can
     * afford from their mana pool; "Pay nothing" is always offered. Answered via
     * {@code handleListChoice}.
     */
    record WintersChillPaymentChoice(UUID affectedPlayerId, UUID targetPermanentId, String sourceCardName)
            implements ChoiceContext {

        public static final String PAY_TWO = "Pay {2}";
        public static final String PAY_ONE = "Pay {1}";
        public static final String PAY_NOTHING = "Pay nothing";
    }

    /**
     * Forgotten Lore and Shrouded Lore: after the targeted opponent has chosen a card in the
     * controller's graveyard, the controller chooses whether to pay the configured mana cost and
     * repeat the process. Only offered when the controller can afford it and at least one unchosen
     * card remains. Answered via {@code handleListChoice}.
     */
    record ForgottenLorePaymentChoice(UUID affectedPlayerId, String sourceCardName, String repeatManaCost)
            implements ChoiceContext {

        public static final String PAY = "Pay {G}";
        public static final String DECLINE = "Don't pay";

        public static String payOption(String repeatManaCost) {
            return "Pay " + repeatManaCost;
        }
    }



    record TimeTravelActionChoice(UUID controllerId, String sourceCardName,
                                  List<TimeTravelTarget> targets, int targetIndex,
                                  int remainingTravels,
                                  List<TimeTravelTargetChoice> choicesSoFar) implements ChoiceContext {

        public static final String ADD = "ADD";
        public static final String REMOVE = "REMOVE";
        public static final String SKIP = "SKIP";
        public static final List<String> OPTIONS = List.of(ADD, REMOVE, SKIP);

        public TimeTravelActionChoice {
            targets = List.copyOf(targets);
            choicesSoFar = List.copyOf(choicesSoFar);
        }

        public TimeTravelTarget target() {
            return targets.get(targetIndex);
        }
    }

    record TimeTravelTarget(UUID id, Zone zone) {
    }

    /** One object's add/remove decision within a single time-travel event, applied once every decision is made. */
    record TimeTravelTargetChoice(TimeTravelTarget target, String choice) {
    }

    record AddAnotherCounterTypeOnEachNonSagaPermanentChoice(
            UUID targetId, UUID controllerId, String sourceCardName,
            List<UUID> remainingTargetIds, List<CounterType> counterTypes) implements ChoiceContext {

        public static final String SKIP = "SKIP";

        public AddAnotherCounterTypeOnEachNonSagaPermanentChoice {
            remainingTargetIds = List.copyOf(remainingTargetIds);
            counterTypes = List.copyOf(counterTypes);
        }

        public List<String> options() {
            List<String> options = new java.util.ArrayList<>(counterTypes.stream()
                    .map(AddAnotherCounterTypeOnEachNonSagaPermanentChoice::counterLabel)
                    .toList());
            options.add(SKIP);
            return options;
        }

        public static String counterLabel(CounterType counterType) {
            return switch (counterType) {
                case PLUS_ONE_PLUS_ONE -> "+1/+1 counters";
                case MINUS_ONE_MINUS_ONE -> "-1/-1 counters";
                default -> counterType.name().toLowerCase().replace('_', ' ') + " counters";
            };
        }
    }

    record ToymakersTrapChoice(UUID controllerId, UUID sourcePermanentId, Card sourceCard,
                               UUID opponentId, int chosenNumber, boolean guess)
            implements ChoiceContext {}
}
