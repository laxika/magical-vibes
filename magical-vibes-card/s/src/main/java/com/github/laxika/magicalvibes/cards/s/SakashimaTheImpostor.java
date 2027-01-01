package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetPermanentToHandAtEndStepEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "SOK", collectorNumber = "53")
@CardRegistration(set = "SLD", collectorNumber = "1232")
public class SakashimaTheImpostor extends Card {

    public SakashimaTheImpostor() {
        addStaticEffect(CopyPermanentOnEnterEffect.of(new PermanentIsCreaturePredicate(), "creature")
                .except(CopyExceptions.named("Sakashima the Impostor").alsoLegendary()
                        .alsoWithAbilities(new ActivatedAbility(
                        false,
                        "{2}{U}{U}",
                        List.of(new ReturnTargetPermanentToHandAtEndStepEffect(Subjects.source())),
                        "{2}{U}{U}: Return Sakashima the Impostor to its owner's hand at the beginning of the next end step."
                ))));
    }
}
