package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "C15", collectorNumber = "11")
public class Gigantoplasm extends Card {

    public Gigantoplasm() {
        ActivatedAbility basePowerAndToughnessAbility = new ActivatedAbility(
                false,
                "{X}",
                List.of(new SetBasePowerToughnessToAmountEffect(
                        new XValue(), new XValue(), Subjects.source())),
                "{X}: This creature has base power and toughness X/X.")
                .withXValue();

        addStaticEffect(CopyPermanentOnEnterEffect.of(new PermanentIsCreaturePredicate(), "creature")
                .except(CopyExceptions.withAbilities(basePowerAndToughnessAbility)));
    }
}
