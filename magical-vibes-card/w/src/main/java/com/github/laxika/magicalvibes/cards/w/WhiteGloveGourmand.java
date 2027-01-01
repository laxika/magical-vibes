package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "PIP", collectorNumber = "124")
@CardRegistration(set = "PIP", collectorNumber = "652")
public class WhiteGloveGourmand extends Card {

    public WhiteGloveGourmand() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Human Soldier", 1, 1, CardColor.WHITE,
                        CardSubtype.HUMAN, CardSubtype.SOLDIER)
                        .withAmount(2));
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(
                        Conditions.creatureDiedUnderYourControlThisTurn(new CardSubtypePredicate(CardSubtype.HUMAN))),
                CreateTokenEffect.ofFoodToken(1));
    }
}
