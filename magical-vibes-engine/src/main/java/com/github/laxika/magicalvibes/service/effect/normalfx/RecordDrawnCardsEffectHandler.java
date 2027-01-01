package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DrawnThisWay;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.RecordDrawnCardsEffect;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Resolves {@link RecordDrawnCardsEffect}, and records the cards of a draw instruction nothing waited for. */
@Component
public class RecordDrawnCardsEffectHandler implements NormalEffectHandlerBean {

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RecordDrawnCardsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        record(gameData, entry, ((RecordDrawnCardsEffect) effect).before());
    }

    /** Records the cards drawn since {@code before} as {@code entry}'s DRAW step. */
    static void record(GameData gameData, StackEntry entry, List<DrawnThisWay> before) {
        // A replacement's modified event occurs instead of the draw (CR 614.6): the cards it draws are drawn by this
        // instruction too (The Royal Scions' and Ancient Excavation's rulings), but only a card whose draw no
        // replacement changed is "that card" of it (TurnRecords.replacementsAppliedToDraw, equal to those of the event this
        // instruction is part of; CR 121.6c), named by cardsThisWay(DRAW) while it is in that hand, and only such a card gets an
        // additional action on the drawn cards (StackEntry.unreplacedDrawnCardIdsThisResolution; CR 614.11b).
        List<UUID> drawnCardIds = new ArrayList<>();
        List<UUID> drawingPlayerIds = new ArrayList<>();
        List<MovedCard> thatCards = new ArrayList<>();
        Map<UUID, Integer> drawnByPlayer = new LinkedHashMap<>();
        for (DrawnThisWay snapshot : before) {
            List<Card> drawn = snapshot.cards(gameData);
            for (Card card : drawn) {
                boolean unreplaced =
                        entry.getDrawReplacementsApplied().equals(gameData.turnRecords.replacementsAppliedToDraw.get(card.getId()));
                entry.recordCardDrawnThisResolution(card.getId(), unreplaced);
                drawnCardIds.add(card.getId());
                if (unreplaced) {
                    thatCards.add(gameData.boundToStay(
                            new MovedCard(card.getId(), card.getId(), Zone.HAND, snapshot.playerId())));
                }
            }
            if (!drawn.isEmpty()) {
                drawnByPlayer.merge(snapshot.playerId(), drawn.size(), Integer::sum);
            }
            if (!drawn.isEmpty() && !drawingPlayerIds.contains(snapshot.playerId())) {
                drawingPlayerIds.add(snapshot.playerId());
            }
        }
        entry.recordStep(StepKind.DRAW, StepOutcome.ofObjects(drawnCardIds, drawingPlayerIds, thatCards)
                .withAmountByPlayer(drawnByPlayer));
    }
}
