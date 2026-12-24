package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.text.GameText;

import java.util.Optional;

/** The target rules of one effect class that its {@code TargetSpec} can't express. */
@FunctionalInterface
public interface TargetValidator {

    /** Why the chosen target isn't legal for {@code effect}; empty when it is. */
    Optional<GameText> validate(TargetValidationContext context, CardEffect effect);
}
