package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentsEnteredBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PowerBoostForCrewAndSaddleEffect;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "DFT", collectorNumber = "196")
public class CloudspireCoordinator extends Card {

    public CloudspireCoordinator() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new ScryEffect(2));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(CreateTokenEffect.colorlessCreature("Pilot", 1, 1, CardSubtype.PILOT)
                        .withAmount(new PermanentsEnteredBattlefieldThisTurn(
                                new CardAnyOfPredicate(List.of(
                                        new CardSubtypePredicate(CardSubtype.MOUNT),
                                        new CardSubtypePredicate(CardSubtype.VEHICLE))),
                                CountScope.CONTROLLER))
                        .withAbilities(List.of(StaticAbility.of(new PowerBoostForCrewAndSaddleEffect(2))))),
                "{T}: Create X 1/1 colorless Pilot creature tokens, where X is the number of Mounts and/or Vehicles that entered the battlefield under your control this turn."
        ));
    }
}
