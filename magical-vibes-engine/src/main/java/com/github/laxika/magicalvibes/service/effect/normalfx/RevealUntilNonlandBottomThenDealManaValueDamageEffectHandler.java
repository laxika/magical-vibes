package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.service.effect.ReflexiveAbilitySupport;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.RevealUntilNonlandBottomThenDealManaValueDamageEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import java.util.ArrayList;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RevealUntilNonlandBottomThenDealManaValueDamageEffectHandler implements NormalEffectHandlerBean {

    private final DamageSupport damageSupport;
    private final TriggeredAbilityStackService triggeredAbilityStackService;
    private final GameLogService gameLogService;
    private final GameOutcomeService gameOutcomeService;
    private final LibraryRevealSupport libraryRevealSupport;

    /** "When you reveal a nonland card this way, [this] deals damage equal to that card's mana value to any target." */
    private static final CardEffect REFLEXIVE_DAMAGE = DealDamageEffect.toAnyTarget(new EventValue());

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RevealUntilNonlandBottomThenDealManaValueDamageEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var revealEffect = (RevealUntilNonlandBottomThenDealManaValueDamageEffect) effect;
        resolveForTarget(gameData, entry, revealEffect.reflexive() ? null : entry.getTargetId(),
                revealEffect.randomizeBottom(), revealEffect.reflexive());
    }

    private void resolveForTarget(GameData gameData, StackEntry entry, UUID targetId,
                                  boolean randomizeBottom, boolean reflexive) {
        UUID controllerId = entry.getControllerId();
        List<Card> deck = gameData.playerDecks.get(controllerId);
        String playerName = gameData.playerIdToName.get(controllerId);
        String sourceName = entry.getCard().getName();

        if (deck == null || deck.isEmpty()) {
            gameLogService.append(gameData,
                    GameLog.text(playerName + "'s library is empty (" + sourceName + ")."));
            return;
        }

        List<Card> revealed = new ArrayList<>();
        Card nonland = null;
        while (!deck.isEmpty() && nonland == null) {
            Card card = deck.removeFirst();
            revealed.add(card);
            if (!card.hasType(CardType.LAND)) {
                nonland = card;
            }
        }

        String revealedNames = revealed.stream().map(Card::getName).reduce((a, b) -> a + ", " + b).orElse("");
        gameLogService.append(gameData, GameLog.text(playerName + " reveals " + revealedNames
                + " from the top of their library with " + sourceName + "."));

        if (nonland != null && reflexive) {
            entry.setEventValue(gameData.manaValueOf(nonland));
        } else if (nonland != null) {
            int manaValue = gameData.manaValueOf(nonland);
            gameLogService.append(gameData, GameLog.builder()
                    .text(sourceName + " deals damage equal to ")
                    .card(nonland)
                    .text("'s mana value (" + manaValue + ").")
                    .build());
            if (manaValue > 0 && targetId != null) {
                int damage = manaValue;
                damageSupport.resolveAnyTargetDamage(gameData, entry, targetId, damage, false);
                gameOutcomeService.checkWinCondition(gameData);
            }
        }

        if (randomizeBottom) {
            Collections.shuffle(revealed);
            deck.addAll(revealed);
        } else {
            libraryRevealSupport.reorderRemainingToBottom(gameData, controllerId, revealed);
        }
        if (nonland != null && reflexive) {
            // "Damage equal to that card's mana value": the ability records what the resolving entry was about, the
            // revealed card's mana value as its event value, whichever way it reaches the stack.
            triggeredAbilityStackService.putMade(gameData,
                    ReflexiveAbilitySupport.record(gameData, entry, List.of(REFLEXIVE_DAMAGE)));
        }
    }
}
