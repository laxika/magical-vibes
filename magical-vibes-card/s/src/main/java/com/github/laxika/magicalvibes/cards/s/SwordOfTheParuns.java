package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.EnchantedPermanentConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

import java.util.List;

@CardRegistration(set = "GPT", collectorNumber = "156")
@CardRegistration(set = "RVR", collectorNumber = "270")
@CardRegistration(set = "C13", collectorNumber = "264")
@CardRegistration(set = "CMA", collectorNumber = "234")
public class SwordOfTheParuns extends Card {

    public SwordOfTheParuns() {
        addStaticEffect(new EnchantedPermanentConditionalEffect(
                new PermanentIsTappedPredicate(),
                new StaticBoostEffect(2, 0, Subjects.creaturesYouControl(),
                        new PermanentIsTappedPredicate()),
                null));
        addStaticEffect(new EnchantedPermanentConditionalEffect(
                new PermanentNotPredicate(new PermanentIsTappedPredicate()),
                new StaticBoostEffect(0, 2, Subjects.creaturesYouControl(),
                        new PermanentNotPredicate(new PermanentIsTappedPredicate())),
                null));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{3}",
                List.of(new MayEffect(
                        new ChooseOneEffect(List.of(
                                new ChooseOneEffect.ChooseOneOption(
                                        "Tap equipped creature",
                                        new TapPermanentsEffect(Subjects.attached())),
                                new ChooseOneEffect.ChooseOneOption(
                                        "Untap equipped creature",
                                        new UntapPermanentsEffect(Subjects.attached()))
                        )),
                        "Tap or untap equipped creature?"
                )),
                "{3}: You may tap or untap equipped creature."
        ));
        addActivatedAbility(new EquipActivatedAbility("{3}"));
    }
}
