package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.service.OutsideGameCards;

import java.util.List;
import java.util.UUID;

/**
 * The question of a cast stopped before paying anything that the active interaction asks: {@code cast} the stopped
 * cast, {@code step} what is asked (a {@link CastStep} name, or {@link #COUNTER_TYPE}, {@link #COUNTER_ORDER}, {@link #TARGET_GROUP},
 * {@link #ALTERNATIVE_COST}, {@link #COST_OBJECT}, {@link #GRAVEYARD_TARGETS} or {@link #DEATH_REPLACEMENT} for a question a cast stops for outside
 * its steps), and {@code cancellable} whether its caster may give the cast up now ({@link CastSessionService#cancel}):
 * not a cast an effect makes them make if able ({@link CastSource.ResolutionCast#mustCast}), nor one asking another
 * player to help pay ({@link CastStep#ASSIST}), nor one waiting on its
 * graveyard targets or a death replacement, whose questions hold state of their own. Read from the interaction and the
 * cast it holds alone, so it adds no state.
 */
public record StoppedCastQuestion(GameData.SpellCastReplay cast, String step, boolean cancellable) {

    /** The kind of counter a counter-removal cost removes next. */
    public static final String COUNTER_TYPE = "COUNTER_TYPE";
    /** The order of the replacements of the counters an additional cost puts (CR 616.1). */
    public static final String COUNTER_ORDER = "COUNTER_ORDER";
    /** Which "up to one target [quality] card" a graveyard card that fits several is chosen for (CR 601.2c). */
    public static final String TARGET_GROUP = "TARGET_GROUP";
    /** Which cost a cast an effect makes while it resolves pays (CR 601.2b, 118.9a). */
    public static final String ALTERNATIVE_COST = "ALTERNATIVE_COST";
    /** The object an unnamed single cost of a cast announced in full takes (CR 601.2b). */
    public static final String COST_OBJECT = "COST_OBJECT";
    /** The graveyard targets a cast asks for before it pays (CR 601.2c). */
    public static final String GRAVEYARD_TARGETS = "GRAVEYARD_TARGETS";
    /** A death replacement of a permanent the cast sacrifices, asked before it pays (CR 616.1). */
    public static final String DEATH_REPLACEMENT = "DEATH_REPLACEMENT";

    /** The question of a stopped cast {@code gameData}'s active interaction asks, or {@code null} when it asks none. */
    public static StoppedCastQuestion of(GameData gameData) {
        PendingInteraction asked = gameData.interaction.activeInteraction();
        if (asked == null) {
            return null;
        }
        StoppedCastQuestion question = switch (asked) {
            case PendingInteraction.ColorChoice choice -> ofChoice(choice.context());
            case PendingInteraction.XValueChoice x -> x.castStep() != null ? of(x.castStep().cast(),
                    x.castStep().step().name()) : x.distribution() != null ? ofChoice(x.distribution()) : null;
            case PendingInteraction.PermanentChoice choice -> ofPermanentChoice(choice.context() != null
                    ? choice.context() : gameData.interaction.permanentChoiceContext());
            case PendingInteraction.MultiPermanentChoice choice -> switch (choice.context()) {
                case MultiPermanentChoiceContext.CastStepCosts costs -> of(costs.cast(), CastStep.COSTS.name());
                case MultiPermanentChoiceContext.CastStepConvoke convoke ->
                        of(convoke.cast(), CastStep.CONVOKE.name());
                case MultiPermanentChoiceContext.CastStepDivision division ->
                        of(division.targets().cast(), CastStep.TARGETS.name());
                case MultiPermanentChoiceContext.FreeCastTargetGroup group -> ofPermanentChoice(group.progress());
                case null, default -> null;
            };
            case PendingInteraction.DiscardChoice discard -> discard.followUp().castCostReplay() == null ? null
                    : of(discard.followUp().castCostReplay(), COST_OBJECT);
            case PendingInteraction.MultiGraveyardChoice ignored -> ofGraveyardChoice(gameData);
            case PendingInteraction.GraveyardChoice ignored -> ofGraveyardChoice(gameData);
            default -> null;
        };
        if (question == null && gameData.pendingDeathReplacementChoiceReplay instanceof GameData.SpellCastReplay cast
                && cast.player().getId().equals(asked.decidingPlayerId())) {
            return new StoppedCastQuestion(cast, DEATH_REPLACEMENT, false);
        }
        return question;
    }

    private static StoppedCastQuestion of(GameData.SpellCastReplay cast, String step) {
        CastSource source = cast.castSource();
        boolean mustCast = source != null && source.resolution() != null && source.resolution().mustCast();
        return new StoppedCastQuestion(cast, step, !mustCast);
    }

    private static StoppedCastQuestion ofChoice(ChoiceContext context) {
        return switch (context) {
            // The player helping to pay can't give up another player's cast; they may pay nothing.
            case ChoiceContext.CastStepChoice step when step.asksAssistingPlayer() ->
                    new StoppedCastQuestion(step.cast(), step.step().name(), false);
            case ChoiceContext.CastStepChoice step -> of(step.cast(), step.step().name());
            case ChoiceContext.CastCounterTypeChoice counter -> of(counter.cast(), COUNTER_TYPE);
            case ChoiceContext.CastTargetGroupChoice group -> of(group.cast(), TARGET_GROUP);
            case ChoiceContext.PlannedCountersOrder order
                    when order.then() instanceof ChoiceContext.AfterPlannedCounters.CastCost cost ->
                    of(cost.cast(), COUNTER_ORDER);
            case ChoiceContext.CastAlternativeCostChoice cost -> of(cost.cast(), ALTERNATIVE_COST);
            case ChoiceContext.CounterDistributionAssignment division
                    when division.spellCast() instanceof PermanentChoiceContext.CastStepTargets targets ->
                    of(targets.cast(), CastStep.TARGETS.name());
            case null, default -> null;
        };
    }

    private static StoppedCastQuestion ofPermanentChoice(PermanentChoiceContext context) {
        return switch (context) {
            case PermanentChoiceContext.CastStepTargets targets -> of(targets.cast(), CastStep.TARGETS.name());
            case PermanentChoiceContext.FreeCastTargets progress
                    when progress.castChoice() instanceof PermanentChoiceContext.CastStepTargets targets ->
                    of(targets.cast(), CastStep.TARGETS.name());
            case PermanentChoiceContext.CastCostChoice cost -> of(cost.cast(), COST_OBJECT);
            case null, default -> null;
        };
    }

    private static StoppedCastQuestion ofGraveyardChoice(GameData gameData) {
        var operation = gameData.graveyardTargetOperation;
        if (operation.castCostCards != null) {
            return of(operation.castCostCards.cast(), operation.castCostCards.step().name());
        }
        return operation.stoppedCast == null ? null
                : new StoppedCastQuestion(operation.stoppedCast, GRAVEYARD_TARGETS, false);
    }

    /**
     * The spell the cast casts as it stands: the face it is cast as once that face is announced (an Adventure, a modal
     * double-faced card's back face, a card cast transformed; CR 712.8b, 716.3), else its card; {@code null} when its
     * card can't be found.
     */
    public Card spell(GameData gameData) {
        Card card = physicalCard(gameData);
        if (card == null) {
            return null;
        }
        CastRequest request = cast.request();
        SpellFace face = SpellFace.CARD;
        if (request.isOpen(CastStep.FACE)) {
            return card;
        } else if (request.adventure()) {
            face = SpellFace.ADVENTURE;
        } else if (request.prototyped()) {
            face = SpellFace.PROTOTYPED;
        } else if (card.isModalDoubleFaced() && request.xValue() == 1) {
            face = SpellFace.BACK_FACE;
        } else if (cast.castSource() != null && cast.castSource().resolution() != null
                && cast.castSource().resolution().castsTransformed()) {
            face = SpellFace.TRANSFORMED;
        }
        Card characteristics = CastAnnouncer.characteristics(card, face);
        return characteristics != null ? characteristics : card;
    }

    /**
     * The card the cast casts, back where it was while the cast is stopped: in a hand, a library, a graveyard, exile,
     * a command zone or outside the game, or held revealed by its source; {@code null} when it is in none.
     */
    public Card physicalCard(GameData gameData) {
        UUID cardId = cast.castCardId();
        if (cardId == null) {
            return null;
        }
        if (cast.castSource() instanceof CastSource.Revealed revealed) {
            return revealed.card();
        }
        ExiledCardEntry exiled = gameData.findExiledCard(cardId);
        if (exiled != null) {
            return exiled.card();
        }
        for (UUID playerId : gameData.orderedPlayerIds) {
            for (List<Card> zone : List.of(gameData.playerHands.getOrDefault(playerId, List.of()),
                    gameData.playerGraveyards.getOrDefault(playerId, List.of()),
                    gameData.playerCommandZones.getOrDefault(playerId, List.of()),
                    gameData.playerDecks.getOrDefault(playerId, List.of()),
                    OutsideGameCards.view(gameData, playerId))) {
                for (Card card : zone) {
                    if (cardId.equals(card.getId())) {
                        return card;
                    }
                }
            }
        }
        return null;
    }
}
