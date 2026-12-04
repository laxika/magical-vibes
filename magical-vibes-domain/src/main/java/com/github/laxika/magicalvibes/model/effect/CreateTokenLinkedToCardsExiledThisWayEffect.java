package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * "Create a [token]. It gains '… return the exiled card to the battlefield'" after a payment or step that exiled a card
 * this resolution (Timothar, Baron of Bats: "you may pay {1} and exile it. If you do, create a 1/1 black Bat …"): the
 * token is created and the cards of the resolution's {@code StepKind.EXILE} step are linked to it alone, so its
 * ability's {@code Subjects.exiledWithSource()} is that card (the ruling: "refers only to the card you exile during
 * the resolution of the ability that created that token"). "It gains" is a {@code GrantEffectToTargetEffect} over
 * {@code Subjects.createdThisResolution()} after it, so a copy of the token doesn't have the ability (ruling).
 *
 * <p>{@code token} is a {@link CreateTokenEffect}, or a {@link CreateTokenCopyOfTargetPermanentEffect} whose copy
 * exception gives the ability (Hofri Ghostforge: "a copy of that creature, except … it has 'When this token leaves the
 * battlefield, return the exiled card to its owner's graveyard'"): the ability is then part of the copy, so a copy of
 * the token has it too, but only the created tokens are linked, so that copy returns nothing (CR 607.1, ruling). Every
 * token the creation made is linked, a doubler's included (ruling).
 *
 * @param token the token creation, a {@link CreateTokenEffect} or {@link CreateTokenCopyOfTargetPermanentEffect}
 */
public record CreateTokenLinkedToCardsExiledThisWayEffect(CardEffect token) implements CardEffect {

    public CreateTokenLinkedToCardsExiledThisWayEffect {
        Objects.requireNonNull(token, "token");
        if (!(token instanceof CreateTokenEffect) && !(token instanceof CreateTokenCopyOfTargetPermanentEffect)) {
            throw new IllegalArgumentException("A linked token is a CreateTokenEffect or a token copy: " + token);
        }
    }
}
