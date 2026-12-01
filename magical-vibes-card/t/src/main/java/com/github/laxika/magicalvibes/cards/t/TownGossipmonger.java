package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.i.IncitedRabble;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;

import java.util.List;

@CardRegistration(set = "INR", collectorNumber = "46")
@CardRegistration(set = "INR", collectorNumber = "451")
@CardRegistration(set = "SOI", collectorNumber = "46")
@CardRegistration(set = "SIR", collectorNumber = "53")
public class TownGossipmonger extends Card {

    public TownGossipmonger() {
        setBackFaceCard(new IncitedRabble());

        // {T}, Tap an untapped creature you control: Transform this creature.
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate(), true)
                                .withDescription("creature"),
                        new TransformSelfEffect()),
                "{T}, Tap an untapped creature you control: Transform this creature."
        ));
    }

    @Override
    public String getBackFaceClassName() {
        return "IncitedRabble";
    }
}
