package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "HBG", collectorNumber = "105")
public class StickTogether extends Card {

    public StickTogether() {
        addSpellEffect(ChoosePermanentsEffect.eachChoosesUpToOneOfEach(Subjects.eachPlayer(), Subjects.allCreatures(),
                        "a party", ChoosePermanentsEffect.Each.ofSubtypes(List.of(
                                CardSubtype.CLERIC, CardSubtype.ROGUE, CardSubtype.WARRIOR, CardSubtype.WIZARD)))
                .offeringEachOnce());
        addSpellEffect(new SacrificeSelfEffect(
                Subjects.except(Subjects.allCreatures(), Subjects.thisWay(StepKind.CHOOSE)), Subjects.eachPlayer()));
    }
}
