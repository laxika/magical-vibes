package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.BeholdCost;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "ECL", collectorNumber = "69")
@CardRegistration(set = "ECL", collectorNumber = "403")
public class SilvergillMentor extends Card {

    public SilvergillMentor() {
        // As an additional cost to cast this spell, behold a Merfolk or pay {2}.
        addCastingCost(BeholdCost.orPayMana(CardSubtype.MERFOLK, "{2}"));

        // When this creature enters, create a 1/1 white and blue Merfolk creature token.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new CreateTokenEffect(
                1, "Merfolk", 1, 1, null,
                Set.of(CardColor.WHITE, CardColor.BLUE), List.of(CardSubtype.MERFOLK)));
    }
}
