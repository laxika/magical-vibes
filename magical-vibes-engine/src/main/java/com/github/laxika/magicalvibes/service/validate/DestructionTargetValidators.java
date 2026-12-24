package com.github.laxika.magicalvibes.service.validate;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPlayerSacrificesTwoDistinctPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyCreatureBlockingThisEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.TargetValidationContext;
import com.github.laxika.magicalvibes.service.effect.TargetValidationService;
import com.github.laxika.magicalvibes.service.effect.ValidatesTarget;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

/**
 * Escape-hatch validators for the destroy / sacrifice family. The structural single-target
 * destroy / sacrifice effects now carry a harmful {@code TargetSpec} interpreted by
 * {@code TargetValidationService} (PERMANENT / CREATURE / LAND, all honouring protection); only the
 * two effects below retain a validator because they encode logic beyond target-type structure:
 * a conditional player requirement the no-op PLAYER category cannot reproduce, and a
 * combat-relation ("blocking this") state check.
 */
@Service
@RequiredArgsConstructor
public class DestructionTargetValidators {

    private final TargetValidationService tvs;
    private final GameQueryService gameQueryService;

    // The validator is keyed by effect class and runs unconditionally, so only a declared
    // target-player subject requires a targeted player; every other subject takes no target. The PLAYER TargetSpec category is a no-op in the interpreter, so
    // this guard cannot be expressed declaratively.
    @ValidatesTarget(SacrificePermanentsEffect.class)
    public Optional<GameText> validateSacrificePermanents(TargetValidationContext ctx, SacrificePermanentsEffect effect) {
        if (effect.player().declaresTarget()) {
            return tvs.checkTargetPlayer(ctx);
        }
        return Optional.empty();
    }

    @ValidatesTarget(TargetPlayerSacrificesTwoDistinctPermanentsEffect.class)
    public Optional<GameText> validateTargetPlayerSacrificesTwoDistinctPermanents(TargetValidationContext ctx) {
        return tvs.checkTargetPlayer(ctx);
    }

    @ValidatesTarget(DestroyCreatureBlockingThisEffect.class)
    public Optional<GameText> validateDestroyCreatureBlockingThis(TargetValidationContext ctx) {
        Optional<GameText> refusal = tvs.checkTargetChosen(ctx);
        if (refusal.isPresent()) {
            return refusal;
        }
        Permanent target = gameQueryService.findPermanentById(ctx.gameData(), ctx.targetId());
        if (target == null || !gameQueryService.isCreature(ctx.gameData(), target) || !target.isBlocking()) {
            return Optional.of(GameText.plain("Target must be a creature blocking this creature"));
        }
        UUID sourceId = tvs.findSourcePermanentId(ctx);
        boolean blockingThis = sourceId != null && target.getBlockingTargetIds().contains(sourceId);
        if (!blockingThis) {
            return Optional.of(GameText.plain("Target must be a creature blocking this creature"));
        }
        return Optional.empty();
    }
}
