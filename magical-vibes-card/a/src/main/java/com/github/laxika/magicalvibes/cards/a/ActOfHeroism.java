package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.GrantAdditionalBlockEffect;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "HOU", collectorNumber = "1")
@CardRegistration(set = "A25", collectorNumber = "1")
public class ActOfHeroism extends Card {

    public ActOfHeroism() {
        target(TargetFilters.creature()).addSpellEffect(new UntapPermanentsEffect(Subjects.target()))
                .addSpellEffect(BoostEffect.target(2, 2))
                .addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(
                        new GrantAdditionalBlockEffect(1), Subjects.target()));
    }
}
