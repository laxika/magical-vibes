package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.trigger.AbilityTrigger;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "KTK", collectorNumber = "12")
public class HeraldOfAnafenza extends Card {

    public HeraldOfAnafenza() {
        addActivatedAbility(ActivatedAbility.outlast("{2}{W}"));

        addTrigger(Triggers.youActivateAbility()
                        .withKind(AbilityTrigger.AbilityKind.OUTLAST)
                        .withSource(new PermanentIsSourceCardPredicate()),
                new CreateTokenEffect("Warrior", 1, 1, CardColor.WHITE,
                        List.of(CardSubtype.WARRIOR), Set.of(), Set.of()));
    }
}
