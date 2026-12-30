package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.CastForAlternateCost;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

@CardRegistration(set = "STX", collectorNumber = "14")
public class DevastatingMastery extends Card {

    public DevastatingMastery() {
        addCastingOption(new AlternateHandCast("{2}{W}{W}"));
        addSpellEffect(new ConditionalEffect(
                new CastForAlternateCost(),
                SequenceEffect.of(
                        ChoosePlayerEffect.opponent(),
                        ReturnToHandEffect.chosen(ChoosePermanentsEffect.upTo(2,
                                Subjects.controlledBy(Subjects.playersThisWay(StepKind.CHOOSE), nonland()),
                                "up to two nonland permanents you control to return")
                                .chosenBy(Subjects.playersThisWay(StepKind.CHOOSE))))));
        addSpellEffect(DestroyTargetPermanentEffect.all(nonland()));
    }

    private static PermanentNotPredicate nonland() {
        return new PermanentNotPredicate(new PermanentIsLandPredicate());
    }
}
