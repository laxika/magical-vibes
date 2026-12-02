package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "WHO", collectorNumber = "94")
@CardRegistration(set = "WHO", collectorNumber = "981")
@CardRegistration(set = "WHO", collectorNumber = "390")
@CardRegistration(set = "WHO", collectorNumber = "699")
public class RyanSinclair extends Card {

    public RyanSinclair() {
        // "If it's a spell with mana value less than or equal to Ryan's power": Ryan's power as the ability resolves,
        // else as it last existed (CR 608.2h); an adventurer card may be cast as its Adventure when that fits.
        addTrigger(Triggers.attacks(),
                ExileCardsFromTopUntilEffect.untilNonland(Subjects.you()),
                CastCardsWithoutPayingManaCostEffect.upTo(1,
                                Subjects.cardsThisWay(StepKind.EXILE, ExileCardsFromTopUntilEffect.NONLAND))
                        .withTotalManaValueAtMost(new SourcePower()),
                PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.cardsThisWay(StepKind.EXILE)));
    }
}
