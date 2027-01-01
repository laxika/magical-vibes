package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.TargetSpellManaValue;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "INV", collectorNumber = "27")
public class PureReflection extends Card {

    public PureReflection() {
        CreateTokenEffect reflectionToken =
                CreateTokenEffect.creature("Reflection", new TargetSpellManaValue(), CardColor.WHITE,
                        CardSubtype.REFLECTION);

        addTrigger(Triggers.playerCastsSpell().withFilter(new CardTypePredicate(CardType.CREATURE)),
                DestroyTargetPermanentEffect.all(new PermanentHasSubtypePredicate(CardSubtype.REFLECTION)),
                reflectionToken.forController(Subjects.triggeringPlayer()));
    }
}
