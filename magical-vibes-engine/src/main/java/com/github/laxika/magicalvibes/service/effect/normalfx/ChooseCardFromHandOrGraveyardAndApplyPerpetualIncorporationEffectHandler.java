package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardFromHandOrGraveyardAndApplyPerpetualIncorporationEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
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
public class ChooseCardFromHandOrGraveyardAndApplyPerpetualIncorporationEffectHandler
        implements ChosenCardsEffectHandlerBean {

    private final PredicateEvaluationService predicateEvaluationService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChooseCardFromHandOrGraveyardAndApplyPerpetualIncorporationEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var incorporation = (ChooseCardFromHandOrGraveyardAndApplyPerpetualIncorporationEffect) effect;
        List<Card> choices = new ArrayList<>();
        addMatchingCards(gameData.playerHands.getOrDefault(entry.getControllerId(), List.of()), choices,
                incorporation, gameData, entry.getControllerId());
        addMatchingCards(gameData.playerGraveyards.getOrDefault(entry.getControllerId(), List.of()), choices,
                incorporation, gameData, entry.getControllerId());
        if (choices.isEmpty()) {
            return;
        }

        interactionHandlerRegistry.begin(gameData, PendingInteraction.CardPick.one(
                entry.getControllerId(), choices,
                GameText.plain("Choose an instant or sorcery card in your hand or graveyard. It perpetually incorporates "
                        + incorporation.manaCost() + " and gains a draw ability."),
                new CardChoiceContext.ForEffect(incorporation)));
    }

    @Override
    public Epilogue completeCards(GameData gameData, StackEntry entry, Player player, CardEffect effect,
                                  List<Card> cards) {
        var incorporation = (ChooseCardFromHandOrGraveyardAndApplyPerpetualIncorporationEffect) effect;
        UUID chosenId = cards.getFirst().getId();
        gameData.perpetualManaCostIncreases.merge(
                chosenId, new ManaCost(incorporation.manaCost()), ManaCost::increasedBy);
        gameData.grantPerpetualAbility(chosenId,
                new TriggeredAbility(Triggers.youCastThisSpell(), incorporation.selfCastAbility()));
        return Epilogue.FINISH;
    }

    private void addMatchingCards(List<Card> source, List<Card> choices,
                                  ChooseCardFromHandOrGraveyardAndApplyPerpetualIncorporationEffect incorporation,
                                  GameData gameData, UUID controllerId) {
        for (Card card : source) {
            if (predicateEvaluationService.matchesCardPredicate(
                    card, incorporation.cardFilter(), null, gameData, controllerId)) {
                choices.add(card);
            }
        }
    }
}
