package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTargetPlayerTopCardMayGraveyardEffect;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves Eye Spy: the controller looks at the top card of target player's
 * library, then may put it into that player's graveyard. Pushes a may-ability to
 * the controller carrying the resolved target player id.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LookAtTargetPlayerTopCardMayGraveyardEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final CardRevealService cardRevealService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return LookAtTargetPlayerTopCardMayGraveyardEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        UUID targetPlayerId = entry.getTargetId();
        List<Card> deck = gameData.playerDecks.get(targetPlayerId);
        String controllerName = gameData.playerIdToName.get(controllerId);
        String targetName = gameData.playerIdToName.get(targetPlayerId);
        String sourceName = entry.getCard().getName();

        if (deck == null || deck.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(targetName + "'s library is empty (" + sourceName + ")."));
            return;
        }

        Card topCard = deck.getFirst();
        gameLogService.append(gameData, GameLog.text(controllerName + " looks at the top card of " + targetName + "'s library (" + sourceName + ")."));
        log.info("Game {} - {} looks at top of {}'s library: {} ({})",
                gameData.id, controllerName, targetName, topCard.getName(), sourceName);

        cardRevealService.revealToPlayer(gameData, targetPlayerId, GameEventFact.RevealZone.LIBRARY,
                List.of(topCard), controllerId);

        LookAtTargetPlayerTopCardMayGraveyardEffect typed = (LookAtTargetPlayerTopCardMayGraveyardEffect) effect;

        // Wand of Denial only lets you bin the card if it's a nonland card.
        if (typed.nonlandOnly() && topCard.hasType(CardType.LAND)) {
            gameLogService.append(gameData, GameLog.text("The top card is a land; it stays on top (" + sourceName + ")."));
            return;
        }

        // "you may pay N life" — only offer the choice if the controller can pay.
        if (typed.lifeCost() > 0 && gameData.getLife(controllerId) < typed.lifeCost()) {
            gameLogService.append(gameData, GameLog.text(controllerName + " can't pay " + typed.lifeCost() + " life (" + sourceName + ")."));
            return;
        }

        GameText prompt = GameText.builder()
                .ref(FaceDownVisibility.ref(gameData, entry))
                .text(typed.lifeCost() > 0 ? " — Pay " + typed.lifeCost() + " life to put " : " — Put ")
                .ref(FaceDownVisibility.ref(gameData, topCard))
                .text(" into " + targetName + "'s graveyard?")
                .build();

        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                entry.getCard(),
                controllerId,
                List.of(new LookAtTargetPlayerTopCardMayGraveyardEffect(
                        targetPlayerId, typed.nonlandOnly(), typed.lifeCost())),
                prompt,
                null,
                null,
                entry.getSourcePermanentId()
        ));
    }
}
