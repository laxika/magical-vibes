package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.SetPowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "OTJ", collectorNumber = "196")
public class BonnyPallClearcutter extends Card {

    public BonnyPallClearcutter() {
        PermanentCount landsYouControl = new PermanentCount(
                new PermanentIsLandPredicate(), CountScope.CONTROLLER);
        CreateTokenEffect beau = CreateTokenEffect.creature("Beau", 0, 0, CardColor.BLUE, CardSubtype.OX).legendary()
                .withAbilities(List.of(
                        StaticAbility.of(new SetPowerToughnessToAmountEffect(
                        landsYouControl, landsYouControl))));

        addTrigger(Triggers.enters(ObjectRelation.THIS), beau);
        addTrigger(Triggers.youAttack(),
                SequenceEffect.of(
                        new DrawCardEffect(),
                        PutCardsOntoBattlefieldEffect.fromYourHandOrGraveyard(
                                new CardTypePredicate(CardType.LAND), "a land card")));
    }
}
