package com.github.laxika.magicalvibes.service.validate;

import com.github.laxika.magicalvibes.model.effect.GivePoisonCountersEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.effect.TargetValidationContext;
import com.github.laxika.magicalvibes.service.effect.TargetValidationService;
import com.github.laxika.magicalvibes.service.effect.ValidatesTarget;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class LifeTargetValidators {

    private final TargetValidationService tvs;

    @ValidatesTarget(LoseLifeEffect.class)
    public Optional<GameText> validateLoseLife(TargetValidationContext ctx, LoseLifeEffect effect) {
        // Only a declared target player targets a player; the other subjects take no target and must not
        // have a player-target requirement forced on them.
        if (effect.player().declaresTarget()) {
            return tvs.checkTargetPlayer(ctx);
        }
        return Optional.empty();
    }

    @ValidatesTarget(GainLifeEffect.class)
    public Optional<GameText> validateGainLife(TargetValidationContext ctx, GainLifeEffect effect) {
        // A declared target player must be a player; a gain for you whose amount reads a target it declares
        // (declaredTarget: a player or a creature) keeps the card's own target filter.
        if (effect.player().declaresTarget()) {
            return tvs.checkTargetPlayer(ctx);
        }
        return Optional.empty();
    }

    @ValidatesTarget(GivePoisonCountersEffect.class)
    public Optional<GameText> validateGivePoisonCounters(TargetValidationContext ctx, GivePoisonCountersEffect effect) {
        if (effect.player().declaresTarget()) {
            return tvs.checkTargetPlayer(ctx);
        }
        return Optional.empty();
    }
}
