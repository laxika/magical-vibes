package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureCardInHandOrCreatureYouControlAndApplyPerpetualPowerToughnessEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ChooseCreatureCardInHandOrCreatureYouControlAndApplyPerpetualPowerToughnessEffectHandler
        implements ChosenCardsEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChooseCreatureCardInHandOrCreatureYouControlAndApplyPerpetualPowerToughnessEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var boost = (ChooseCreatureCardInHandOrCreatureYouControlAndApplyPerpetualPowerToughnessEffect) effect;
        UUID playerId = entry.getControllerId();
        List<Card> choices = matchingObjects(gameData, playerId);
        if (choices.isEmpty()) {
            return;
        }

        interactionHandlerRegistry.begin(gameData, PendingInteraction.CardPick.one(playerId, choices,
                GameText.plain("Choose a creature card in your hand or a creature you control. It perpetually gets +"
                        + boost.powerBoost() + "/+" + boost.toughnessBoost() + "."),
                new CardChoiceContext.ForEffect(boost)));
    }

    @Override
    public Epilogue completeCards(GameData gameData, StackEntry entry, Player player, CardEffect effect,
                                  List<Card> cards) {
        var boost = (ChooseCreatureCardInHandOrCreatureYouControlAndApplyPerpetualPowerToughnessEffect) effect;
        UUID playerId = player.getId();
        UUID chosenCardId = cards.getFirst().getId();
        for (Permanent permanent : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
            if (permanent.getCard().getId().equals(chosenCardId)
                    && gameQueryService.isCreature(gameData, permanent)
                    && !gameQueryService.cantBeChosen(gameData, permanent)) {
                PerpetualCardPowerToughnessSupport.remember(
                        gameData, permanent.getOriginalCard(), boost.powerBoost(), boost.toughnessBoost());
                return Epilogue.FINISH;
            }
        }

        CardTypePredicate creature = new CardTypePredicate(CardType.CREATURE);
        for (Card card : gameData.playerHands.getOrDefault(playerId, List.of())) {
            if (card.getId().equals(chosenCardId)
                    && predicateEvaluationService.matchesCardPredicate(
                    card, creature, card.getId(), gameData, playerId)) {
                PerpetualCardPowerToughnessSupport.remember(
                        gameData, card, boost.powerBoost(), boost.toughnessBoost());
                return Epilogue.FINISH;
            }
        }
        return Epilogue.FINISH;
    }

    private List<Card> matchingObjects(GameData gameData, UUID playerId) {
        List<Card> objects = new ArrayList<>();
        for (Permanent permanent : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
            if (gameQueryService.isCreature(gameData, permanent) && !gameQueryService.cantBeChosen(gameData, permanent)) {
                objects.add(permanent.getCard());
            }
        }

        CardTypePredicate creature = new CardTypePredicate(CardType.CREATURE);
        for (Card card : gameData.playerHands.getOrDefault(playerId, List.of())) {
            if (predicateEvaluationService.matchesCardPredicate(
                    card, creature, card.getId(), gameData, playerId)) {
                objects.add(card);
            }
        }
        return objects;
    }
}
