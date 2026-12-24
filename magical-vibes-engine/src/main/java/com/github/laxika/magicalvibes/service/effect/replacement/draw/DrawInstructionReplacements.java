package com.github.laxika.magicalvibes.service.effect.replacement.draw;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.OpponentDrawTwoOrMoreReplacedEffect;
import com.github.laxika.magicalvibes.model.effect.QuantumRiddlerDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.replacement.DrawInstructionEvent;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService.ActiveStaticEffect;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.replacement.ReplacementCandidateSource;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Effects that refer to the number of cards a draw instruction draws (CR 121.2a): Quantum Riddler's "that many cards
 * plus one" and Alms Collector's "instead you and that player each draw a card" for two or more.
 */
@Component
class DrawInstructionReplacements implements ReplacementCandidateSource<DrawInstructionEvent> {

    private static final String ONE_MORE = "OneMoreCard:";
    private static final String ONE_EACH = "OneCardEach:";

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final DrawService drawService;

    DrawInstructionReplacements(GameQueryService gameQueryService, GameLogService gameLogService,
                                @Lazy DrawService drawService) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        this.drawService = drawService;
    }

    @Override
    public Class<DrawInstructionEvent> eventType() {
        return DrawInstructionEvent.class;
    }

    /** Of one controller's several only the first that hasn't applied yet: the others would do the same. */
    @Override
    public List<ReplacementOption> applicable(GameData gameData, DrawInstructionEvent event) {
        List<ReplacementOption> options = new ArrayList<>();
        if (event.amount() <= 0) {
            return options;
        }
        for (ActiveStaticEffect<?> riddler : gameQueryService.activeStaticEffects(gameData, event.playerId(),
                QuantumRiddlerDrawReplacementEffect.class)) {
            String key = ONE_MORE + riddler.source().getId();
            if (!event.appliedKeys().contains(key)) {
                options.add(new ReplacementOption(key, DrawCandidateSource.label(gameData, riddler.source()),
                        ReplacementOption.Kind.REPLACEMENT, true));
                break;
            }
        }
        if (event.amount() < 2) {
            return options;
        }
        for (UUID opponentId : SubjectResolutionService.apnapOpponents(gameData, event.playerId())) {
            for (ActiveStaticEffect<?> collector : gameQueryService.activeStaticEffects(gameData, opponentId,
                    OpponentDrawTwoOrMoreReplacedEffect.class)) {
                String key = ONE_EACH + collector.source().getId();
                if (!event.appliedKeys().contains(key)) {
                    options.add(new ReplacementOption(key, GameText.builder()
                            .ref(FaceDownVisibility.ref(gameData, collector.source()))
                            .text(" (" + gameData.playerIdToName.get(opponentId) + ")").build(),
                            ReplacementOption.Kind.REPLACEMENT, false));
                    break;
                }
            }
        }
        return options;
    }

    @Override
    public DrawInstructionEvent transform(GameData gameData, DrawInstructionEvent event, ReplacementOption option) {
        return event.withAmount(event.amount() + 1);
    }

    @Override
    public ApplyResult<DrawInstructionEvent> apply(GameData gameData, DrawInstructionEvent event,
                                                   ReplacementOption option) {
        Permanent source = gameQueryService.findPermanentById(gameData,
                UUID.fromString(option.key().substring(option.key().indexOf(':') + 1)));
        if (option.key().startsWith(ONE_MORE)) {
            gameLogService.append(gameData, GameLog.builder()
                    .text(gameData.playerIdToName.get(event.playerId()) + " draws one additional card with ")
                    .ref(FaceDownVisibility.ref(gameData, source)).text(".").build());
            return new ApplyResult.Applied<>(transform(gameData, event, option));
        }
        drawOneEach(gameData, event, source);
        return new ApplyResult.Applied<>(event.withAmount(0));
    }

    /** The active player draws first. */
    private void drawOneEach(GameData gameData, DrawInstructionEvent event, Permanent collector) {
        UUID drawerId = event.playerId();
        UUID controllerId = gameQueryService.findPermanentController(gameData, collector.getId());
        gameLogService.append(gameData, GameLog.builder()
                .text(gameData.playerIdToName.get(drawerId) + "'s multi-card draw is replaced by ")
                .card(collector.getCard())
                .text("; " + gameData.playerIdToName.get(drawerId) + " and "
                        + gameData.playerIdToName.get(controllerId) + " each draw a card.")
                .build());
        boolean controllerFirst = controllerId.equals(gameData.activePlayerId);
        drawService.resolveDrawCards(gameData, controllerFirst ? controllerId : drawerId, 1, event.appliedKeys());
        if (gameData.status != GameStatus.FINISHED) {
            drawService.resolveDrawCards(gameData, controllerFirst ? drawerId : controllerId, 1, event.appliedKeys());
        }
    }
}
