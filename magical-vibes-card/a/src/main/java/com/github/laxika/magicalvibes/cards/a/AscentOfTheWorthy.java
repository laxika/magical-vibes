package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RedirectDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "KHM", collectorNumber = "202")
public class AscentOfTheWorthy extends Card {

    public AscentOfTheWorthy() {
        addTrigger(Triggers.chapter(1), chosenCreatureTakesYourCreaturesDamage());

        addTrigger(Triggers.chapter(2), chosenCreatureTakesYourCreaturesDamage());

        addTrigger(Triggers.chapter(3), PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.CREATURE))
                .withCounters(CounterType.FLYING, 1)
                .enteringWith(new GrantSubtypeEffect(CardSubtype.ANGEL, Subjects.target()),
                        new GrantSubtypeEffect(CardSubtype.WARRIOR, Subjects.target())));
    }

    /**
     * "Choose a creature you control. Until your next turn, all damage that would be dealt to creatures you control is
     * dealt to that creature instead."
     */
    private static SequenceEffect chosenCreatureTakesYourCreaturesDamage() {
        return SequenceEffect.of(
                ChoosePermanentsEffect.exactly(1, Subjects.controlledBy(Subjects.you(),
                        new PermanentIsCreaturePredicate()), "a creature you control"),
                RedirectDamageEffect.to(Subjects.thisWay(StepKind.CHOOSE))
                        .dealtTo(Subjects.creaturesYouControl())
                        .lasting(Duration.UNTIL_YOUR_NEXT_TURN));
    }
}
