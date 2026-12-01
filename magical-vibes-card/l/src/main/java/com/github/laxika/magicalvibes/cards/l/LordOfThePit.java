package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "10E", collectorNumber = "154")
@CardRegistration(set = "DVD", collectorNumber = "30")
@CardRegistration(set = "5ED", collectorNumber = "174")
@CardRegistration(set = "4ED", collectorNumber = "144")
@CardRegistration(set = "3ED", collectorNumber = "116")
@CardRegistration(set = "SUM", collectorNumber = "116")
@CardRegistration(set = "DDC", collectorNumber = "30")
@CardRegistration(set = "IMA", collectorNumber = "96")
@CardRegistration(set = "SLD", collectorNumber = "715")
@CardRegistration(set = "SLD", collectorNumber = "893")
@CardRegistration(set = "SLD", collectorNumber = "1857")
@CardRegistration(set = "2ED", collectorNumber = "115")
@CardRegistration(set = "LEA", collectorNumber = "114")
@CardRegistration(set = "LEB", collectorNumber = "115")
public class LordOfThePit extends Card {

    public LordOfThePit() {
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), SequenceEffect.of(
                new SacrificePermanentsEffect(1, new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentNotPredicate(new PermanentIsSourceCardPredicate()))), Subjects.you()),
                new ConditionalEffect(new NotCondition(HappenedThisWay.sacrificed()),
                        DealDamageEffect.to(Subjects.you(), 7))));
    }
}
