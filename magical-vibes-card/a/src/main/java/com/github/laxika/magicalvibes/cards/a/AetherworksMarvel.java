package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.EnergyCountersEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PayEnergyCost;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "KLD", collectorNumber = "193")
@CardRegistration(set = "KLR", collectorNumber = "219")
@CardRegistration(set = "M3C", collectorNumber = "281")
@CardRegistration(set = "DRC", collectorNumber = "123")
public class AetherworksMarvel extends Card {

    public AetherworksMarvel() {
        addTrigger(Triggers.dies(null, ObjectRelation.YOU_CONTROL), new EnergyCountersEffect(1));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new PayEnergyCost(6),
                        LookAtTopCardsOfTargetLibraryEffect.lookingAt(6, Subjects.you()),
                        CastCardsWithoutPayingManaCostEffect.upTo(1, Subjects.cardsThisWay(StepKind.LOOK)),
                        PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.cardsThisWay(StepKind.LOOK))),
                "{T}, Pay six {E}: Look at the top six cards of your library. You may cast a spell from among them without paying its mana cost. Put the rest on the bottom of your library in a random order."
        ).withActivationCondition(Conditions.energyAtLeast(6),
                "You need at least six energy counters to activate this ability."));
    }
}
