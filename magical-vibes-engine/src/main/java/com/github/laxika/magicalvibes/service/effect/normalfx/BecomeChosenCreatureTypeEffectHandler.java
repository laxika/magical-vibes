package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.BecomeChosenCreatureTypeEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** The permanents its subject names become the creature type the resolution chose. */
@Component
@RequiredArgsConstructor
public class BecomeChosenCreatureTypeEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return BecomeChosenCreatureTypeEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var chosenEffect = (BecomeChosenCreatureTypeEffect) effect;
        CardSubtype chosenSubtype = entry.getChosenSubtypes().get(entry.getControllerId());
        if (chosenSubtype == null) {
            return;
        }
        if (chosenEffect.subject().isSet()) {
            int affectedCount = 0;
            for (Permanent permanent : subjectResolutionService.permanents(gameData, entry, effect,
                    chosenEffect.subject())) {
                addCreatureType(gameData, entry, chosenEffect, permanent, chosenSubtype);
                affectedCount++;
            }
            gameLogService.append(gameData, GameLog.builder()
                    .card(entry.getCard())
                    .text(" makes " + affectedCount + " creature(s) into "
                            + chosenSubtype.getDisplayName() + "s" + durationLabel(chosenEffect) + ".")
                    .build());
            return;
        }

        Permanent target = subjectResolutionService.permanent(gameData, entry, effect, chosenEffect.subject());
        if (target == null) {
            return;
        }

        addCreatureType(gameData, entry, chosenEffect, target, chosenSubtype);
        gameLogService.append(gameData, GameLog.builder()
                .card(target.getCard())
                .text(" becomes a " + chosenSubtype.getDisplayName() + durationLabel(chosenEffect) + ".")
                .build());
    }

    private void addCreatureType(GameData gameData, StackEntry entry,
                                 BecomeChosenCreatureTypeEffect effect, Permanent permanent,
                                 CardSubtype chosenSubtype) {
        gameData.addFloatingEffect(new FloatingContinuousEffect(
                UUID.randomUUID(), FaceDownVisibility.ref(gameData, entry).renderPublic(), entry.getSourcePermanentId(),
                entry.getControllerId(), new GrantSubtypeEffect(chosenSubtype, Subjects.target(), !effect.retainOtherTypes()),
                permanent.getId(), null, null, effect.duration(), 0));
    }

    private static String durationLabel(BecomeChosenCreatureTypeEffect effect) {
        return Duration.UNTIL_END_OF_TURN.equals(effect.duration()) ? " until end of turn" : "";
    }
}
