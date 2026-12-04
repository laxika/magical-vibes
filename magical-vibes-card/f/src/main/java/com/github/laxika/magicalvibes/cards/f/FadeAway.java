package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;

@CardRegistration(set = "EXO", collectorNumber = "34")
public class FadeAway extends Card {

    public FadeAway() {
        // Each player counts their creatures as it resolves and chooses which to pay {1} for; a creature sacrificed for
        // mana while paying still counts (its rulings).
        addSpellEffect(ChoosePermanentsEffect.eachChoosesWhichToPayFor(Subjects.eachPlayer(), Subjects.allCreatures(),
                new PayManaCost("{1}"), "any number of creatures"));
        addSpellEffect(new SacrificePermanentsEffect(AmountThisWay.notPaidFor(), new PermanentTruePredicate(),
                Subjects.eachPlayer(), true));
    }
}
