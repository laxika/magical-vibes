package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "INV", collectorNumber = "18")
public class GlobalRuin extends Card {

    public GlobalRuin() {
        addSpellEffect(ChoosePermanentsEffect.eachChoosesOneOfEach(Subjects.eachPlayer(), Subjects.allLands(),
                "a land of each basic land type",
                ChoosePermanentsEffect.Each.ofSubtypes(CardSubtype.basicLandTypes())));
        addSpellEffect(new SacrificeSelfEffect(
                Subjects.except(Subjects.allLands(), Subjects.thisWay(StepKind.CHOOSE)), Subjects.eachPlayer()));
    }
}
