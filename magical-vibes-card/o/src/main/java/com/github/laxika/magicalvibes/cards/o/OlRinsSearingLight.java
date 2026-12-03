package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.condition.GraveyardCardThreshold;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasGreatestPowerAmongControllerCreaturesPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "LTC", collectorNumber = "503")
@CardRegistration(set = "LTC", collectorNumber = "547")
public class OlRinsSearingLight extends Card {

    public OlRinsSearingLight() {
        // Each opponent in APNAP order chooses one of their creatures tied for greatest power, then all are exiled
        // at once; the damage reads each exiled creature's power as it last existed (its rulings).
        addSpellEffect(ChoosePermanentsEffect.eachChoosesOne(Subjects.eachOpponent(),
                Subjects.controlledBy(Subjects.eachOpponent(), new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentHasGreatestPowerAmongControllerCreaturesPredicate()))),
                "a creature with the greatest power among creatures"));
        addSpellEffect(new ExileTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)));
        addSpellEffect(new ConditionalEffect(
                new GraveyardCardThreshold(2, new CardAnyOfPredicate(List.of(
                        new CardTypePredicate(CardType.INSTANT),
                        new CardTypePredicate(CardType.SORCERY)))),
                DealDamageEffect.eachEvaluatedFor(AmountThisWay.exiledPower().controlledByYou(),
                        Subjects.eachOpponent())));
    }
}
