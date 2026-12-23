package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CounterSpellAndDiscardSplicedNamesEffect;
import com.github.laxika.magicalvibes.service.CardRevealService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link CounterSpellAndDiscardSplicedNamesEffect}: counters the target spell, then its
 * controller reveals their hand and discards every card sharing a name with a card spliced onto that
 * spell. The spliced names were recorded at cast time in {@link GameData#spellCastSplicedNames}.
 */
@Component
@RequiredArgsConstructor
public class CounterSpellAndDiscardSplicedNamesEffectHandler implements NormalEffectHandlerBean {

    private final CounterSupport counterSupport;
    private final CardRevealService cardRevealService;
    private final PlayerInteractionSupport playerInteractionSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CounterSpellAndDiscardSplicedNamesEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID targetCardId = entry.getTargetId();
        if (targetCardId == null) {
            return;
        }
        StackEntry targetEntry = counterSupport.findCounterTargetIgnoringCounterability(gameData, targetCardId, entry);
        if (targetEntry == null) {
            return;
        }

        UUID controllerId = targetEntry.getControllerId();
        List<String> splicedNames = gameData.getSpellCastSplicedNames(targetEntry.getTargetableId());
        if (counterSupport.findCounterTarget(gameData, targetCardId, entry) != null) {
            counterSupport.counterSpell(gameData, entry, targetEntry);
        }
        gameData.clearSpellCastSplicedNames(targetEntry.getTargetableId());

        if (controllerId == null) {
            return;
        }

        cardRevealService.revealHandToAllPlayers(gameData, controllerId);

        List<Card> hand = gameData.playerHands.get(controllerId);
        if (hand == null || hand.isEmpty()) {
            return;
        }
        List<Card> toDiscard = new ArrayList<>();
        for (Card card : hand) {
            if (splicedNames.stream().anyMatch(card::hasName)) {
                toDiscard.add(card);
            }
        }
        gameData.discardCausedByOpponent = !controllerId.equals(entry.getControllerId());
        playerInteractionSupport.discardCards(gameData, controllerId, toDiscard);
    }
}
