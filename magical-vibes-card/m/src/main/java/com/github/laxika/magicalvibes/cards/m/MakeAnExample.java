package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SeparateIntoPilesEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "NCC", collectorNumber = "37")
@CardRegistration(set = "NCC", collectorNumber = "138")
public class MakeAnExample extends Card {

    public MakeAnExample() {
        addSpellEffect(SeparateIntoPilesEffect.eachSeparatesTheirOwn(
                Subjects.controlledBy(Subjects.eachOpponent(), new PermanentIsCreaturePredicate()), Subjects.you(),
                "creatures"));
        addSpellEffect(new SacrificeSelfEffect(Subjects.thisWay(StepKind.CHOOSE), Subjects.eachOpponent()));
    }
}
