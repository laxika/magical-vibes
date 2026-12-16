package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.service.effect.manafx.ManaAbilityManaSupport;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AwardManaToActivePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ManaProductionSupport;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Resolves {@link AwardManaToActivePlayerEffect} — Eladamri's Vineyard's "that player adds
 * {@code {G}{G}}". The mana goes to the entry's active player (the active player at trigger time),
 * falling back to the entry's target and then its controller when no active player was recorded.
 * The amount is evaluated from the recipient's perspective, so a {@code CountScope.CONTROLLER}
 * amount counts what that player controls (Blinkmoth Urn's "that player adds {C} for each artifact
 * they control").
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AwardManaToActivePlayerEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final GameLogService gameLogService;
    private final SubjectResolutionService subjectResolutionService;
    private final ManaAbilityManaSupport manaAbilityManaSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return AwardManaToActivePlayerEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (AwardManaToActivePlayerEffect) effect;

        Permanent source = entry.getSourcePermanentId() != null
                ? gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId())
                : null;
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }
        UUID recipientId = e.recipient() != null
                ? subjectResolutionService.players(gameData, entry, effect, e.recipient()).stream().findFirst()
                        .orElse(null)
                : entry.getActivePlayerId() != null ? entry.getActivePlayerId()
                : entry.getTargetId() != null ? entry.getTargetId() : entry.getControllerId();
        if (recipientId == null) {
            return;
        }
        int amount = amountEvaluationService.evaluate(gameData, e.amount(),
                AmountContext.forStackEntry(entry, source).withControllerId(recipientId));
        if (amount <= 0) {
            return;
        }

        ManaPool pool = gameData.playerManaPools.get(recipientId);
        if (pool == null) {
            return;
        }
        ManaColor effectiveColor = ManaProductionSupport.effectiveColor(gameData, entry.getControllerId(), e.color());
        ManaProvenance provenance = manaAbilityManaSupport.provenanceOf(gameData, source);
        if (e.restriction() == null) {
            pool.add(effectiveColor, amount, provenance);
        } else {
            e.restriction().applyTo(pool, effectiveColor, amount, provenance,
                    source != null ? source.choicesFor(entry.getGainLink()).subtype() : null);
        }

        String playerName = gameData.playerIdToName.get(recipientId);
        String restriction = e.restriction() == null ? "" : " (" + e.restriction().description() + ")";
        gameLogService.append(gameData, GameLog.text(playerName + " adds " + amount + " "
                + effectiveColor.getCode() + restriction + "."));
        log.info("Game {} - {} adds {} {}{}", gameData.id, playerName, amount, effectiveColor, restriction);
    }
}
