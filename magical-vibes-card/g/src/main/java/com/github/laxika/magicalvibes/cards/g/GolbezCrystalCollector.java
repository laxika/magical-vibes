package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FIN", collectorNumber = "225")
@CardRegistration(set = "FIN", collectorNumber = "395")
@CardRegistration(set = "FIN", collectorNumber = "490")
@CardRegistration(set = "FIN", collectorNumber = "540")
public class GolbezCrystalCollector extends Card {

    public GolbezCrystalCollector() {
        addTrigger(Triggers.enters(Triggers.ARTIFACT, ObjectRelation.YOU_CONTROL), new SurveilEffect(1));

        PutCardsIntoHandEffect returnCreature = PutCardsIntoHandEffect.targetFromYourGraveyard(
                new CardTypePredicate(CardType.CREATURE));
        PermanentIsArtifactPredicate artifact = new PermanentIsArtifactPredicate();

        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(Conditions.controlsAtLeast(4, artifact)),
                SequenceEffect.of(
                        returnCreature,
                        new ConditionalEffect(
                                Conditions.controlsAtLeast(8, artifact),
                                new LoseLifeEffect(AmountThisWay.returnedPower(), Subjects.eachOpponent()))));
    }
}
