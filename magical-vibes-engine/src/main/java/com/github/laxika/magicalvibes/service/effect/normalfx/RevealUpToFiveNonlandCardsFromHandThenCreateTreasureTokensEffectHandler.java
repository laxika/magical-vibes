package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.RevealUpToFiveNonlandCardsFromHandThenCreateTreasureTokensEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RevealUpToFiveNonlandCardsFromHandThenCreateTreasureTokensEffectHandler
        implements ChosenCardsEffectHandlerBean {

    private static final int MAX_REVEALED_CARDS = 5;

    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final CardRevealService cardRevealService;
    private final PermanentControlSupport permanentControlSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RevealUpToFiveNonlandCardsFromHandThenCreateTreasureTokensEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        List<Card> nonlandCards = gameData.playerHands.getOrDefault(controllerId, List.of()).stream()
                .filter(card -> !card.hasType(CardType.LAND))
                .toList();

        if (nonlandCards.isEmpty()) {
            entry.setEventValue(0);
            return;
        }

        interactionHandlerRegistry.begin(gameData,
                PendingInteraction.CardPick.upTo(Math.min(MAX_REVEALED_CARDS, nonlandCards.size()), controllerId,
                        nonlandCards, GameText.plain("Choose up to " + MAX_REVEALED_CARDS
                                + " cards to reveal from your hand for " + entry.getCard().getName() + "."),
                        new CardChoiceContext.ForEffect(effect)));
    }

    @Override
    public Epilogue completeCards(GameData gameData, StackEntry entry, Player player, CardEffect effect,
                                  List<Card> cards) {
        cardRevealService.revealChosenHandCards(gameData, player.getId(), cards);
        int treasures = cards.stream()
                .collect(Collectors.groupingBy(gameData::manaValueOf, Collectors.counting()))
                .values().stream()
                .filter(count -> count > 1)
                .mapToInt(Long::intValue)
                .sum();
        if (treasures > 0) {
            entry.getCreatedPermanentIds().addAll(permanentControlSupport.applyCreateToken(gameData, player.getId(),
                    CreateTokenEffect.ofTreasureToken(treasures), entry.getCard().getSetCode()));
        }
        return Epilogue.FINISH;
    }
}
