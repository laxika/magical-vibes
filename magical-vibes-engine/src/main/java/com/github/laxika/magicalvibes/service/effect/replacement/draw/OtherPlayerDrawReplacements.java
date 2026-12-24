package com.github.laxika.magicalvibes.service.effect.replacement.draw;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentExtraDrawsRedirectedEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentExtraDrawsRedirectedEffect.Payload;
import com.github.laxika.magicalvibes.model.effect.RedirectDrawsEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.replacement.DrawEvent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService.ActiveStaticEffect;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentControlSupport;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * "That player skips that draw and you draw a card" and the like: another player gets something instead. The draw they
 * get is one of the modified event, so their own replacements and the ones of this family that haven't applied to it
 * still do (CR 614.5, 616.1f; Notion Thief's ruling).
 */
@Component
@Order(4)
class OtherPlayerDrawReplacements extends DrawCandidateSource {

    private static final String EXTRA_DRAW = "ExtraDraw:";
    private static final CreateTokenEffect HULLBREACHER_TREASURE = CreateTokenEffect.ofTreasureToken(1);

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final DrawService drawService;
    private final PermanentControlSupport permanentControlSupport;

    OtherPlayerDrawReplacements(GameQueryService gameQueryService, GameLogService gameLogService,
                                @Lazy DrawService drawService,
                                @Lazy PermanentControlSupport permanentControlSupport) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        this.drawService = drawService;
        this.permanentControlSupport = permanentControlSupport;
    }

    @Override
    protected void collect(GameData gameData, DrawEvent draw, List<DrawReplacement> into) {
        if (!isFirstOfDrawStep(gameData, draw.playerId())) {
            for (UUID opponentId : SubjectResolutionService.apnapOpponents(gameData, draw.playerId())) {
                collectExtraDraw(gameData, draw, opponentId, into);
            }
        }
        // Several redirects of one controller do the same; the newest is offered.
        Set<UUID> controllers = new HashSet<>();
        for (FloatingContinuousEffect redirect
                : gameData.floatingEffectsOnPlayer(draw.playerId(), RedirectDrawsEffect.class).reversed()) {
            String key = "Redirect:" + redirect.id();
            if (!draw.spent(key) && controllers.add(redirect.controllerId())) {
                into.add(new DrawReplacement(key, GameText.plain(redirect.sourceCardName()),
                        replaced -> redirect(gameData, replaced, redirect.controllerId())));
            }
        }
    }

    /** {@code opponentId}'s Notion Thief and Hullbreacher: of several of one kind only the first, which does the same. */
    private void collectExtraDraw(GameData gameData, DrawEvent draw, UUID opponentId, List<DrawReplacement> into) {
        Set<Payload> seen = EnumSet.noneOf(Payload.class);
        for (ActiveStaticEffect<OpponentExtraDrawsRedirectedEffect> active
                : gameQueryService.activeStaticEffects(gameData, opponentId, OpponentExtraDrawsRedirectedEffect.class)) {
            String key = EXTRA_DRAW + active.source().getId();
            if (!draw.spent(key) && seen.add(active.effect().payload())) {
                into.add(new DrawReplacement(key, GameText.builder()
                        .ref(FaceDownVisibility.ref(gameData, active.source()))
                        .text(" (" + gameData.playerIdToName.get(opponentId) + ")").build(),
                        replaced -> replaceExtraDraw(gameData, replaced, active)));
            }
        }
    }

    private void replaceExtraDraw(GameData gameData, DrawEvent draw,
                                  ActiveStaticEffect<OpponentExtraDrawsRedirectedEffect> active) {
        boolean treasure = active.effect().payload() == Payload.CREATE_A_TREASURE;
        boolean firstApplied = draw.appliedKeys().stream().filter(key -> key.startsWith(EXTRA_DRAW)).count() == 1;
        String controllerName = gameData.playerIdToName.get(active.controllerId());
        gameLogService.append(gameData, GameLog.builder()
                .text(gameData.playerIdToName.get(draw.playerId())
                        + (firstApplied ? " skips a draw \u2014 " : " skips the extra draw \u2014 "))
                .card(active.source().getCard())
                .text(treasure ? " makes " + controllerName + " create a Treasure token instead."
                        : " makes " + controllerName + " draw a card instead.")
                .build());
        if (treasure) {
            permanentControlSupport.applyCreateToken(gameData, active.controllerId(), HULLBREACHER_TREASURE, 1,
                    active.source().getCard().getSetCode());
        } else {
            drawService.resolveDrawCards(gameData, active.controllerId(), 1, draw.spentKeys());
        }
    }

    /** Plagiarize. */
    private void redirect(GameData gameData, DrawEvent draw, UUID controllerId) {
        gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(draw.playerId())
                + "'s draw is redirected \u2014 " + gameData.playerIdToName.get(controllerId)
                + " draws a card instead."));
        drawService.resolveDrawCards(gameData, controllerId, 1, draw.spentKeys());
    }
}
