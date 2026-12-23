package com.github.laxika.magicalvibes.model.effect;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a string component of a record that repeats words of the object's rules text to the players ("artifact
 * creatures or white creatures"). A text-changing effect (CR 612.1) changes the color, basic land type and creature
 * type words in it along with the values the engine reads. Any other string is left as it is: it may hold a name.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.RECORD_COMPONENT)
public @interface RulesTextLabel {
}
