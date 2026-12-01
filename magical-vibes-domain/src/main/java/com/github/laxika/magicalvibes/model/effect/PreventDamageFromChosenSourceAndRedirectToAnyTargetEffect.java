package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.XValue;

/**
 * "The next N damage that [source] would deal to you and/or permanents you control this turn is dealt to any target
 * instead": one {@code SourceDamageRedirectShield} per source, sized N, whose redirected damage the source still deals
 * to the spell's target. The source is the one a {@link ChooseDamageSourceEffect} before it chose
 * ({@code thisWay(CHOOSE)}). Harm's Way, Shining Shoal, Refraction Trap. Known defects: Shining Shoal covers only
 * "creatures you control", and Refraction Trap prevents the damage and deals that much itself, neither of which this
 * models.
 *
 * @param amount the most damage it redirects, evaluated as it resolves
 * @param source whose damage is redirected
 */
public record PreventDamageFromChosenSourceAndRedirectToAnyTargetEffect(DynamicAmount amount, PermanentSubject source)
        implements CardEffect {

    /** "The next N damage that a source of your choice would deal …" (Harm's Way), after a {@link ChooseDamageSourceEffect}. */
    public PreventDamageFromChosenSourceAndRedirectToAnyTargetEffect(int amount) {
        this(new Fixed(amount), Subjects.thisWay(StepKind.CHOOSE));
    }

    /**
     * "The next X damage …": X as chosen when the spell was cast (Shining Shoal), after a
     * {@link ChooseDamageSourceEffect}.
     */
    public static PreventDamageFromChosenSourceAndRedirectToAnyTargetEffect forX() {
        return new PreventDamageFromChosenSourceAndRedirectToAnyTargetEffect(new XValue(),
                Subjects.thisWay(StepKind.CHOOSE));
    }

    @Override
    public TargetSpec targetSpec() {
        return TargetSpec.harmful(TargetPredicates.anyTarget());
    }
}
