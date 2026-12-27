package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService.LocatedCard;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Names the revealed cards in the log, one line for each player who reveals, and records {@link StepKind#REVEAL}. */
@Component
@RequiredArgsConstructor
public class RevealCardsEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RevealCardsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var reveal = (RevealCardsEffect) effect;
        UUID one = reveal.by() == null ? null
                : subjectResolutionService.player(gameData, entry, reveal, reveal.by());
        // The cards are read before this reveal replaces the resolution's last one, which they may be named by.
        List<LocatedCard> shown = subjectResolutionService.locatedCards(gameData, entry, reveal, reveal.cards());
        Map<UUID, List<LocatedCard>> byPlayer = new LinkedHashMap<>();
        for (LocatedCard card : shown) {
            byPlayer.computeIfAbsent(one == null ? card.ownerId() : one, ignored -> new ArrayList<>()).add(card);
        }
        byPlayer.forEach((playerId, cards) -> {
            GameLog.Builder line = GameLog.builder().text(gameData.playerIdToName.get(playerId) + " reveals ");
            for (int i = 0; i < cards.size(); i++) {
                line.text(i == 0 ? "" : ", ").card(cards.get(i).card());
            }
            gameLogService.append(gameData, line.text(".").build());
        });
        entry.recordStep(StepKind.REVEAL, shown.isEmpty() ? StepOutcome.NONE : StepOutcome.ofObjects(
                shown.stream().map(card -> card.card().getId()).toList(), List.copyOf(byPlayer.keySet()),
                shown.stream().map(card -> new MovedCard(card.card().getId(), card.card().getId(), card.zone(),
                        card.ownerId())).toList()));
    }
}
