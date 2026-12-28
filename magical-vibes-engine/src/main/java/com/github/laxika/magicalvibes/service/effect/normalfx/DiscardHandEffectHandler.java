package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PreEntryChoiceSupport;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link DiscardHandEffect}: each player {@link SubjectResolutionService} names discards their entire hand,
 * in APNAP order. Which cards are discarded is no choice; every card goes to
 * the graveyard, firing discard triggers per card, except that one an opponent's spell or ability makes its owner
 * discard and that says so (Obstinate Baloth, Wilt-Leaf Liege) enters the battlefield instead. It is a
 * {@link StepKind#DISCARD} step: it opens the step as it begins and each card discarded adds to it, with the player
 * who discarded it ("then draws that many cards", for each player its own count). A {@code you()} discard also records
 * the number of cards discarded as the entry's event value.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DiscardHandEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final SubjectResolutionService subjectResolutionService;
    private final GameQueryService gameQueryService;
    private final PlayerInteractionSupport playerInteractionSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DiscardHandEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (DiscardHandEffect) effect;
        String cardName = entry.getCard().getName();
        UUID controllerId = entry.getControllerId();
        entry.recordStep(StepKind.DISCARD, StepOutcome.NONE);

        gameData.discardPaidAsCost = e.paidAsCost();
        try {
            if (e.player() instanceof PlayerSubject.You) {
                entry.setEventValue(discardHand(gameData, controllerId, controllerId, cardName));
                return;
            }
            for (UUID playerId : subjectResolutionService.players(gameData, entry, e, e.player())) {
                discardHand(gameData, playerId, controllerId, cardName);
            }
        } finally {
            gameData.discardPaidAsCost = false;
        }
    }

    /**
     * Discards one player's entire hand for a spell or ability {@code controllerId} controls and returns the number
     * of cards discarded. A player an opponent's effects can't cause to discard ("spells and abilities your opponents
     * control can't cause you to discard cards") discards nothing (Tamiyo, Collector of Tales' ruling). A player who
     * may put the cards on top of their library instead (Library of Leng) discards them only once they have answered for
     * each card, so what follows the discard is a later step of the resolution. Cards entering the battlefield from the
     * hand as this is applied stay out of it ({@link PreEntryChoiceSupport#cardIdsEnteringTogether}).
     */
    public int discardHand(GameData gameData, UUID playerId, UUID controllerId, String cardName) {
        String playerName = gameData.playerIdToName.get(playerId);
        if (!playerId.equals(controllerId) && !gameQueryService.canEffectCauseDiscard(gameData, playerId, controllerId)) {
            gameLogService.append(gameData, GameLog.text(playerName + " can't be caused to discard (" + cardName + ")."));
            return 0;
        }
        Set<UUID> entering = PreEntryChoiceSupport.cardIdsEnteringTogether(gameData);
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of()).stream()
                .filter(card -> !entering.contains(card.getId()))
                .toList();

        if (hand.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(playerName + " has no cards to discard (" + cardName + ")."));
            log.info("Game {} - {} has no cards to discard for {}", gameData.id, playerName, cardName);
            return 0;
        }

        int count = hand.size();
        gameData.discardCausedByOpponent = !playerId.equals(controllerId);
        playerInteractionSupport.discardCards(gameData, playerId, hand, null, playerName + " discards their hand ("
                + count + " card" + (count != 1 ? "s" : "") + ") (" + cardName + ").");
        log.info("Game {} - {} discards hand of {} cards for {}", gameData.id, playerName, count, cardName);
        return count;
    }
}
