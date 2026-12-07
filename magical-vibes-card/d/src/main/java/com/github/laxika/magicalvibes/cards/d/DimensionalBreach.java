package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SCG", collectorNumber = "9")
public class DimensionalBreach extends Card {

    public DimensionalBreach() {
        addSpellEffect(ExileTargetPermanentEffect.all(new PermanentTruePredicate()));
        addSpellEffect(RegisterDelayedStepTriggerEffect.aboutExiled(Triggers.upkeep(ActivePlayer.ANY),
                ChooseCardEffect.oneOf(Subjects.cardsThisWay(StepKind.EXILE), "an exiled card you own")
                        .eachChooses(Subjects.activePlayer()),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)))
                .forAsLongAsAnyRemainExiled());
    }
}
