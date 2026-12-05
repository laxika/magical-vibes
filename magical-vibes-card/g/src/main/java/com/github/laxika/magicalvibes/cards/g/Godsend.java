package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CantCastSpellsWithSameNameAsExiledCardEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "JOU", collectorNumber = "12")
public class Godsend extends Card {

    public Godsend() {
        addStaticEffect(new StaticBoostEffect(3, 3, Subjects.attachedCreature()));
        addStaticEffect(new CantCastSpellsWithSameNameAsExiledCardEffect(true));
        addTrigger(Triggers.blocks(), TriggerOptions.ONE_OR_MORE, exileOneOfThoseCreatures());
        addTrigger(Triggers.becomesBlocked(), TriggerOptions.ONE_OR_MORE, exileOneOfThoseCreatures());
        addActivatedAbility(new EquipActivatedAbility("{3}"));
    }

    private static CardEffect exileOneOfThoseCreatures() {
        return new MayEffect(SequenceEffect.of(
                ChoosePermanentsEffect.exactly(1, Subjects.combatOpponentsOf(Subjects.triggering()),
                        "one of those creatures to exile"),
                new ExileTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)).withSource()),
                "Exile one of those creatures?");
    }
}
