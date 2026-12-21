package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.TapPermanentsEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.TapUntapSupport;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Taps or untaps the permanents chosen during a resolution: "tap up to N target permanents" (Yosei, the Morning
 * Star), "untap up to N lands" (Rewind), and "tap / untap N permanents" for an exact or capped amount. How many may be
 * chosen is the record's {@link MultiPermanentChoiceContext#selectionCount(int) selection count}; an exact tap also
 * needs every chosen permanent still untapped. Each ends keeping the priority passes, as an answer given in the middle
 * of a resolution. "Untap target creature or land" with no cast-time target (Initiate's Companion), which must untap
 * one, and "tap any number of untapped permanents" also check state-based actions first.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TapOrUntapChosenContinuation implements MultiPermanentChoiceContinuation<MultiPermanentChoiceContext> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final TapUntapSupport tapUntapSupport;

    @Override
    public Set<Class<? extends MultiPermanentChoiceContext>> contextTypes() {
        return Set.of(MultiPermanentChoiceContext.TapChosenPermanents.class,
                MultiPermanentChoiceContext.TapPermanentsForAmount.class,
                MultiPermanentChoiceContext.UntapChosenPermanents.class,
                MultiPermanentChoiceContext.UntapPermanentsForAmount.class,
                MultiPermanentChoiceContext.UntapChosenPermanent.class,
                MultiPermanentChoiceContext.TapAnyNumberPermanents.class);
    }

    /** An exact tap can't name a permanent that left the battlefield or became tapped since it was offered. */
    @Override
    public void validate(GameData gameData, Player player, MultiPermanentChoiceContext context,
                         List<UUID> permanentIds) {
        if (context instanceof MultiPermanentChoiceContext.TapPermanentsForAmount
                && permanentIds.stream().anyMatch(id -> {
                    Permanent permanent = gameQueryService.findPermanentById(gameData, id);
                    return permanent == null || permanent.isTapped();
                })) {
            throw new IllegalStateException("A selected permanent is no longer untapped");
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, MultiPermanentChoiceContext context,
                          List<UUID> permanentIds) {
        UUID playerId = player.getId();
        switch (context) {
            case MultiPermanentChoiceContext.TapChosenPermanents ctx ->
                    tapChosenPermanents(gameData, playerId, permanentIds, ctx);
            case MultiPermanentChoiceContext.TapPermanentsForAmount ctx ->
                    tapPermanentsForAmount(gameData, playerId, permanentIds, ctx);
            case MultiPermanentChoiceContext.UntapChosenPermanents ctx ->
                    untapChosenPermanents(gameData, playerId, permanentIds, ctx);
            case MultiPermanentChoiceContext.UntapPermanentsForAmount ctx ->
                    untapPermanentsForAmount(gameData, permanentIds, ctx);
            case MultiPermanentChoiceContext.UntapChosenPermanent ctx -> {
                untapChosenPermanent(gameData, permanentIds, ctx);
                return Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
            }
            case MultiPermanentChoiceContext.TapAnyNumberPermanents ignored -> {
                tapAnyNumberPermanents(gameData, permanentIds);
                return Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES;
            }
            default -> throw new IllegalStateException("Not a tap or untap choice: " + context);
        }
        return Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES;
    }

    private void untapChosenPermanent(GameData gameData, List<UUID> permanentIds,
                                      MultiPermanentChoiceContext.UntapChosenPermanent context) {
        Permanent target = gameQueryService.findPermanentById(gameData, permanentIds.getFirst());
        if (target != null) {
            tapUntapSupport.untapPermanent(gameData, target);
            gameLogService.append(gameData,
                    GameLog.builder().text(context.sourceName() + " untaps ").card(target.getCard()).text(".").build());
            log.info("Game {} - {} untaps {}", gameData.id, context.sourceName(), target.getCard().getName());
        }
    }

    private void tapAnyNumberPermanents(GameData gameData, List<UUID> permanentIds) {
        for (UUID permanentId : permanentIds) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
            if (permanent != null) {
                tapUntapSupport.tapPermanent(gameData, permanent);
            }
        }
    }

    private void tapChosenPermanents(GameData gameData, UUID playerId, List<UUID> permanentIds,
                                     MultiPermanentChoiceContext.TapChosenPermanents ctx) {
        if (permanentIds.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(
                    gameData.playerIdToName.get(playerId) + " chooses not to tap any permanents."));
            return;
        }
        List<Permanent> tapped = new ArrayList<>();
        for (UUID permId : permanentIds) {
            Permanent perm = gameQueryService.findPermanentById(gameData, permId);
            if (perm != null && tapUntapSupport.tapPermanent(gameData, perm)) {
                tapped.add(perm);
            }
        }
        TapPermanentsEffectHandler.record(gameData, gameData.pendingEffectResolutionEntry, tapped);
        gameLogService.append(gameData, GameLog.text(
                ctx.sourceName() + " taps " + tapped.size() + " permanent(s)."));
        log.info("Game {} - {} taps {} chosen permanent(s)", gameData.id, ctx.sourceName(), tapped.size());
    }

    private void tapPermanentsForAmount(GameData gameData, UUID playerId, List<UUID> permanentIds,
                                        MultiPermanentChoiceContext.TapPermanentsForAmount ctx) {
        int tapped = 0;
        for (UUID permId : permanentIds) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, permId);
            if (permanent != null && tapUntapSupport.tapPermanent(gameData, permanent, playerId)) {
                tapped++;
            }
        }
        gameLogService.append(gameData, GameLog.text(
                ctx.sourceName() + " taps " + tapped + " permanent(s)."));
        log.info("Game {} - {} taps {} chosen permanent(s)", gameData.id, ctx.sourceName(), tapped);
    }

    private void untapChosenPermanents(GameData gameData, UUID playerId, List<UUID> permanentIds,
                                       MultiPermanentChoiceContext.UntapChosenPermanents ctx) {
        if (permanentIds.isEmpty()) {
            gameLogService.append(gameData, GameLog.text(
                    gameData.playerIdToName.get(playerId) + " chooses not to untap any permanents."));
            return;
        }
        int untapped = 0;
        for (UUID permId : permanentIds) {
            Permanent perm = gameQueryService.findPermanentById(gameData, permId);
            if (perm != null) {
                tapUntapSupport.untapPermanent(gameData, perm);
                untapped++;
            }
        }
        gameLogService.append(gameData, GameLog.text(
                ctx.sourceName() + " untaps " + untapped + " permanent(s)."));
        log.info("Game {} - {} untaps {} chosen permanent(s)", gameData.id, ctx.sourceName(), untapped);
    }

    private void untapPermanentsForAmount(GameData gameData, List<UUID> permanentIds,
                                          MultiPermanentChoiceContext.UntapPermanentsForAmount ctx) {
        int untapped = 0;
        for (UUID permId : permanentIds) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, permId);
            if (permanent != null && tapUntapSupport.untapPermanent(gameData, permanent)) {
                untapped++;
            }
        }
        gameLogService.append(gameData, GameLog.text(
                ctx.sourceName() + " untaps " + untapped + " permanent(s)."));
        log.info("Game {} - {} untaps {} chosen permanent(s)", gameData.id, ctx.sourceName(), untapped);
    }
}
