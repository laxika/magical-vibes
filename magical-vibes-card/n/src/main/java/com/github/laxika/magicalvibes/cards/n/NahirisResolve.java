package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.FlickerEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "MAT", collectorNumber = "37")
@CardRegistration(set = "MAT", collectorNumber = "87")
@CardRegistration(set = "MAT", collectorNumber = "137")
@CardRegistration(set = "MAT", collectorNumber = "172")
@CardRegistration(set = "MAT", collectorNumber = "216")
public class NahirisResolve extends Card {

    public NahirisResolve() {
        addStaticEffect(new StaticBoostEffect(1, 0, Set.of(Keyword.HASTE), Subjects.creaturesYouControl()));

        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                FlickerEffect.exileControllersAnyNumberPermanentsReturnAtStep(
                        new PermanentAllOfPredicate(List.of(
                                new PermanentNotPredicate(new PermanentIsTokenPredicate()),
                                new PermanentAnyOfPredicate(List.of(
                                        new PermanentIsArtifactPredicate(),
                                        new PermanentIsCreaturePredicate())))),
                        "nontoken artifacts and/or creatures you control", TurnStep.UPKEEP, true));
    }
}
