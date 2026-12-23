package com.github.laxika.magicalvibes.model.effect;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a color or subtype component of a record that no word of the object's rules text names: a choice bound in
 * while the effect resolved, or a value a keyword's rules define. A text-changing effect changes only words
 * (CR 612.2), so it leaves such a component as it is.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.RECORD_COMPONENT)
public @interface NotRulesText {
}
