package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ManifestDreadEffect;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Makes the steps in which each player the effect names manifests dread ({@link ManifestDreadEffect#stepsOf}), one
 * player after another, the resolution's next steps. Who they are is worked out once, before the first of them does.
 */
@Component
@RequiredArgsConstructor
public class ManifestDreadEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ManifestDreadEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        // With nobody to do it nothing is manifested, whatever an earlier step manifested.
        entry.recordStep(StepKind.MANIFEST, StepOutcome.NONE);
        List<CardEffect> steps = new ArrayList<>();
        for (UUID playerId : subjectResolutionService.players(gameData, entry, effect,
                ((ManifestDreadEffect) effect).player())) {
            steps.addAll(ManifestDreadEffect.stepsOf(playerId));
        }
        entry.spliceSequenceSteps(entry.getResolvingEffectIndex(), steps, false);
    }
}
