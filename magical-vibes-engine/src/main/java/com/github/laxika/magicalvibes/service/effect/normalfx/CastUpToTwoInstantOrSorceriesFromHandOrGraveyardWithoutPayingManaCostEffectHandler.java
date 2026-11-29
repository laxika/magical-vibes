package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CastUpToTwoInstantOrSorceriesFromHandOrGraveyardWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Resolves Invoke Calamity's single hand-and-graveyard spell selection. */
@Component
@RequiredArgsConstructor
public class CastUpToTwoInstantOrSorceriesFromHandOrGraveyardWithoutPayingManaCostEffectHandler
        implements NormalEffectHandlerBean {

    public static final int MAX_TOTAL_MANA_VALUE = 6;

    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CastUpToTwoInstantOrSorceriesFromHandOrGraveyardWithoutPayingManaCostEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        List<Card> eligible = new ArrayList<>();
        addEligible(gameData, eligible, gameData.playerHands.get(controllerId), true);
        addEligible(gameData, eligible, gameData.playerGraveyards.get(controllerId), false);
        if (eligible.isEmpty()) {
            return;
        }

        interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.InvokeCalamityCastChoice(
                        controllerId, eligible.stream().map(Card::getId).toList()));
    }

    private static void addEligible(GameData gameData, List<Card> eligible, List<Card> cards, boolean fromHand) {
        if (cards == null) {
            return;
        }
        for (Card card : cards) {
            if (isEligible(gameData, card) && (!fromHand || !card.isCastOnlyFromGraveyard())) {
                eligible.add(card);
            }
        }
    }

    /**
     * Whether {@code card} can be chosen: an instant or sorcery card that can be cast as a spell
     * within the limit. Only the half of a split card being cast counts (CR 709.3a), and the half is
     * chosen as it is cast, so its cheapest half must fit.
     */
    public static boolean isEligible(GameData gameData, Card card) {
        return (card.hasType(CardType.INSTANT) || card.hasType(CardType.SORCERY))
                && gameData.smallestSpellManaValueOf(card) <= MAX_TOTAL_MANA_VALUE;
    }
}
