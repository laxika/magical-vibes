package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.RedirectDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "STH", collectorNumber = "9")
@CardRegistration(set = "TPR", collectorNumber = "20")
@CardRegistration(set = "MB2", collectorNumber = "149")
public class NomadsEnKor extends Card {

    public NomadsEnKor() {
        // {0}: The next 1 damage that would be dealt to this creature this turn is dealt to target
        // creature you control instead.
        addActivatedAbility(new ActivatedAbility(false, "{0}",
                List.of(RedirectDamageEffect.to(Subjects.target()).dealtTo(Subjects.source()).next(1)),
                "{0}: The next 1 damage that would be dealt to this creature this turn is dealt to target "
                        + "creature you control instead.",
                TargetFilters.creatureYouControl()));
    }
}
