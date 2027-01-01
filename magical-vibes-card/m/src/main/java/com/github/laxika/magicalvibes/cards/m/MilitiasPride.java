package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "LRW", collectorNumber = "30")
public class MilitiasPride extends Card {

    public MilitiasPride() {
        // Whenever a nontoken creature you control attacks, you may pay {W}. If you do,
        // create a 1/1 white Kithkin Soldier creature token that's tapped and attacking.
        addTrigger(Triggers.creatureYouControlAttacks()
                        .withFilter(new PermanentNotPredicate(new PermanentIsTokenPredicate())),
                UnlessPaysEffect.youMayPay("{W}",
                        CreateTokenEffect.creature("Kithkin Soldier", 1, 1, CardColor.WHITE,
                                CardSubtype.KITHKIN, CardSubtype.SOLDIER)
                                .tappedAndAttacking()).withPrompt("Pay {W} to create a 1/1 white Kithkin Soldier token that's tapped and attacking?"));
    }
}
