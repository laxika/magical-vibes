package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * "The next N damage that [source] would deal to you and/or [permanents] you control this turn is dealt to any target
 * instead": one {@code SourceDamageRedirectShield} per source, sized N, whose redirected damage the source still deals
 * to the spell's target. The source is the one a {@link ChooseDamageSourceEffect} before it chose
 * ({@code thisWay(CHOOSE)}). Harm's Way, Shining Shoal. A prevention that has its own spell deal the prevented amount
 * (Refraction Trap) is {@link PreventNextDamageAndRedirectEffect} instead.
 *
 * @param amount               the most damage it redirects, evaluated as it resolves
 * @param source               whose damage is redirected
 * @param protectedPermanents  which permanents the controller controls the shield covers, judged when the damage would
 *                             be dealt; {@code null} covers all of them
 */
public record PreventDamageFromChosenSourceAndRedirectToAnyTargetEffect(DynamicAmount amount, PermanentSubject source,
                                                                        PermanentPredicate protectedPermanents)
        implements CardEffect {

    /**
     * "The next N damage that a source of your choice would deal to you and/or permanents you control …" (Harm's Way),
     * after a {@link ChooseDamageSourceEffect}.
     */
    public PreventDamageFromChosenSourceAndRedirectToAnyTargetEffect(int amount) {
        this(new Fixed(amount), Subjects.thisWay(StepKind.CHOOSE), null);
    }

    /**
     * "The next X damage that a source of your choice would deal to you and/or creatures you control …": X as chosen
     * when the spell was cast (Shining Shoal), after a {@link ChooseDamageSourceEffect}.
     */
    public static PreventDamageFromChosenSourceAndRedirectToAnyTargetEffect forXToYouAndYourCreatures() {
        return new PreventDamageFromChosenSourceAndRedirectToAnyTargetEffect(new XValue(),
                Subjects.thisWay(StepKind.CHOOSE), new PermanentIsCreaturePredicate());
    }

    @Override
    public TargetSpec targetSpec() {
        return TargetSpec.harmful(TargetPredicates.anyTarget());
    }
}
