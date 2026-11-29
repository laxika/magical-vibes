package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;

import java.util.List;

@CardRegistration(set = "STX", collectorNumber = "176")
@CardRegistration(set = "SOC", collectorNumber = "303")
public class DeadlyBrew extends Card {

    public DeadlyBrew() {
        addSpellEffect(new SacrificePermanentsEffect(1, new PermanentAnyOfPredicate(List.of(
                new PermanentIsCreaturePredicate(), new PermanentIsPlaneswalkerPredicate())), Subjects.eachPlayer()));
        // The card is chosen after the sacrifices, and never the one you sacrificed (its rulings).
        addSpellEffect(new ConditionalEffect(HappenedThisWay.toAPlayer(StepKind.SACRIFICE, PlayerRelation.SELF),
                SequenceEffect.of(
                        ChooseCardEffect.upTo(Subjects.except(
                                Subjects.cardsInGraveyards(Subjects.you(), new CardIsPermanentPredicate()),
                                Subjects.cardsThisWay(StepKind.SACRIFICE)), 1, "another permanent card"),
                        new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)))));
    }
}
