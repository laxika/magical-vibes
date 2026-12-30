package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantColorEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "TOR", collectorNumber = "56")
@CardRegistration(set = "DMR", collectorNumber = "77")
@CardRegistration(set = "CMM", collectorNumber = "144")
@CardRegistration(set = "CMM", collectorNumber = "505")
public class ChainerDementiaMaster extends Card {

    public ChainerDementiaMaster() {
        // All Nightmares get +1/+1.
        addStaticEffect(new StaticBoostEffect(1, 1, Subjects.allCreatures(),
                new PermanentHasSubtypePredicate(CardSubtype.NIGHTMARE)));

        // {B}{B}{B}, Pay 3 life: Put target creature card from a graveyard onto the battlefield
        // under your control. That creature is black and is a Nightmare in addition to its
        // other creature types.
        addActivatedAbility(new ActivatedAbility(false, "{B}{B}{B}", List.of(
                new PayLifeCost(3),
                PutCardsOntoBattlefieldEffect.targetFromAGraveyard(new CardTypePredicate(CardType.CREATURE))
                        .enteringWith(
                                new GrantColorEffect(CardColor.BLACK, Subjects.target(), true),
                                new GrantSubtypeEffect(CardSubtype.NIGHTMARE, Subjects.target()))),
                "{B}{B}{B}, Pay 3 life: Put target creature card from a graveyard onto the battlefield under your control. "
                        + "That creature is black and is a Nightmare in addition to its other creature types."));

        // When Chainer leaves the battlefield, exile all Nightmares.
        addTrigger(Triggers.leavesBattlefield(ObjectRelation.THIS),
                ExileTargetPermanentEffect.all(new PermanentHasSubtypePredicate(CardSubtype.NIGHTMARE)));
    }
}
