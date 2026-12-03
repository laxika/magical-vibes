package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "PLS", collectorNumber = "28")
public class PlanarOverlay extends Card {

    public PlanarOverlay() {
        addSpellEffect(ChoosePermanentsEffect.eachChoosesOneOfEach(Subjects.eachPlayer(), Subjects.allLands(),
                "a land of each basic land type",
                ChoosePermanentsEffect.Each.ofSubtypes(CardSubtype.basicLandTypes())));
        addSpellEffect(new ReturnToHandEffect(Subjects.thisWay(StepKind.CHOOSE)));
    }
}
