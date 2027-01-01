package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;

@CardRegistration(set = "TSP", collectorNumber = "280")
@CardRegistration(set = "TSR", collectorNumber = "288")
@CardRegistration(set = "C13", collectorNumber = "331")
public class UrzasFactory extends Card {

    public UrzasFactory() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{7}",
                List.of(CreateTokenEffect.colorlessCreature("Assembly-Worker", 2, 2, CardSubtype.ASSEMBLY_WORKER)
                        .withTypes(CardType.ARTIFACT)),
                "{7}, {T}: Create a 2/2 colorless Assembly-Worker artifact creature token."
        ));
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.COLORLESS));
    }
}
