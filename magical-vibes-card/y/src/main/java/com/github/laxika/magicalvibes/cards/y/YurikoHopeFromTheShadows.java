package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneAtTriggerTimeEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "226")
public class YurikoHopeFromTheShadows extends Card {

    public YurikoHopeFromTheShadows() {
        // When Yuriko enters, choose one —
        // • Target creature gets -X/-0 until end of turn, where X is the number of cards in your graveyard.
        // • Surveil 2.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new ChooseOneAtTriggerTimeEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Target creature gets -X/-0",
                        BoostEffect.target(
                                new Scaled(new CardsInGraveyard(null, CountScope.CONTROLLER), -1),
                                new Fixed(0)),
                        TargetFilters.creature()
                ),
                new ChooseOneEffect.ChooseOneOption(
                        "Surveil 2",
                        new SurveilEffect(2)
                )
        ))));
    }
}
