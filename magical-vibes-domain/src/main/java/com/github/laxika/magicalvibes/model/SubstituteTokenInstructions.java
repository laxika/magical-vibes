package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;

import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * What the creation a "create ... instead" replacement replaces (Esix, Fractal Bloom, Mirrormind Crown, Moonlit
 * Meditation) says about its tokens, kept for the substitutes the replacement creates: those instructions still apply
 * to the tokens created instead (the owner's decision, 2026-11-28; Jinnie Fay's ruling for her substitutes).
 *
 * @param copyEffect          the instructions as a token-copy effect, copy exceptions removed
 *                            ({@link CreateTokenCopyOfTargetPermanentEffect#instructionsOnly()})
 * @param attackTargetId      what the replaced tapped-and-attacking tokens would have attacked, or {@code null} when
 *                            the creating effect doesn't say (its controller chooses with {@code chooseAttackTargets},
 *                            else they attack what the creating effect's source attacks)
 * @param afterEntry          the creating effect's follow-up on its tokens once they entered ("put a +1/+1 counter on
 *                            that token"), given the game and the substitutes, or {@code null}
 * @param tokenRider          the creating effect's set-up of each of its tokens before it enters ("it gains haste",
 *                            "sacrifice it at the beginning of the next end step"), or {@code null}
 * @param instructionRider    the creating effect's per-copied-card set-up of its tokens, given {@code null} for the
 *                            copied card as for a token a replacement adds ("it attacks that opponent this turn if
 *                            able": the first opponent), or {@code null}
 * @param chooseAttackTargets whether the creating player chooses what each tapped and attacking substitute attacks
 *                            as it enters (CR 508.4) when no {@code attackTargetId} is named
 */
public record SubstituteTokenInstructions(CreateTokenCopyOfTargetPermanentEffect copyEffect, UUID attackTargetId,
                                          BiConsumer<GameData, List<Permanent>> afterEntry,
                                          Consumer<Permanent> tokenRider,
                                          BiConsumer<Card, Permanent> instructionRider,
                                          boolean chooseAttackTargets) {

    /** A creation that says nothing about its tokens: plain copies. */
    public static final SubstituteTokenInstructions NONE =
            new SubstituteTokenInstructions(new CreateTokenCopyOfTargetPermanentEffect(), null, null);

    public SubstituteTokenInstructions {
        copyEffect = copyEffect.instructionsOnly();
    }

    /**
     * The instructions of {@code copyEffect}, with the attack target and follow-up given and no set-up of its own;
     * its controller chooses what its tapped and attacking tokens attack when {@code copyEffect} says so.
     */
    public SubstituteTokenInstructions(CreateTokenCopyOfTargetPermanentEffect copyEffect, UUID attackTargetId,
                                       BiConsumer<GameData, List<Permanent>> afterEntry) {
        this(copyEffect, attackTargetId, afterEntry, null, null,
                copyEffect.tappedAndAttacking() && copyEffect.chooseAttackTarget());
    }

    /** The instructions of {@code copyEffect}, with no named attack target or follow-up. */
    public static SubstituteTokenInstructions of(CreateTokenCopyOfTargetPermanentEffect copyEffect) {
        return new SubstituteTokenInstructions(copyEffect, null, null);
    }
}
