package com.github.laxika.magicalvibes.model.effect;

import java.util.List;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;

/**
 * "Populate" — choose a creature token you control, then create a token that's a copy of that
 * creature token (CR 701.36a).
 *
 * <p>Populate does not target: the choice is made by the controller as the spell or ability
 * resolves, so hexproof/shroud and "can't be the target of" effects never apply. With no creature
 * token the effect does nothing; with exactly one the choice is forced. Its {@link #followingSteps}, the choice and the
 * copy, do it, so the copy is made as every other token copy is (CR 707.2).
 *
 * <p>The bulk form ("for each creature token you control...") is {@link CreateTokenCopyOfTargetPermanentEffect}
 * over a {@code controlledBy(you(), token creature)} subject.
 *
 * @param tappedAndAttacking whether "the token enters tapped and attacking": the player who populates chooses what it
 *                           attacks (CR 508.4)
 */
public record PopulateEffect(boolean tappedAndAttacking) implements CardEffect {

    public PopulateEffect() {
        this(false);
    }

    /** The choice of a creature token and its copy, resolved in place of this effect. */
    public List<CardEffect> followingSteps() {
        CreateTokenCopyOfTargetPermanentEffect copy = tappedAndAttacking
                ? CreateTokenCopyOfTargetPermanentEffect.ofTarget().tappedAndAttacking()
                : CreateTokenCopyOfTargetPermanentEffect.ofTarget();
        return List.of(
                ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(Subjects.you(),
                        new PermanentAllOfPredicate(List.of(
                                new PermanentIsTokenPredicate(), new PermanentIsCreaturePredicate()))),
                        "a creature token you control to copy"),
                copy.withSubject(Subjects.thisWay(StepKind.CHOOSE)));
    }

    /** "Populate. The token enters tapped and attacking." */
    public static PopulateEffect enteringTappedAndAttacking() {
        return new PopulateEffect(true);
    }
}
