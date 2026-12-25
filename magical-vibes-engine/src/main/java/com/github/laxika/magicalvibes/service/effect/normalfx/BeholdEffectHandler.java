package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.BeholdEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Beholds (CR 701.4a) as a {@link StepKind#BEHOLD} step: it records nothing as it begins, and the choice's answer
 * records the beheld card or permanent before the next step resolves; with nothing to behold the step stays empty.
 */
@Component
@RequiredArgsConstructor
public class BeholdEffectHandler implements ChosenCardsEffectHandlerBean {

    private final GameLogService gameLogService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return BeholdEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        BeholdEffect behold = (BeholdEffect) effect;
        entry.recordStep(StepKind.BEHOLD, StepOutcome.NONE);
        List<Card> choices = matchingObjects(gameData, entry.getControllerId(), behold.subtype());
        if (choices.isEmpty()) {
            return;
        }

        String subtypeName = behold.subtype().getDisplayName();
        interactionHandlerRegistry.begin(gameData, PendingInteraction.CardPick.one(
                entry.getControllerId(), choices,
                GameText.plain("Choose a " + subtypeName + " you control or reveal a " + subtypeName
                        + " card from your hand to behold it."), new CardChoiceContext.ForEffect(behold)));
    }

    @Override
    public Epilogue completeCards(GameData gameData, StackEntry entry, Player player, CardEffect effect,
                                  List<Card> cards) {
        UUID playerId = player.getId();
        UUID chosenCardId = cards.getFirst().getId();
        CardSubtype subtype = ((BeholdEffect) effect).subtype();
        Permanent chosenPermanent = findMatchingPermanent(gameData, playerId, chosenCardId, subtype);
        Card chosenHandCard = chosenPermanent == null
                ? findMatchingHandCard(gameData, playerId, chosenCardId, subtype) : null;
        if (chosenPermanent == null && chosenHandCard == null) {
            return Epilogue.FINISH;
        }

        String playerName = gameData.playerIdToName.get(playerId);
        gameLogService.append(gameData, chosenPermanent != null
                ? GameLog.textCardText(playerName + " chooses ", chosenPermanent.getCard(), " to behold it.")
                : GameLog.textCardText(playerName + " reveals ", chosenHandCard, " from their hand to behold it."));
        // Beheld as it was chosen, whatever happens to it later (CR 701.4b).
        entry.recordStep(StepKind.BEHOLD, new StepOutcome(1, List.of(chosenCardId), List.of(playerId)));
        return Epilogue.FINISH;
    }

    private List<Card> matchingObjects(GameData gameData, UUID playerId, CardSubtype subtype) {
        List<Card> objects = new ArrayList<>();
        PermanentHasSubtypePredicate permanentPredicate = new PermanentHasSubtypePredicate(subtype);
        for (Permanent permanent : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
            if (predicateEvaluationService.matchesPermanentPredicate(gameData, permanent, permanentPredicate)) {
                objects.add(permanent.getCard());
            }
        }
        CardSubtypePredicate cardPredicate = new CardSubtypePredicate(subtype);
        for (Card card : gameData.playerHands.getOrDefault(playerId, List.of())) {
            if (predicateEvaluationService.matchesCardPredicate(
                    card, cardPredicate, card.getId(), gameData, playerId)) {
                objects.add(card);
            }
        }
        return objects;
    }

    private Permanent findMatchingPermanent(GameData gameData, UUID playerId, UUID cardId,
                                            CardSubtype subtype) {
        PermanentHasSubtypePredicate predicate = new PermanentHasSubtypePredicate(subtype);
        for (Permanent permanent : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
            if (permanent.getCard().getId().equals(cardId)
                    && predicateEvaluationService.matchesPermanentPredicate(gameData, permanent, predicate)) {
                return permanent;
            }
        }
        return null;
    }

    private Card findMatchingHandCard(GameData gameData, UUID playerId, UUID cardId,
                                      CardSubtype subtype) {
        CardSubtypePredicate predicate = new CardSubtypePredicate(subtype);
        for (Card card : gameData.playerHands.getOrDefault(playerId, List.of())) {
            if (card.getId().equals(cardId)
                    && predicateEvaluationService.matchesCardPredicate(
                    card, predicate, card.getId(), gameData, playerId)) {
                return card;
            }
        }
        return null;
    }
}
