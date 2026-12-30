package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.Set;

@CardRegistration(set = "RNA", collectorNumber = "191")
public class MacabreMockery extends Card {

    public MacabreMockery() {
        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromAnOpponentsGraveyard(new CardTypePredicate(
                CardType.CREATURE)));
        addSpellEffect(BoostEffect.of(Subjects.returned(), new Fixed(2), new Fixed(0),
                Set.of(Keyword.HASTE)));
        addSpellEffect(RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(
                Triggers.endStep(ActivePlayer.ANY),
                SacrificeSelfEffect.ofTriggeringPermanent()));
    }
}
