package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CrewCost;
import com.github.laxika.magicalvibes.model.effect.FlipCoinWinEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FIC", collectorNumber = "93")
@CardRegistration(set = "FIC", collectorNumber = "183")
public class SetzerWanderingGambler extends Card {

    public SetzerWanderingGambler() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), blackjackToken());
        addTrigger(Triggers.creatureYouControlDealsCombatDamageToPlayer()
                        .withFilter(new PermanentHasSubtypePredicate(CardSubtype.VEHICLE)),
                new FlipCoinWinEffect(null));
        addTrigger(Triggers.youWinCoinFlip(), CreateTokenEffect.ofTreasureToken(2).tapped());
    }

    private static CreateTokenEffect blackjackToken() {
        return CreateTokenEffect.artifact("The Blackjack", CardSubtype.VEHICLE).withPowerToughness(3, 3).legendary()
                .withKeywords(Keyword.FLYING)
                .withActivatedAbilities(List.of(new ActivatedAbility(
                        false,
                        null,
                        List.of(new CrewCost(2), AnimatePermanentsEffect.crew()),
                        "Crew 2"
                )));
    }
}
