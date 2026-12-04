package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

@CardRegistration(set = "C17", collectorNumber = "4")
public class FortunateFew extends Card {

    public FortunateFew() {
        PermanentPredicate nonland = new PermanentNotPredicate(new PermanentIsLandPredicate());
        addSpellEffect(ChoosePermanentsEffect.eachChoosesOneTheyDontControl(Subjects.eachPlayer(),
                        Subjects.controlledBy(Subjects.eachPlayer(), nonland), "a nonland permanent you don't control")
                .startingWith(ChoosePermanentsEffect.FirstChooser.YOU)
                .offeringEachOnce());
        addSpellEffect(DestroyTargetPermanentEffect.sparing(nonland, Subjects.thisWay(StepKind.CHOOSE)));
    }
}
