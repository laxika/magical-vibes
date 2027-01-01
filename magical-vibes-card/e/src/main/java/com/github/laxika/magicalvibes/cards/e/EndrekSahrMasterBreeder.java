package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.TargetSpellManaValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControllerControlsPermanentCountAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "TSP", collectorNumber = "106")
@CardRegistration(set = "MM2", collectorNumber = "82")
@CardRegistration(set = "C13", collectorNumber = "76")
@CardRegistration(set = "CMM", collectorNumber = "155")
@CardRegistration(set = "CMM", collectorNumber = "511")
public class EndrekSahrMasterBreeder extends Card {

    public EndrekSahrMasterBreeder() {
        addTrigger(Triggers.youCastSpell().withFilter(new CardTypePredicate(CardType.CREATURE)),
                CreateTokenEffect.creature("Thrull", 1, 1, CardColor.BLACK, CardSubtype.THRULL)
                        .withAmount(new TargetSpellManaValue()));

        addTrigger(Triggers.sourceState(new PermanentNotPredicate(new PermanentControllerControlsPermanentCountAtMostPredicate(
                        6, new PermanentHasSubtypePredicate(CardSubtype.THRULL)))),
                new SacrificeSelfEffect());
    }
}
