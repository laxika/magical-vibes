package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DelayedReferents;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.ResolutionResults;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;

import java.util.List;
import java.util.UUID;

/**
 * Registers the delayed triggered ability that returns exiled cards when a step begins ("return it to the battlefield
 * at the beginning of the next end step", "at the beginning of your next upkeep"; CR 603.7a). The ability goes on the
 * stack as the step begins; the return, and the player's choices in it (what the returning permanent attacks, what an
 * Aura enchants), happen as it resolves.
 *
 * <p>{@link #returnAtNext} makes an ordinary delayed ability about the exiled cards, each bound to the exile it is in
 * as the ability is made, whose effects read them as {@code Subjects.cardsThisWay(StepKind.EXILE)}
 * ({@code PutCardsOntoBattlefieldEffect} over them): a card that has left that exile is a new object the ability
 * doesn't return (CR 603.7c, 400.7); {@link #exiledNow} binds them, also for the until-leaves return abilities. A
 * return "tapped and attacking" is {@code PutCardsOntoBattlefieldEffect.enteringTappedAndAttacking()}, and what follows
 * it reads the returned permanent ({@code Subjects.returnedThisResolution()}, {@code AmountThisWay.returnedToughness()}).
 */
public final class PendingExileReturns {

    private PendingExileReturns() {
    }

    /**
     * Makes the delayed ability of the resolving {@code sourceCard}, controlled by {@code controllerId}, that does
     * {@code effects} to the exiled {@code cards} the next time the step {@code moment} begins: of the player
     * {@code timingPlayerId} ("at the beginning of your next upkeep", "that player's next end step"), or of any player
     * when {@code null}. Each card is bound to the exile it is in now; a card that isn't in exile (a token ceased to
     * exist, a replacement put it elsewhere) is left out, and with none left no ability is made. The ability is about
     * the cards after the turn {@code afterTurn} when it isn't {@code -1}.
     */
    public static void returnAtNext(GameData gameData, UUID controllerId, Card sourceCard, List<Card> cards,
                                    StepTrigger.Moment moment, UUID timingPlayerId, int afterTurn,
                                    CardEffect... effects) {
        ResolutionResults exiled = exiledNow(gameData, cards);
        if (exiled == null) {
            return;
        }
        DelayedReferents referents = DelayedReferents.cards(exiled.outcome(StepKind.EXILE).objectIds())
                .withStepResults(exiled);
        if (afterTurn >= 0) {
            referents = referents.afterTurn(afterTurn);
        }
        ActivePlayer player = ActivePlayer.ANY;
        UUID timedPlayerId = null;
        if (timingPlayerId != null) {
            if (timingPlayerId.equals(controllerId)) {
                player = ActivePlayer.YOU;
            } else {
                player = ActivePlayer.CHOSEN_PLAYER;
                timedPlayerId = timingPlayerId;
            }
        }
        gameData.temporaryGlobalTriggeredAbilities.add(TemporaryGlobalTriggeredAbility.atNextStep(controllerId,
                sourceCard, new TriggeredAbility(new StepTrigger(moment, player), effects), null, null,
                timedPlayerId, referents));
    }

    /**
     * What an ability about the exiled {@code cards} reads as {@code Subjects.cardsThisWay(StepKind.EXILE)}: each of
     * them that is in exile now, bound to that exile stay, so a card that leaves it is a new object the ability doesn't
     * affect (CR 603.7c, 400.7). A card that isn't in exile (a token ceased to exist, a replacement put it elsewhere) is
     * left out; {@code null} when none is in exile.
     */
    public static ResolutionResults exiledNow(GameData gameData, List<Card> cards) {
        List<UUID> exiledIds = cards.stream()
                .map(Card::getId)
                .filter(id -> gameData.findExiledCard(id) != null)
                .distinct()
                .toList();
        if (exiledIds.isEmpty()) {
            return null;
        }
        List<MovedCard> bound = exiledIds.stream()
                .map(id -> gameData.boundToStay(new MovedCard(id, id, Zone.EXILE, null)))
                .toList();
        return ResolutionResults.EMPTY.withOutcome(StepKind.EXILE, StepOutcome.ofObjects(exiledIds, List.of(), bound));
    }

    /** The step trigger moment of the step {@code step} a return waits for. */
    public static StepTrigger.Moment momentOf(TurnStep step) {
        return switch (step) {
            case UPKEEP -> StepTrigger.Moment.UPKEEP;
            case BEGINNING_OF_COMBAT -> StepTrigger.Moment.BEGINNING_OF_COMBAT;
            case DECLARE_ATTACKERS -> StepTrigger.Moment.DECLARE_ATTACKERS;
            case END_STEP -> StepTrigger.Moment.END_STEP;
            default -> throw new IllegalStateException("No delayed ability waits for the step " + step);
        };
    }
}
