package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

@CardRegistration(set = "DSC", collectorNumber = "359")
public class YouAreUnworthyOfMercy extends Card {

    public YouAreUnworthyOfMercy() {
        Condition sixLands = Conditions.controlsAtLeast(6, new PermanentIsLandPredicate());
        PermanentNotPredicate nonland = new PermanentNotPredicate(new PermanentIsLandPredicate());

        addSpellEffect(new ConditionalEffect(sixLands,
                new SacrificePermanentsEffect(3, nonland, Subjects.eachOpponent())));
        addSpellEffect(new ConditionalEffect(new NotCondition(sixLands),
                new SacrificePermanentsEffect(1, nonland, Subjects.eachOpponent())));
    }
}
