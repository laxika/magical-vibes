package com.github.laxika.magicalvibes.model;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * What a copy of the game's state made by {@link StateCopier} has in place of the objects of a class, or of the value
 * of one field. Every class with fields that change says it; a field says it only to differ from its type.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.FIELD})
public @interface InCopies {

    Treatment value();

    /** Why the state is {@link Treatment#SHARED} or {@link Treatment#LEFT_OUT}. */
    String why() default "";

    enum Treatment {
        /** The copy has an object of its own, with a copy of every field. */
        COPIED,
        /** The copy has the same object: it never changes, or is only read. */
        SHARED,
        /** The copy has a collection of its own with the same elements, which never change. */
        ELEMENTS_SHARED,
        /** The copy keeps what a newly made object has in the field. */
        LEFT_OUT
    }
}
