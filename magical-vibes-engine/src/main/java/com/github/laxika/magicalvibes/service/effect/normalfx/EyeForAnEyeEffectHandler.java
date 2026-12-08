package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EyeForAnEyeShield;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.EyeForAnEyeEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Resolves {@link EyeForAnEyeEffect}: one {@link EyeForAnEyeShield} over its controller for each source the effect
 * names, remembering the source's controller as it is now (a card known only as it last was has none) for when the
 * source has left its zone by the time it deals the damage. With no source, nothing happens.
 */
@Component
@RequiredArgsConstructor
public class EyeForAnEyeEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final DamageSourceChoiceSupport damageSourceChoiceSupport;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return EyeForAnEyeEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (EyeForAnEyeEffect) effect;
        UUID controllerId = entry.getControllerId();
        for (UUID sourceId : subjectResolutionService.damageSourceIds(gameData, entry, effect, e.source())) {
            gameData.addShield(new EyeForAnEyeShield(controllerId, sourceId, entry.getCard(), controllerId,
                    damageSourceChoiceSupport.controllerOf(gameData, sourceId, entry)));
            Permanent permanent = gameQueryService.findPermanentById(gameData, sourceId);
            Card sourceCard = permanent == null ? damageSourceChoiceSupport.sourceCard(gameData, sourceId) : null;
            GameText sourceName = permanent != null ? GameText.of(FaceDownVisibility.ref(gameData, permanent))
                    : sourceCard != null ? GameText.of(FaceDownVisibility.ref(gameData, sourceCard))
                    : GameText.plain("the chosen source");
            gameLogService.append(gameData, GameLog.builder().text("The next time ").text(sourceName)
                    .text(" would deal damage to " + gameData.playerIdToName.get(controllerId)
                    + " this turn, that much damage is also dealt to ").text(sourceName).text("'s controller.")
                    .build());
        }
    }
}
