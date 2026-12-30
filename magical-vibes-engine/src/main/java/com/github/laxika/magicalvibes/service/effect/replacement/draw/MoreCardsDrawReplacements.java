package com.github.laxika.magicalvibes.service.effect.replacement.draw;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingCardDraw;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.DoubleDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.EmptyHandDrawExtraCardAndLoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.FirstNonDrawStepDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.replacement.DrawEvent;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.MaroGoneNutsSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * "Draw that many cards instead": the draw becomes one instruction of the modified event, which the replacements that
 * haven't had their opportunity may still modify, an Alms Collector as a whole, another doubler each of its draws
 * (CR 614.5, 616.1f).
 */
@Component
@Order(3)
class MoreCardsDrawReplacements extends DrawCandidateSource {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final DrawService drawService;
    private final LifeSupport lifeSupport;
    private final DepartureService departureService;

    MoreCardsDrawReplacements(GameQueryService gameQueryService, GameLogService gameLogService,
                              @Lazy DrawService drawService, @Lazy LifeSupport lifeSupport,
                              @Lazy DepartureService departureService) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        this.drawService = drawService;
        this.lifeSupport = lifeSupport;
        this.departureService = departureService;
    }

    @Override
    protected void collect(GameData gameData, DrawEvent draw, List<DrawReplacement> into) {
        UUID playerId = draw.playerId();
        boolean firstOfDrawStep = isFirstOfDrawStep(gameData, playerId);
        addFirst(gameData, draw, "DoubleDraw",
                gameQueryService.staticAbilitiesInForce()
                        .controlledBy(gameData, playerId, DoubleDrawReplacementEffect.class).stream()
                        .filter(doubler -> !(firstOfDrawStep && doubler.effect().exceptFirstDrawStepDraw()))
                        .toList(),
                into, (doubler, replaced) -> doubleDraw(gameData, replaced));
        if (!firstOfDrawStep) {
            addFirst(gameData, draw, "FirstDraw",
                    gameQueryService.staticAbilitiesInForce().controlledBy(gameData, playerId,
                                    FirstNonDrawStepDrawReplacementEffect.class).stream()
                            .filter(source -> !gameData.turnRecords.firstNonDrawStepDrawReplacementsUsed
                                    .contains(source.sourceId()))
                            .toList(),
                    into, (source, replaced) -> replaceFirstDraw(gameData, replaced, source.permanent(),
                            source.effect().replacementDrawCount()));
        }
        List<Card> hand = gameData.playerHands.get(playerId);
        if (hand == null || hand.isEmpty()) {
            addFirst(gameData, draw, "EmptyHandDraw",
                    gameQueryService.staticAbilitiesInForce().controlledBy(gameData, playerId,
                            EmptyHandDrawExtraCardAndLoseLifeEffect.class),
                    into, (scrivener, replaced) -> drawTwoAndLoseLife(gameData, replaced, scrivener.permanent()));
        }
    }

    private void doubleDraw(GameData gameData, DrawEvent draw) {
        int drawCount = 2 * MaroGoneNutsSupport.doublingFactor(gameQueryService, gameData);
        gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(draw.playerId())
                + "'s draw is doubled \u2014 they draw " + drawCount + " cards instead."));
        drawService.resolveDrawCards(gameData, draw.playerId(), drawCount, draw.spentKeys());
    }

    /** "The first time you would draw a card each turn, except the first card you draw in your draw step": once a turn. */
    private void replaceFirstDraw(GameData gameData, DrawEvent draw, Permanent source, int drawCount) {
        gameData.turnRecords.firstNonDrawStepDrawReplacementsUsed.add(source.getId());
        gameLogService.append(gameData, GameLog.builder()
                .text(gameData.playerIdToName.get(draw.playerId()) + " draws " + drawCount + " cards instead with ")
                .ref(FaceDownVisibility.ref(gameData, source)).text(".").build());
        drawService.resolveDrawCards(gameData, draw.playerId(), drawCount, draw.spentKeys());
    }

    /**
     * Blood Scrivener's "instead you draw two cards and you lose 1 life". The life loss is part of the modified draw,
     * so the Lich's Duel Mastery sacrifice that replaces it asks its CR 616.1 questions before anything of that draw
     * happens (CR 616.1f): the draw is then put back as the next draw of its instruction, and once every answer is in it
     * is drawn again, the sacrifice performing the answered batch.
     */
    private void drawTwoAndLoseLife(GameData gameData, DrawEvent draw, Permanent scrivener) {
        UUID playerId = draw.playerId();
        DepartureIntent sacrifice = gameQueryService.canPlayerLoseLife(gameData, playerId)
                ? lifeSupport.lifeLossSacrifice(gameData, playerId) : null;
        if (sacrifice != null
                && departureService.askBeforeEvent(gameData, DepartureBatch.of(List.of(sacrifice)))) {
            gameData.pendingCardDraws.addFirst(
                    new PendingCardDraw.OneDraw(draw.withoutApplied("EmptyHandDraw:" + scrivener.getId())));
            return;
        }
        drawService.resolveDrawCards(gameData, playerId, 2, draw.spentKeys());
        drawService.loseLifeAfterDraws(gameData, new PendingCardDraw.LifeLoss(playerId, scrivener.getCard().getName()));
    }
}
