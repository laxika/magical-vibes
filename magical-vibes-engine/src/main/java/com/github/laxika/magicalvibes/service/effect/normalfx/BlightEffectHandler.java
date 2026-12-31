package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.BlightEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Resolves the keyword action "blight N" (CR 701.68a): the choice of a creature, the counters and what follows them are
 * the resolution's next steps ({@link BlightEffect#followingSteps}). A player with no creature the counters could be put
 * on doesn't blight, so nothing follows (CR 701.68b).
 */
@Component
@RequiredArgsConstructor
public class BlightEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final ChoosePermanentsEffectHandler choosePermanentsEffectHandler;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return BlightEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var blight = (BlightEffect) effect;
        List<CardEffect> steps = steps(gameData, entry, blight);
        if (steps.isEmpty()) {
            entry.recordStep(StepKind.CHOOSE, StepOutcome.NONE);
            return;
        }
        entry.spliceSequenceSteps(entry.getResolvingEffectIndex(), steps, false);
    }

    /** Whether the player who would blight controls a creature the counters could be put on (CR 701.68b). */
    public boolean couldBlight(GameData gameData, StackEntry entry, BlightEffect blight) {
        return !steps(gameData, entry, blight).isEmpty();
    }

    /** What blighting does now; empty when the player can't blight. */
    private List<CardEffect> steps(GameData gameData, StackEntry entry, BlightEffect blight) {
        UUID blighterId = subjectResolutionService.player(gameData, entry, blight, blight.player());
        if (blighterId == null) {
            return List.of();
        }
        // Named, as a step put next has no target group to find "target player" by.
        List<CardEffect> steps = blight.followingSteps(Subjects.player(blighterId));
        return choosePermanentsEffectHandler.nothingToChoose(gameData, entry,
                (ChoosePermanentsEffect) steps.getFirst()) ? List.of() : steps;
    }
}
