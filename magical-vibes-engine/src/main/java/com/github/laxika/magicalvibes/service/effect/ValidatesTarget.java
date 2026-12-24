package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.effect.CardEffect;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks the target rules of one effect class that its {@code TargetSpec} can't express. The method takes the
 * {@link TargetValidationContext}, and the effect if it wants it, and returns why the target isn't legal as an
 * {@code Optional<GameText>}, empty when it is ({@link TargetValidator}).
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface ValidatesTarget {
    Class<? extends CardEffect> value();
}
