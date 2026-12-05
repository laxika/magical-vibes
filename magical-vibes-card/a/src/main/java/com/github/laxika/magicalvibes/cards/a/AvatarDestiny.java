package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.AttachedBoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "TLA", collectorNumber = "165")
public class AvatarDestiny extends Card {

    public AvatarDestiny() {
        CardsInGraveyard creatureCards = new CardsInGraveyard(
                new CardTypePredicate(CardType.CREATURE), CountScope.CONTROLLER);

        target(TargetFilters.creatureYouControl())
                .addStaticEffect(new AttachedBoostEffect(
                        creatureCards, creatureCards, Subjects.attachedCreature()))
                .addStaticEffect(new GrantSubtypeEffect(CardSubtype.AVATAR, Subjects.attachedCreature()));

        // The milled cards are found wherever they went, a public zone a replacement moved them to included
        // (CR 701.17c). This card and the chosen creature card leave together, as one event.
        addTrigger(Triggers.dies(ObjectRelation.ENCHANTED), SequenceEffect.of(
                new MillEffect(new EventValue(), Subjects.you()),
                ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.MILL, new CardTypePredicate(CardType.CREATURE)), 1,
                        "up to one creature card milled this way"),
                SequenceEffect.simultaneous(
                        new PutCardsIntoHandEffect(Subjects.sourceCard()),
                        new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
                                .underControlOf(Subjects.you()))));
    }
}
