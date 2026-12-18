package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

public class GraveyardTargetOperationState {
    public int independentTargetGroupIndex = -1;
    public final java.util.List<UUID> independentTargetCardIds = new java.util.ArrayList<>();
    public final java.util.List<Integer> independentTargetGroupSizes = new java.util.ArrayList<>();
    /** Whether a resolution-time collect-evidence choice is awaiting completion. */
    public boolean resolutionTimeCollectEvidenceResume;
    /**
     * Whether that collect-evidence choice pays a cost a resolving effect asked for (an "unless" ransom), so its
     * completion goes on with the asking effect itself rather than with the next one.
     */
    public boolean collectEvidenceAsResolutionCost;
    /** Resolution-time selection of cards to return for an aggregate mana-value effect. */
    public boolean resolutionTimeReturnCardsToBattlefieldResume;
    /** Resolution-time choice of one targeted card to put onto the battlefield for a bargained spell. */
    public boolean resolutionTimeBargainedReturnChoiceResume;
    /** The targeted cards retained while the bargained battlefield replacement is being chosen. */
    public List<UUID> resolutionTimeBargainedReturnTargetCardIds = List.of();

    public Card card;
    public UUID controllerId;
    public List<CardEffect> effects;
    public StackEntryType entryType;
    public int xValue;
    /**
     * The X chosen for the spell when it differs from the number of targets being chosen ({@link #xValue}
     * doubles as the required target count), so the resulting stack entry carries the real X (Soul Strings).
     */
    public Integer spellXValueOverride;
    public CardSubtype chosenCreatureType;
    public boolean anyNumber;
    public boolean giftPromised;
    /**
     * Whether all chosen targets must come from one graveyard ("... from a single graveyard",
     * Scarab Feast). Enforced in {@code GraveyardChoiceHandlerService.handleMultipleCardsChosen}.
     */
    public boolean singleGraveyard;
    /**
     * The mana value limit of the graveyard targets a death trigger chose as it went on the stack, fixed from the dying
     * object as it last existed; the triggered entry carries it ({@code StackEntry.graveyardTargetMaxManaValue}).
     */
    public Integer graveyardTargetMaxManaValue;
    /** Evaluated aggregate mana-value limit for an ETB graveyard return choice, when present. */
    public Integer totalManaValueCap;
    /** In-progress cumulative-upkeep payments, one single-graveyard choice per age counter. */
    public CumulativeUpkeepPaymentContext cumulativeUpkeepPayment;
    /** In-progress replacement effect that exiles a chosen number of cards from a player's graveyard. */
    public ReplacementGraveyardExileContext replacementGraveyardExile;
    /** In-progress resolution ransom that puts cards from the payer's graveyard on the bottom of their library. */
    public ResolutionCostLibraryBottomContext resolutionCostLibraryBottom;
    /** In-progress graveyard exile paying an additional cost of a spell cast without paying its mana cost. */
    public FreeCastGraveyardExileContext freeCastGraveyardExile;

    /**
     * The payer of a cumulative upkeep "put {@code cardsPerPayment} cards from a single graveyard on the bottom of their
     * owner's library" chooses each payment's cards from one graveyard, {@code remainingPayments} of them still to
     * choose ({@code ResolutionCostPaymentService}); the cards are moved and the asking resolution resumes after the
     * last.
     */
    public record CumulativeUpkeepPaymentContext(UUID payerId, int cardsPerPayment, int remainingPayments,
                                                  List<UUID> selectedCardIds) {
        public CumulativeUpkeepPaymentContext {
            selectedCardIds = List.copyOf(selectedCardIds);
        }
    }

    /**
     * The payer of a resolution ransom "put {@code count} cards from your graveyard on the bottom of your library"
     * chooses which ({@code ResolutionCostPaymentService}); the asking resolution resumes once they are put there.
     */
    public record ResolutionCostLibraryBottomContext(UUID payerId, int count) {
    }

    /**
     * The caster of {@code entry}, a spell cast without paying its mana cost, chooses the {@code count} cards of their
     * graveyard its additional cost exiles: an "exile N cards from your graveyard" cost, or a forage when
     * {@code forage} (CR 701.61a). The cast goes on once they are exiled.
     */
    /**
     * A cast through the cast session waiting for the cards one of its costs takes, named for that cost's {@code key}:
     * the graveyard cards it exiles for delve when {@code step} is {@link CastStep#DELVE}, else the graveyard or hand
     * cards ({@code zone}) its costs step asks for an additional cost (CR 601.2b, 601.2h). The answer names them by
     * their places in that zone without the card cast, which is out of its zone as the cast pays (CR 601.2a).
     */
    public record CastCostCards(GameData.SpellCastReplay cast, CostKey key, CastStep step, Zone zone) {
    }

    public record FreeCastGraveyardExileContext(StackEntry entry, int count, boolean forage) {
    }

    /** Nefarious Lich: {@code playerId} chooses exactly {@code count} cards to exile instead of taking damage. */
    public record ReplacementGraveyardExileContext(UUID playerId, int count) {
    }

    /** Target player for effects like "Target player shuffles ... from their graveyard" */
    public UUID targetPlayerId;
    /** Remaining cast-time graveyard target groups for spells with more than one such group. */
    public List<CardEffect> pendingSpellGraveyardChoiceEffects = List.of();
    /** The cast-time graveyard target group currently being answered. */
    public CardEffect activeSpellGraveyardChoiceEffect;
    /** Selected graveyard cards kept separately for each cast-time target group. */
    public final Map<CardEffect, List<UUID>> spellGraveyardCardIdsByEffect = new IdentityHashMap<>();
    /**
     * The cast, from whichever zone, that stopped before paying anything to ask for its graveyard targets (CR 601.2c);
     * the answer makes it again with them announced. Null otherwise.
     */
    public GameData.SpellCastReplay stoppedCast;
    /**
     * The cast that stopped before paying anything to ask which cards one of its costs takes: the graveyard cards it
     * exiles for delve (CR 702.66a), or those an additional cost exiles or discards (CR 601.2b); the answer makes it
     * again with them named. Null otherwise.
     */
    public CastCostCards castCostCards;
    /**
     * The prepared spell a cast made while something resolves paused to ask for its graveyard targets (CR 601.2c);
     * the answer names them on it and the cast goes on with its additional costs. Null when no such cast waits.
     */
    public StackEntry freeCastEntry;
    /**
     * For a cast from hand that stopped to ask for its graveyard targets once its costs were paid: given the spell
     * just put on the stack with them, it stamps what the cast chose and paid on it and makes it cast (CR 601.2i), as
     * the cast does to a spell that asks for no graveyard target. It holds only values fixed as the spell was cast,
     * so a simulation copy shares it. Null when no such cast waits.
     */
    public BiConsumer<GameData, StackEntry> handCastCompletion;
    /** Physical hand card for an alternate-face spell whose cast face is stored in {@link #card}. */
    public Card physicalCard;
    /** Whether the pending spell was cast as an Adventure. */
    public boolean castWithAdventure;
    /** Whether the pending spell's optional kicker-style cost was paid. */
    public boolean kicked;
    /** The payments of the pending spell's repeatable additional costs, one entry per payment. */
    public List<String> repeatedAdditionalCosts = List.of();
    /** Source permanent ID for saga chapter graveyard targets (used in SBA check CR 715.4). */
    public UUID sourcePermanentId;
    /**
     * The limit key of the pending triggered ability when accepting its "you may" uses up its "do this only once each
     * turn" (CR 603.2h); {@code null} otherwise.
     */
    public String onceEachTurnActionKey;
    /** Whether the source permanent was cast for an alternate cost when its trigger fired. */
    public boolean sourceAlternateCostAtTrigger;
    /** Effective power of an attack-trigger source, captured before graveyard target selection. */
    public Integer triggeringPermanentPowerAtTrigger;
    /** Declared attackers of an attack trigger, retained through its graveyard target selection. */
    public List<Permanent> attackingPermanentSnapshots = List.of();
    /** Permanent that caused a triggered ability, retained through graveyard target selection. */
    public UUID triggeringPermanentId;
    /** The trigger event's card ("that card"), retained through graveyard target selection for the stack entry. */
    public UUID triggeringCardId;
    /** The graveyard incarnation {@link #triggeringCardId} had as the ability triggered, {@code -1} for none. */
    public long triggeringCardGraveyardEntryVersion = -1;
    /**
     * The spell a spell-cast ability triggered on, as it was on the stack then, retained through graveyard target
     * selection for the stack entry ("target card with the same name as that spell"), or {@code null}.
     */
    public StackEntry triggeringSpell;
    /**
     * The entry the collector builds for an ability of the same trigger that needs no choice, or {@code null}: the
     * triggered entry the chosen cards go on the stack with carries what it records
     * ({@code StackEntry.carryTriggerRecord}).
     */
    public StackEntry triggerRecord;
    /** Attack destination captured for an attack trigger whose graveyard target is chosen interactively. */
    public UUID attackedTargetId;
    /** Chapter name for saga chapter graveyard targets (e.g. "I", "II"). */
    public String chapterName;
    /**
     * Spell-on-stack target (a counter) chosen at cast time for a modal mode that pairs a counter
     * with an interactive graveyard return (e.g. Soul Manipulation's "both" mode). Carried through
     * the graveyard-choice flow so the counter survives onto the resulting stack entry's targetId.
     */
    public UUID spellCounterTargetId;
    /** Battlefield/player targets selected for a modal spell paired with this graveyard choice. */
    public List<UUID> permanentTargetIds;
    /**
     * The controller of Immortal Coil is choosing which cards of their own graveyard to exile for the
     * damage it prevented. When set, {@code GraveyardChoiceHandlerService.handleMultipleCardsChosen}
     * exiles the chosen cards. Set by {@code DamageSupport.applyImmortalCoilPrevention}.
     */
    public boolean resolutionTimeExileOwnGraveyardResume;
    public boolean resolutionTimeDragonApproachResume;
    /** Resolution-time choice for Chandra, Heart of Fire's graveyard-and-library exile. */
    public ExileMatchingCardsFromGraveyardAndLibraryContext resolutionTimeExileMatchingCardsResume;
    public boolean resolutionTimePutOnBottomThenExileTopCardsResume;
    public boolean resolutionTimePutOnBottomThenExileTopCardsChoiceMade;
    public UUID resolutionTimePutOnBottomThenExileTopCardsChosenCardId;
    /** Whether a card choice step ({@code ChooseCardEffect}) is awaiting its answer. */
    public boolean chooseCardResume;
    /** The answer of the card choice step's last prompt, empty for none chosen; {@code null} until it is answered. */
    public List<UUID> chooseCardAnswer;
    /** What the card choice step's earlier prompts chose. */
    public List<UUID> chooseCardPicked = List.of();
    /** Which of the card choice step's choices ("one of each") is pending. */
    public int chooseCardIndex;
    /** Whether an optional graveyard exile with a follow-up is awaiting its answer. */
    public boolean resolutionTimeExileThenEffectResume;
    /** Whether the optional graveyard exile with a follow-up has been answered. */
    public boolean resolutionTimeExileThenEffectChoiceMade;
    /** The card chosen for the optional graveyard exile, or {@code null} for a decline. */
    public UUID resolutionTimeExileThenEffectChosenCardId;
    /** Whether the one-card-of-each-card-type graveyard exile choice is awaiting its answer. */
    public boolean resolutionTimeExileOneOfEachCardTypeResume;
    /** Whether the one-card-of-each-card-type graveyard exile choice has been answered. */
    public boolean resolutionTimeExileOneOfEachCardTypeChoiceMade;
    /** The cards chosen for the one-card-of-each-card-type graveyard exile. */
    public List<UUID> resolutionTimeExileOneOfEachCardTypeChosenCardIds;
    /**
     * Resolution-time "target opponent chooses a card in your graveyard" (Forgotten Lore or Shrouded
     * Lore). When set,
     * {@code GraveyardChoiceHandlerService.handleGraveyardCardChosen} only records the chosen card on
     * {@code GameData.forgottenLore} and resumes the paused resolution — the card is not moved. Set by
     * {@code ForgottenLoreEffectHandler}.
     */
    public boolean resolutionTimeForgottenLoreResume;
    /** Whether Wake to Slaughter is awaiting the opponent's choice between its two targets. */
    public boolean resolutionTimeWakeToSlaughterResume;
    /** Card the opponent just chose to return to hand for Wake to Slaughter. */
    public UUID wakeToSlaughterChosenCardId;
    /** Card chosen by the target opponent for a resolution-time opponent graveyard choice. */
    public UUID scroungeChosenCardId;
    /** Whether a resolution-time target-opponent graveyard choice is awaiting an answer. */
    public boolean resolutionTimeScroungeResume;
    /** Card chosen by the defending player for a resolution-time attack-trigger graveyard choice. */
    public UUID defendingPlayerChoosesCardFromGraveyardChosenCardId;
    /** Whether a resolution-time attack-trigger graveyard choice is awaiting an answer. */
    public boolean resolutionTimeDefendingPlayerChoosesCardFromGraveyardResume;
    /** In-progress Dawnbreak Reclaimer cross-graveyard choices. */
    public DawnbreakReclaimerContext dawnbreakReclaimer;
    /** Whether Dawnbreak Reclaimer is awaiting the controller's opponent-graveyard card choice. */
    public boolean resolutionTimeDawnbreakReclaimerOpponentCardChoiceResume;
    /** Whether Dawnbreak Reclaimer is awaiting the chosen opponent's own-graveyard card choice. */
    public boolean resolutionTimeDawnbreakReclaimerOwnCardChoiceResume;
    /** Opponent chosen to make the second Dawnbreak Reclaimer choice. */
    public UUID dawnbreakReclaimerChosenOpponentId;
    /** Creature card chosen from an opponent's graveyard by Dawnbreak Reclaimer. */
    public UUID dawnbreakReclaimerChosenOpponentCardId;
    /** Creature card chosen from the controller's graveyard by Dawnbreak Reclaimer. */
    public UUID dawnbreakReclaimerChosenOwnCardId;

    public enum DawnbreakReclaimerChoiceStage {
        OPPONENT_CARD,
        CONTROLLER_CARD,
        READY
    }

    public record DawnbreakReclaimerContext(UUID opponentCardId, UUID opponentPlayerId,
                                             UUID controllerCardId,
                                             DawnbreakReclaimerChoiceStage stage) {
    }
    /**
     * As-enters graveyard exile choice. When set,
     * {@code GraveyardChoiceHandlerService.handleMultipleCardsChosen} exiles the chosen cards
     * tracked with the entering permanent and then resumes the entry by running its ETB triggers,
     * instead of pushing a new stack entry. Set by
     * {@code BattlefieldEntryService.handleCreatureEnteredBattlefield}.
     */
    public AsEntersGraveyardExileContext asEntersExile;
    /** As-enters choice that moves two opponent-owned exiled cards to their owners' graveyards. */
    public AsEntersOpponentExileToGraveyardContext asEntersOpponentExileToGraveyard;
    public MilledCreatureExileContext milledCreatureExile;

    /**
     * An as-enters graveyard exile choice asked before the permanent enters: the paused {@code entryRequest}, the
     * +1/+1 counters it enters with per exiled card, and the counter types its controller chooses among for each
     * exiled card.
     */
    public record AsEntersGraveyardExileContext(BattlefieldEntryRequest entryRequest, UUID controllerId,
                                                int countersPerCard, List<CounterType> counterTypes) {
        public AsEntersGraveyardExileContext {
            counterTypes = List.copyOf(counterTypes);
        }

        public AsEntersGraveyardExileContext deepCopy() {
            return new AsEntersGraveyardExileContext(entryRequest.deepCopy(), controllerId, countersPerCard,
                    counterTypes);
        }
    }

    /**
     * Ulamog's Despoiler's as-enters exile choice asked before it enters: the paused {@code entryRequest} and the
     * +1/+1 counters it enters with if two cards are put into graveyards.
     */
    public record AsEntersOpponentExileToGraveyardContext(BattlefieldEntryRequest entryRequest, UUID controllerId,
                                                           int counterCount) {
        public AsEntersOpponentExileToGraveyardContext deepCopy() {
            return new AsEntersOpponentExileToGraveyardContext(entryRequest.deepCopy(), controllerId, counterCount);
        }
    }

    public record ExileMatchingCardsFromGraveyardAndLibraryContext(UUID controllerId, CardPredicate filter) {
    }

    public record MilledCreatureExileContext(List<UUID> eligibleCardIds, List<UUID> chosenCardIds) {
        public MilledCreatureExileContext {
            eligibleCardIds = List.copyOf(eligibleCardIds);
            chosenCardIds = chosenCardIds == null ? null : List.copyOf(chosenCardIds);
        }
    }

}
