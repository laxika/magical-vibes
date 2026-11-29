package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.EnterBattlefieldOnDiscardEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link DiscardHandEffect}: each player {@link SubjectResolutionService} names discards their entire hand,
 * in APNAP order. There is no player choice, so nothing is asked before the discards (CR 101.4); every card goes to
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
    private final GraveyardService graveyardService;
    private final SubjectResolutionService subjectResolutionService;
    private final GameQueryService gameQueryService;
    @Autowired
    @Lazy
    private BattlefieldEntryService battlefieldEntryService;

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

        if (e.player() instanceof PlayerSubject.You) {
            entry.setEventValue(discardHand(gameData, controllerId, controllerId, cardName));
            return;
        }
        for (UUID playerId : subjectResolutionService.players(gameData, entry, e, e.player())) {
            discardHand(gameData, playerId, controllerId, cardName);
        }
    }

    /**
     * Discards one player's entire hand for a spell or ability {@code controllerId} controls and returns the number
     * of cards discarded. A player an opponent's effects can't cause to discard ("spells and abilities your opponents
     * control can't cause you to discard cards") discards nothing (Tamiyo, Collector of Tales' ruling).
     */
    public int discardHand(GameData gameData, UUID playerId, UUID controllerId, String cardName) {
        String playerName = gameData.playerIdToName.get(playerId);
        if (!playerId.equals(controllerId) && !gameQueryService.canEffectCauseDiscard(gameData, playerId, controllerId)) {
            gameLogService.append(gameData, GameLog.text(playerName + " can't be caused to discard (" + cardName + ")."));
            return 0;
        }
        List<Card> hand = gameData.playerHands.get(playerId);

        if (hand == null || hand.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(playerName + " has no cards to discard (" + cardName + ")."));
            log.info("Game {} - {} has no cards to discard for {}", gameData.id, playerName, cardName);
            return 0;
        }

        List<Card> discarded = new ArrayList<>(hand);
        hand.clear();
        gameData.discardCausedByOpponent = !playerId.equals(controllerId);

        gameData.beginDiscardEvent(playerId);
        for (Card card : discarded) {
            if (gameData.discardCausedByOpponent && card.getStaticEffects(Zone.HAND).stream()
                    .anyMatch(EnterBattlefieldOnDiscardEffect.class::isInstance)) {
                enterInstead(gameData, playerId, card);
            } else {
                graveyardService.discardCard(gameData, playerId, card);
            }
            gameData.discarded(playerId, card);
        }
        gameData.finishDiscardEvent();

        gameLogService.append(gameData, GameLog.text(playerName + " discards their hand ("
                + discarded.size() + " card" + (discarded.size() != 1 ? "s" : "") + ") (" + cardName + ")."));
        log.info("Game {} - {} discards hand of {} cards for {}", gameData.id, playerName, discarded.size(), cardName);
        return discarded.size();
    }

    private void enterInstead(GameData gameData, UUID playerId, Card card) {
        battlefieldEntryService.putPermanentOntoBattlefieldFromOpponentDiscard(gameData, playerId, new Permanent(card));
        gameLogService.append(gameData, GameLog.textCardText(gameData.playerIdToName.get(playerId) + " discards ",
                card, " — it enters the battlefield instead."));
        if (card.hasType(CardType.CREATURE)) {
            battlefieldEntryService.handleCreatureEnteredBattlefield(gameData, playerId, card, null, false);
        }
    }
}
