package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.RedirectNextDamageFromChosenSourceToSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "6ED", collectorNumber = "293")
@CardRegistration(set = "LEB", collectorNumber = "253")
@CardRegistration(set = "ME4", collectorNumber = "208")
@CardRegistration(set = "5ED", collectorNumber = "381")
@CardRegistration(set = "4ED", collectorNumber = "329")
@CardRegistration(set = "SUM", collectorNumber = "255")
@CardRegistration(set = "3ED", collectorNumber = "255")
@CardRegistration(set = "2ED", collectorNumber = "253")
@CardRegistration(set = "LEA", collectorNumber = "252")
public class JadeMonolith extends Card {

    public JadeMonolith() {
        addActivatedAbility(new ActivatedAbility(false, "{1}",
                List.of(ChooseDamageSourceEffect.any(),
                        RedirectNextDamageFromChosenSourceToSelfEffect.toPlayer(Subjects.thisWay(StepKind.CHOOSE),
                                Subjects.you()).dealtToPermanent(Subjects.target())),
                "{1}: The next time a source of your choice would deal damage to target creature this turn, that source deals that damage to you instead.",
                TargetFilters.creature()));
    }
}
