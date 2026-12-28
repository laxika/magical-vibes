package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.SaturatingMath;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Resolves {@link ExileCardsFromTopUntilEffect}: each named player, in APNAP order, exiles cards from the top of their
 * library one at a time (each its own zone-change event) until as many as the effect counts match its card filter, or the
 * library is empty, each exiled with the source permanent when the effect says so. The card filter is bound as the step begins
 * ({@code SubjectResolutionService.bindResolutionFilter}): a spell-relative stop ("shares a card type with it", "a
 * different name than that spell") reads the spell as it is or last existed (CR 608.2h). Records the {@link StepKind#EXILE} step: every card exiled and its owner, or nothing. It never prompts.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExileCardsFromTopUntilEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final ExileService exileService;
    private final GameLogService gameLogService;
    private final AmountEvaluationService amountEvaluationService;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileCardsFromTopUntilEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var until = (ExileCardsFromTopUntilEffect) effect;
        AmountContext context = AmountContext.forStackEntry(entry, entry.getSourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId()));
        // "Shares a card type with it", "with lesser mana value": read once, as the step begins (CR 608.2h).
        CardPredicate stop = amountEvaluationService.bindAmounts(gameData,
                subjectResolutionService.bindResolutionFilter(gameData, entry, effect, until.until()), context);
        entry.recordStep(StepKind.EXILE, StepOutcome.NONE);
        // "Until you exile X permanent cards": X read once, from the source as it is or last existed (CR 608.2h).
        int wanted = until.until() == null ? 1 : amountEvaluationService.evaluate(gameData, until.matches(),
                context);
        if (wanted <= 0) {
            return;
        }
        // "Exiled with [this]" (CR 607.2a): linked to the source permanent.
        UUID linkedSourceId = until.linkedToSource() ? entry.getSourcePermanentId() : null;
        // Each player exiles once, however many of the subject's objects they controlled.
        for (UUID playerId : subjectResolutionService.players(gameData, entry, effect, until.library()).stream()
                .distinct().toList()) {
            List<Card> library = gameData.playerDecks.get(playerId);
            String playerName = gameData.playerIdToName.get(playerId);
            if (library == null || library.isEmpty()) {
                gameLogService.append(gameData, GameLog.text(playerName + "'s library is empty."));
                continue;
            }
            Card hit = null;
            int matched = 0;
            int exiledCount = 0;
            List<Card> exiled = new ArrayList<>();
            int exiledManaValue = 0;
            while (!library.isEmpty()) {
                Card top = library.removeFirst();
                gameData.rulesEvents.separately(() -> {
                    if (linkedSourceId != null) {
                        exileService.exileCard(gameData, playerId, top, linkedSourceId);
                    } else {
                        exileService.exileCard(gameData, playerId, top);
                    }
                });
                entry.addToStep(StepKind.EXILE, StepOutcome.ofObjects(List.of(top.getId()), List.of(playerId)));
                exiledCount++;
                exiled.add(top);
                if (until.until() == null) {
                    exiledManaValue = SaturatingMath.add(exiledManaValue, gameData.manaValueOf(top));
                    if (exiledManaValue >= until.totalManaValue()) {
                        hit = top;
                        break;
                    }
                } else if (predicateEvaluationService.matchesCardPredicate(top, stop, entry.getCard().getId(),
                        gameData, playerId) && ++matched >= wanted) {
                    hit = top;
                    break;
                }
            }
            // Exiled face up, so every player may examine each card (CR 406.3): the log names them all.
            GameLog.Builder line = GameLog.builder().text(playerName + " exiles ");
            for (int i = 0; i < exiled.size(); i++) {
                if (i > 0) {
                    line.text(", ");
                }
                line.card(exiled.get(i));
            }
            if (hit == null) {
                gameLogService.append(gameData, line.text(" from the top of their library, but none stops it.").build());
                continue;
            }
            gameLogService.append(gameData, line.text(" from the top of their library until ").card(hit).text(".")
                    .build());
            log.info("Game {} - {} exiles {} card(s) until {}", gameData.id, playerName, exiledCount, hit.getName());
        }
    }
}
