package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MOM", collectorNumber = "323")
@CardRegistration(set = "MOM", collectorNumber = "376")
public class EssenceOfOrthodoxy extends Card {

    public EssenceOfOrthodoxy() {
        addTrigger(Triggers.enters(
                        new PermanentHasSubtypePredicate(CardSubtype.PHYREXIAN),
                        ObjectRelation.THIS_OR_ANOTHER_YOU_CONTROL),
                incubate(2));
    }

    private static CreateTokenEffect incubate(int counters) {
        ActivatedAbility transform = new ActivatedAbility(
                false,
                "{2}",
                List.of(new TransformSelfEffect()),
                "{2}: Transform this token."
        );
        return CreateTokenEffect.artifact("Incubator").withActivatedAbilities(List.of(transform))
                .withPlusOnePlusOneCounters(counters);
    }
}
