package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TurnSourceFaceUpEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "YMKM", collectorNumber = "26")
public class RoaleskPrimeSpecimen extends Card {

    public RoaleskPrimeSpecimen() {
        addMorph("{G}{U}");
        addTrigger(Triggers.turnedFaceUp(null, ObjectRelation.YOU_CONTROL),
                UnlessPaysEffect.youMayPayX("{X}", SequenceEffect.of(
                        ConjureCardsEffect.atRandomWithManaValue(CardType.CREATURE, new XValue(),
                                ConjureDestination.intoHand()),
                        new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CONJURE)).cloaked(),
                        new GrantActivatedAbilityEffect(
                                new ActivatedAbility(false, "{G/U}", List.of(new TurnSourceFaceUpEffect()),
                                        "{G/U}: Turn this creature face up."),
                                Subjects.returnedThisResolution(), null, Duration.WHILE_FACE_DOWN))));
    }
}
