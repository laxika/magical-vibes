package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "KTK", collectorNumber = "185")
public class MarduAscendancy extends Card {

    public MarduAscendancy() {
        addTrigger(Triggers.creatureYouControlAttacks()
                        .withFilter(new PermanentNotPredicate(new PermanentIsTokenPredicate())),
                CreateTokenEffect.creature("Goblin", 1, 1, CardColor.RED, CardSubtype.GOBLIN).tappedAndAttacking());

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(new SacrificeSelfCost(), BoostEffect.creaturesYouControl(0, 3)),
                "Sacrifice Mardu Ascendancy: Creatures you control get +0/+3 until end of turn."
        ));
    }
}
