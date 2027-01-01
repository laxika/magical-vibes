package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MOM", collectorNumber = "106")
public class GiftOfCompleation extends Card {

    public GiftOfCompleation() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), incubatorToken());
        addTrigger(Triggers.dies(
                        new PermanentHasSubtypePredicate(CardSubtype.PHYREXIAN),
                        ObjectRelation.YOU_CONTROL),
                new SurveilEffect(1));
    }

    private static CreateTokenEffect incubatorToken() {
        ActivatedAbility transform = new ActivatedAbility(
                false,
                "{2}",
                List.of(new TransformSelfEffect()),
                "{2}: Transform this token."
        );
        return CreateTokenEffect.artifact("Incubator").withActivatedAbilities(List.of(transform))
                .withPlusOnePlusOneCounters(3);
    }
}
