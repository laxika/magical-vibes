package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MKM", collectorNumber = "196")
public class DetectivesSatchel extends Card {

    public DetectivesSatchel() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), CreateTokenEffect.investigate(2));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(CreateTokenEffect.colorlessCreature("Thopter", 1, 1, CardSubtype.THOPTER)
                        .withTypes(CardType.ARTIFACT).withKeywords(Keyword.FLYING)),
                "{T}: Create a 1/1 colorless Thopter artifact creature token with flying. Activate only if "
                        + "you've sacrificed an artifact this turn."
        ).withActivationCondition(Conditions.sacrificedPermanentThisTurn(new CardTypePredicate(CardType.ARTIFACT)),
                "Activate only if you've sacrificed an artifact this turn."));
    }
}
