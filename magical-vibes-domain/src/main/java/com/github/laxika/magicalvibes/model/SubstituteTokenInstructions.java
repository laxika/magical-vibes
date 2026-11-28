package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;

import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * What the creation a "create ... instead" replacement replaces (Esix, Fractal Bloom, Mirrormind Crown, Moonlit
 * Meditation) says about its tokens, kept for the substitutes the replacement creates: those instructions still apply
 * to the tokens created instead (the owner's decision, 2026-11-28; Jinnie Fay's ruling for her substitutes).
 *
 * @param copyEffect     the instructions as a token-copy effect, copy exceptions removed
 *                       ({@link CreateTokenCopyOfTargetPermanentEffect#instructionsOnly()})
 * @param attackTargetId what the replaced tapped-and-attacking tokens would have attacked, or {@code null} when the
 *                       creating effect doesn't say (its controller chooses with {@code chooseAttackTarget}, else
 *                       they attack what the creating effect's source attacks)
 * @param afterEntry     the creating effect's follow-up on its tokens once they entered ("put a +1/+1 counter on that
 *                       token"), given the game and the substitutes, or {@code null}
 */
public record SubstituteTokenInstructions(CreateTokenCopyOfTargetPermanentEffect copyEffect, UUID attackTargetId,
                                          BiConsumer<GameData, List<Permanent>> afterEntry) {

    /** A creation that says nothing about its tokens: plain copies. */
    public static final SubstituteTokenInstructions NONE =
            new SubstituteTokenInstructions(new CreateTokenCopyOfTargetPermanentEffect(), null, null);

    public SubstituteTokenInstructions {
        copyEffect = copyEffect.instructionsOnly();
    }

    /** The instructions of {@code copyEffect}, with no named attack target or follow-up. */
    public static SubstituteTokenInstructions of(CreateTokenCopyOfTargetPermanentEffect copyEffect) {
        return new SubstituteTokenInstructions(copyEffect, null, null);
    }
}
