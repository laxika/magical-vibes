package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessAtMostXPredicate;

import java.util.List;

@CardRegistration(set = "EOE", collectorNumber = "128")
public class ZeroPointBallad extends Card {

    public ZeroPointBallad() {
        PermanentPredicate creatureWithToughnessAtMostX = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentToughnessAtMostXPredicate()));
        addSpellEffect(DestroyTargetPermanentEffect.all(creatureWithToughnessAtMostX));
        addSpellEffect(new LoseLifeEffect(new XValue(), Subjects.you()));
        addSpellEffect(new ConditionalEffect(
                Conditions.xAtLeast(6),
                PutCardsOntoBattlefieldEffect.oneOf(Subjects.inAGraveyard(Subjects.cardsThisWay(
                        StepKind.DESTROY,
                        new CardTypePredicate(CardType.CREATURE))))));
    }
}
