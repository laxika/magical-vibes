package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.amount.CardsPutIntoGraveyardThisTurn;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SetPowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "LCI", collectorNumber = "235")
@CardRegistration(set = "LCI", collectorNumber = "305")
public class TheMycotyrant extends Card {

    public TheMycotyrant() {
        PermanentCount fungiAndSaprolings = new PermanentCount(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentHasAnySubtypePredicate(Set.of(CardSubtype.FUNGUS, CardSubtype.SAPROLING)))),
                CountScope.CONTROLLER);
        addStaticEffect(new SetPowerToughnessToAmountEffect(fungiAndSaprolings, fungiAndSaprolings));
        addTrigger(Triggers.endStep(ActivePlayer.YOU), new CreateTokenEffect(
                CardType.CREATURE,
                new CardsPutIntoGraveyardThisTurn(new CardIsPermanentPredicate(), CountScope.CONTROLLER),
                "Fungus",
                1,
                1,
                CardColor.BLACK,
                null,
                List.of(CardSubtype.FUNGUS),
                Set.of(),
                Set.of(),
                false,
                false,
                List.of(StaticAbility.of(new CantBlockEffect())),
                List.of(),
                false,
                false,
                false,
                0,
                Set.of()
        ));
    }
}
