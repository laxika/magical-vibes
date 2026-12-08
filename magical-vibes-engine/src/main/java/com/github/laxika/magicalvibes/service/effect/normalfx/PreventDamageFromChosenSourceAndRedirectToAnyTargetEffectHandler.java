package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.SourceDamageRedirectShield;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageFromChosenSourceAndRedirectToAnyTargetEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Resolves {@link PreventDamageFromChosenSourceAndRedirectToAnyTargetEffect}: a {@link SourceDamageRedirectShield} over
 * its controller and the permanents they control that the effect covers, for each source the effect names, sized by
 * the evaluated amount, sending the damage to the entry's target. Nothing happens without a target, a positive amount or a source.
 */
@Component
@RequiredArgsConstructor
public class PreventDamageFromChosenSourceAndRedirectToAnyTargetEffectHandler implements NormalEffectHandlerBean {

    private final AmountEvaluationService amountEvaluationService;
    private final SubjectResolutionService subjectResolutionService;
    private final DamageSourceChoiceSupport damageSourceChoiceSupport;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PreventDamageFromChosenSourceAndRedirectToAnyTargetEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (PreventDamageFromChosenSourceAndRedirectToAnyTargetEffect) effect;
        UUID controllerId = entry.getControllerId();
        UUID redirectTargetId = entry.getTargetId();
        if (redirectTargetId == null) return;

        int amount = amountEvaluationService.evaluate(gameData, e.amount(), AmountContext.forStackEntry(entry, null));
        if (amount <= 0) return;

        String playerName = gameData.playerIdToName.get(controllerId);
        for (UUID sourceId : subjectResolutionService.damageSourceIds(gameData, entry, effect, e.source())) {
            gameData.addShield(new SourceDamageRedirectShield(controllerId, sourceId, amount, redirectTargetId,
                    e.protectedPermanents()));
            Permanent permanent = gameQueryService.findPermanentById(gameData, sourceId);
            Card sourceCard = permanent == null ? damageSourceChoiceSupport.sourceCard(gameData, sourceId) : null;
            GameText sourceName = permanent != null ? GameText.of(FaceDownVisibility.ref(gameData, permanent))
                    : sourceCard != null ? GameText.of(FaceDownVisibility.ref(gameData, sourceCard))
                    : GameText.plain("the chosen source");
            gameLogService.append(gameData, GameLog.builder().text("The next " + amount + " damage ").text(sourceName)
                    .text(" would deal to " + playerName + " or " + (e.protectedPermanents() == null ? "permanents"
                    : "creatures") + " " + playerName + " controls is dealt to another target instead.").build());
        }
    }
}
