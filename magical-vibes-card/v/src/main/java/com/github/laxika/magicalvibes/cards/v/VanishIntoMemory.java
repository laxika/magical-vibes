package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "CSP", collectorNumber = "133")
@CardRegistration(set = "DDI", collectorNumber = "31")
@CardRegistration(set = "MM3", collectorNumber = "199")
@CardRegistration(set = "AFC", collectorNumber = "196")
public class VanishIntoMemory extends Card {

    public VanishIntoMemory() {
        target(TargetFilters.creature())
                .addSpellEffect(new ExileTargetPermanentEffect())
                .addSpellEffect(new DrawCardEffect(AmountThisWay.exiledPower(), Subjects.you()))
                .addSpellEffect(RegisterDelayedStepTriggerEffect.aboutExiled(Triggers.upkeep(ActivePlayer.YOU),
                        new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.EXILE)),
                        new DiscardEffect(AmountThisWay.returnedToughness(), Subjects.you())));
    }
}
