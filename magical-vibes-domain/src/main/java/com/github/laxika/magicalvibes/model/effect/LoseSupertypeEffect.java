package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardSupertype;

import java.util.Objects;

/**
 * "[It] is no longer [supertype]": the permanent this floats on loses {@code supertype} and keeps its others
 * (CR 205.4b), in layer 4 at the effect's timestamp, so a later {@link GrantSupertypeEffect} gives it back. Made by a
 * resolution ({@link GrantStaticEffectToPermanentsEffect}: Arcum's Weathervane, Thermal Flux). A printed "all lands are
 * no longer snow" is {@link LoseAllLandTypesEffect}.
 */
public record LoseSupertypeEffect(CardSupertype supertype) implements TypeChangingEffect {

    public LoseSupertypeEffect {
        Objects.requireNonNull(supertype, "supertype");
    }

    @Override
    public boolean changesItsPermanent() {
        return true;
    }
}
