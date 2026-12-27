package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardsEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;

import java.util.List;
import java.util.UUID;

/**
 * What becomes of the cards a player chooses among their own hand for a {@link ChooseCardEffect}, read from the steps
 * that follow it: whether the player wants their best card chosen ("you may put a creature card from your hand onto the
 * battlefield") or the one they miss least.
 */
public final class ChosenCardUse {

    private ChosenCardUse() {
    }

    /**
     * The cards of {@code pick} the AI may choose: all of them, but of the spells an effect lets it cast one at a time
     * without paying their mana costs, only those it hasn't chosen yet. One it chose is offered again when its cast
     * wasn't completed, and would fail again.
     */
    public static List<Card> choosable(PendingInteraction.CardPick pick) {
        return pick.context() instanceof CardChoiceContext.ForEffect(CastCardsWithoutPayingManaCostEffect cast)
                ? pick.cards().stream().filter(card -> !cast.chosenCardIds().contains(card.getId())).toList()
                : pick.cards();
    }

    /** Whether {@code choice} is a {@link ChooseCardEffect}'s of a card in the player's own hand. */
    public static boolean isCardChoiceStep(PendingInteraction.HandChoice choice) {
        return choice instanceof PendingInteraction.HandCardPick pick && pick.isFromOwnHand()
                && pick.context() instanceof CardChoiceContext.ForEffect(ChooseCardEffect ignored);
    }

    /**
     * The {@link ChooseCardEffect} that waits for the cards the open list choice asks for, or {@code null} when that
     * choice is another effect's or no resolving effect's.
     */
    public static ChooseCardEffect cardChoiceStep(GameData gameData) {
        return gameData.openCardPicks() != null
                && gameData.pendingEffectResolutionEntry.getEffectsToResolve()
                .get(gameData.pendingEffectResolutionIndex) instanceof ChooseCardEffect choose ? choose : null;
    }

    /** Whether the player answering {@code choice} gets the most from choosing their best card. */
    public static boolean wantsBestCard(GameData gameData, PendingInteraction.HandChoice choice) {
        return isCardChoiceStep(choice) && !givesUpChosen(gameData.pendingEffectResolutionEntry, choice.playerId());
    }

    /**
     * The cards {@code choice}'s player chooses from the list a {@link ChooseCardEffect} shows them, the same ones in a
     * simulated game as in the real one.
     */
    public static List<UUID> chosenFromList(GameData gameData, PendingInteraction.MultiGraveyardChoice choice,
                                            GameQueryService gameQueryService) {
        return new MultiGraveyardChoiceAiStrategy().cardsToChoose(choice,
                new AiInteractionContext(gameData, gameData.id, choice.playerId(), gameQueryService, null));
    }

    /**
     * Whether what {@code chooserId} chooses is lost to them: the next step of {@code resolving} discards it, or another
     * player's effect lets that player cast it.
     */
    static boolean givesUpChosen(StackEntry resolving, UUID chooserId) {
        return resolving != null
                && (nextStepDiscardsChosen(resolving) || othersMayCastChosen(resolving, chooserId));
    }

    /** Whether the next step of {@code resolving} puts the cards onto the battlefield under their chooser's control. */
    static boolean entersUnderItsChooser(StackEntry resolving) {
        List<CardEffect> effects = resolving.getEffectsToResolve();
        int next = resolving.getResolvingEffectIndex() + 1;
        return next > 0 && next < effects.size()
                && effects.get(next - 1) instanceof ChooseCardEffect choose && choose.chooser() != null
                && effects.get(next) instanceof PutCardsOntoBattlefieldEffect put
                && put.cards() instanceof CardSubject.CardsThisWay thisWay && thisWay.kind() == StepKind.CHOOSE
                && (put.controller() instanceof PlayerSubject.ItsChooser
                        || choose.choosers() == null && choose.chooser().equals(put.controller()));
    }

    /** Whether the step after the resolving card choice discards the chosen cards ("each player discards ..."). */
    private static boolean nextStepDiscardsChosen(StackEntry resolving) {
        List<CardEffect> effects = resolving.getEffectsToResolve();
        int next = resolving.getResolvingEffectIndex() + 1;
        return next > 0 && next < effects.size()
                && effects.get(next) instanceof DiscardCardsEffect discard
                && discard.cards() instanceof CardSubject.CardsThisWay thisWay
                && thisWay.kind() == StepKind.CHOOSE;
    }

    /** Whether a later step of another player's resolving effect lets that player cast from among the chosen cards. */
    private static boolean othersMayCastChosen(StackEntry resolving, UUID chooserId) {
        List<CardEffect> effects = resolving.getEffectsToResolve();
        int next = resolving.getResolvingEffectIndex() + 1;
        return !chooserId.equals(resolving.getControllerId()) && next > 0 && next < effects.size()
                && effects.subList(next, effects.size()).stream()
                .anyMatch(effect -> effect instanceof CastCardsWithoutPayingManaCostEffect cast
                        && cast.cards() instanceof CardSubject.CardsThisWay thisWay
                        && thisWay.kind() == StepKind.CHOOSE);
    }
}
