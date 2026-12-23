package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "ECL", collectorNumber = "186")
@CardRegistration(set = "ECL", collectorNumber = "327")
public class MutableExplorer extends Card {

    public MutableExplorer() {
        CreateTokenEffect mutavaultToken = new CreateTokenEffect(
                CardType.LAND,
                1,
                "Mutavault",
                0,
                0,
                null,
                null,
                List.of(),
                Set.of(),
                Set.of(),
                false,
                true,
                List.of(),
                List.of(new ActivatedAbility(
                        false,
                        "{1}",
                        List.of(new AnimatePermanentsEffect(2, 2, CardSubtype.creatureTypes(), Set.of())),
                        "{1}: This token becomes a 2/2 creature with all creature types until end of turn. It's still a land."
                ), ManaAbilities.tapFor(ManaColor.COLORLESS)),
                false,
                false,
                false,
                0,
                Set.of()
        );

        addTrigger(Triggers.enters(ObjectRelation.THIS), mutavaultToken);
    }
}
