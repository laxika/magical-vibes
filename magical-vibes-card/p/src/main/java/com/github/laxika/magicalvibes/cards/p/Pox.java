package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Divided;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerLosesFractionOfLifeRoundedUpEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;

@CardRegistration(set = "5ED", collectorNumber = "189")
@CardRegistration(set = "ICE", collectorNumber = "158")
@CardRegistration(set = "ME1", collectorNumber = "82")
@CardRegistration(set = "MB2", collectorNumber = "185")
public class Pox extends Card {

    public Pox() {
        // Each part is counted for each player against their own totals as it begins, rounded up (its rulings).
        addSpellEffect(new EachPlayerLosesFractionOfLifeRoundedUpEffect(3));
        addSpellEffect(DiscardEffect.eachEvaluatedFor(
                Divided.roundedUp(new CardsInHand(CountScope.CONTROLLER), 3), Subjects.eachPlayer()));
        addSpellEffect(new SacrificePermanentsEffect(
                Divided.roundedUp(new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.CONTROLLER), 3),
                new PermanentIsCreaturePredicate(), Subjects.eachPlayer(), true));
        addSpellEffect(new SacrificePermanentsEffect(
                Divided.roundedUp(new PermanentCount(new PermanentIsLandPredicate(), CountScope.CONTROLLER), 3),
                new PermanentIsLandPredicate(), Subjects.eachPlayer(), true));
    }
}
