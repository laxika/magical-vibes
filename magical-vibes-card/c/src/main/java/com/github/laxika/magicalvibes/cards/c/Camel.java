package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.SourceIsAttacking;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

@CardRegistration(set = "ARN", collectorNumber = "3")
public class Camel extends Card {

    public Camel() {
        addStaticEffect(new ConditionalEffect(new SourceIsAttacking(),
                PreventDamageToRecipientsEffect.to(Subjects.allOf(Subjects.source(), Subjects.bandmatesOf(Subjects.source())))
                        .from(new PermanentHasSubtypePredicate(CardSubtype.DESERT))));
    }
}
