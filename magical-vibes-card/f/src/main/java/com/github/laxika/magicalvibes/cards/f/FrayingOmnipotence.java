package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.HalvedRoundedUp;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerLosesFractionOfLifeRoundedUpEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "M19", collectorNumber = "97")
public class FrayingOmnipotence extends Card {

    public FrayingOmnipotence() {
        // Each step is counted for each player against their own totals, rounded up each time.
        addSpellEffect(new EachPlayerLosesFractionOfLifeRoundedUpEffect(2));
        addSpellEffect(DiscardEffect.eachEvaluatedFor(
                new HalvedRoundedUp(new CardsInHand(CountScope.CONTROLLER)), Subjects.eachPlayer()));
        addSpellEffect(new SacrificePermanentsEffect(
                new HalvedRoundedUp(new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.CONTROLLER)),
                new PermanentIsCreaturePredicate(), Subjects.eachPlayer(), true));
    }
}
