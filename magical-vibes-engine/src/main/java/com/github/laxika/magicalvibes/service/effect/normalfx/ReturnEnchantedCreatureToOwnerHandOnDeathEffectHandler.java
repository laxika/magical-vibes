package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnEnchantedCreatureToOwnerHandOnDeathEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReturnEnchantedCreatureToOwnerHandOnDeathEffectHandler implements NormalEffectHandlerBean {

    private final PermanentRemovalService permanentRemovalService;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReturnEnchantedCreatureToOwnerHandOnDeathEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (ReturnEnchantedCreatureToOwnerHandOnDeathEffect) effect;

        // "That card": the cards the enchanted permanent put into the graveyard (every card of a melded or merged
        // permanent, CR 713.8c, 731.3c), each in the graveyard stay the collector recorded (CR 400.7).
        List<Card> creatureCards = entry.getTriggeringCards().isEmpty() ? List.of()
                : entry.triggeringCardIdsInGraveyardStay(gameData).stream()
                .map(cardId -> gameQueryService.findCardInGraveyardById(gameData, cardId))
                .filter(Objects::nonNull).toList();
        if (creatureCards.isEmpty()) {
            gameLogService.append(gameData, GameLog.cardThen(entry.getCard(), "'s ability fizzles (creature not in graveyard)."));
            log.info("Game {} - {} death trigger fizzles (creature card not in graveyard)",
                    gameData.id, entry.getCard().getName());
            return;
        }

        for (Card creatureCard : creatureCards) {
            UUID ownerId = gameQueryService.findGraveyardOwnerById(gameData, creatureCard.getId());
            permanentRemovalService.removeCardFromGraveyardById(gameData, creatureCard.getId());
            permanentRemovalService.addCardToHandFromGraveyard(gameData, ownerId, ownerId, creatureCard);

            String ownerName = gameData.playerIdToName.get(ownerId);
            gameLogService.append(gameData, GameLog.builder().card(creatureCard).text(" returns from graveyard to " + ownerName + "'s hand.").build());
            log.info("Game {} - {} returns {} from graveyard to {}'s hand",
                    gameData.id, entry.getCard().getName(), creatureCard.getName(), ownerName);
        }

        if (e.followUpManaCost() != null) {
            int effectIndex = entry.getEffectsToResolve().indexOf(effect);
            if (effectIndex >= 0) {
                UnlessPaysEffect returnSource = UnlessPaysEffect.youMayPay(e.followUpManaCost(),
                        new PutCardsIntoHandEffect(Subjects.sourceCard()));
                entry.insertEffectsToResolve(effectIndex + 1, List.of(e.followUpPrompt() == null
                        ? returnSource : returnSource.withPrompt(e.followUpPrompt())));
            }
        }
    }
}
