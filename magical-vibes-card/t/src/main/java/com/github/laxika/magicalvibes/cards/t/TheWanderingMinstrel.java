package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ControlledPermanentsEnterUntappedEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FIN", collectorNumber = "249")
@CardRegistration(set = "FIN", collectorNumber = "403")
@CardRegistration(set = "FIN", collectorNumber = "515")
@CardRegistration(set = "FIN", collectorNumber = "548")
public class TheWanderingMinstrel extends Card {

    private static final List<CardColor> ALL_COLORS = List.of(
            CardColor.WHITE, CardColor.BLUE, CardColor.BLACK, CardColor.RED, CardColor.GREEN);

    public TheWanderingMinstrel() {
        addStaticEffect(ControlledPermanentsEnterUntappedEffect.lands());

        addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(
                        Conditions.controlsAtLeast(5, new PermanentHasSubtypePredicate(CardSubtype.TOWN))),
                CreateTokenEffect.creature("Elemental", 2, 2, ALL_COLORS, CardSubtype.ELEMENTAL));

        PermanentCount towns = new PermanentCount(
                new PermanentHasSubtypePredicate(CardSubtype.TOWN), CountScope.CONTROLLER);
        addActivatedAbility(new ActivatedAbility(
                false,
                "{3}{W}{U}{B}{R}{G}",
                List.of(BoostEffect.creaturesYouControl(
                        towns,
                        towns,
                        new PermanentNotPredicate(new PermanentIsSourceCardPredicate()))),
                "{3}{W}{U}{B}{R}{G}: Other creatures you control get +X/+X until end of turn, where X is the number of Towns you control."
        ));
    }
}
