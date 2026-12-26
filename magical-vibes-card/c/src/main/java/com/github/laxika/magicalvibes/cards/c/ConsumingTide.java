package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PlayersMeeting;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

@CardRegistration(set = "VOW", collectorNumber = "53")
@CardRegistration(set = "DBL", collectorNumber = "320")
public class ConsumingTide extends Card {

    public ConsumingTide() {
        PermanentPredicate nonland = new PermanentNotPredicate(new PermanentIsLandPredicate());
        addSpellEffect(ChoosePermanentsEffect.eachChoosesOne(Subjects.eachPlayer(),
                Subjects.controlledBy(Subjects.eachPlayer(), nonland), "a nonland permanent"));
        addSpellEffect(new ReturnToHandEffect(Subjects.except(Subjects.controlledBy(Subjects.eachPlayer(), nonland),
                Subjects.thisWay(StepKind.CHOOSE))));
        addSpellEffect(new DrawCardEffect(new PlayersMeeting(Conditions.anOpponentHasMore(new CardsInHand(CountScope.CONTROLLER)))));
    }
}
