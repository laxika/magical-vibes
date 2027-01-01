package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MatchingCreaturesCantAttackOrBlockEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "OPC2", collectorNumber = "19")
@CardRegistration(set = "OPCA", collectorNumber = "35")
@CardRegistration(set = "MOC", collectorNumber = "146")
public class HedronFieldsOfAgadeem extends Card {

    public HedronFieldsOfAgadeem() {
        addStaticEffect(new MatchingCreaturesCantAttackOrBlockEffect(
                new PermanentPowerAtLeastPredicate(7)));

        addTrigger(Triggers.chaosEnsues(), CreateTokenEffect.colorlessCreature("Eldrazi", 7, 7, CardSubtype.ELDRAZI)
                .withAbilities(List.of(
                        new TriggeredAbility(Triggers.attacks(), new SacrificePermanentsEffect(
                        1, new PermanentTruePredicate(), Subjects.defendingPlayer())))));
    }
}
