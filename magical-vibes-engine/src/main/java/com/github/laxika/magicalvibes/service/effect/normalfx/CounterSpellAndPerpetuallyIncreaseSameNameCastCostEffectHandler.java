package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CounterSpellAndPerpetuallyIncreaseSameNameCastCostEffect;
import com.github.laxika.magicalvibes.service.cast.PerpetualCardCastCostSupport;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Resolves Teferi's Contingency's counter and same-name perpetual tax. */
@Component
@RequiredArgsConstructor
public class CounterSpellAndPerpetuallyIncreaseSameNameCastCostEffectHandler
        implements NormalEffectHandlerBean {

    private final CounterSupport counterSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CounterSpellAndPerpetuallyIncreaseSameNameCastCostEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID targetCardId = entry.getTargetId();
        if (targetCardId == null) {
            return;
        }

        StackEntry targetEntry = gameData.stack.stream()
                .filter(stackEntry -> stackEntry.isIdentifiedBy(targetCardId))
                .findFirst()
                .orElse(null);
        if (targetEntry == null || targetEntry.getCard() == null) {
            return;
        }

        // A face-down spell has no name, so no card has the same name (CR 708.4, 201.2a).
        List<String> spellNames = CardNames.of(CastingPermissionService.spellAsEffectsSeeIt(targetEntry).getCard());
        UUID spellControllerId = targetEntry.getControllerId();
        StackEntry counterableTarget = counterSupport.findCounterTarget(gameData, targetCardId, entry);
        if (counterableTarget != null) {
            counterSupport.counterSpell(gameData, entry, counterableTarget);
        }

        CounterSpellAndPerpetuallyIncreaseSameNameCastCostEffect taxEffect =
                (CounterSpellAndPerpetuallyIncreaseSameNameCastCostEffect) effect;
        rememberMatchingCards(gameData, spellControllerId, spellNames, taxEffect.amount());
    }

    private void rememberMatchingCards(GameData gameData, UUID playerId, List<String> names, int amount) {
        rememberMatchingCards(gameData, gameData.playerGraveyards.get(playerId), names, amount);
        rememberMatchingCards(gameData, gameData.playerHands.get(playerId), names, amount);
        rememberMatchingCards(gameData, gameData.playerDecks.get(playerId), names, amount);
    }

    private void rememberMatchingCards(GameData gameData, List<Card> cards, List<String> names, int amount) {
        if (cards == null) {
            return;
        }
        for (Card card : cards) {
            if (CardNames.share(names, CardNames.of(card))) {
                PerpetualCardCastCostSupport.rememberIncrease(gameData, card, amount);
            }
        }
    }
}
