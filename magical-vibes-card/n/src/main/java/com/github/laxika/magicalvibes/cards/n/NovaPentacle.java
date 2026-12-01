package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.RedirectNextDamageFromChosenSourceToSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "LEG", collectorNumber = "289")
@CardRegistration(set = "ME3", collectorNumber = "200")
public class NovaPentacle extends Card {

    public NovaPentacle() {
        ActivatedAbility ability = new ActivatedAbility(
                true,
                "{3}",
                List.of(ChooseDamageSourceEffect.any(),
                        RedirectNextDamageFromChosenSourceToSelfEffect.to(Subjects.thisWay(StepKind.CHOOSE),
                                Subjects.target()).dealtTo(Subjects.you())),
                "{3}, {T}: The next time a source of your choice would deal damage to you this turn, "
                        + "that damage is dealt to target creature of an opponent's choice instead.",
                TargetFilters.creature());
        ability.withOpponentChosenTargetByController(0, TargetFilters.creature());
        addActivatedAbility(ability);
    }
}
