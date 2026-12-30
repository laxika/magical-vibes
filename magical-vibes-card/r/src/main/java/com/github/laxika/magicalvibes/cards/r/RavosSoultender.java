package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "C16", collectorNumber = "39")
public class RavosSoultender extends Card {

    public RavosSoultender() {
        // Other creatures you control get +1/+1.
        addStaticEffect(new StaticBoostEffect(1, 1, Subjects.otherCreaturesYouControl()));

        // At the beginning of your upkeep, you may return target creature card from your graveyard to your hand.
        CardTypePredicate creatureCard = new CardTypePredicate(CardType.CREATURE);
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), new MayEffect(
                PutCardsIntoHandEffect.targetFromYourGraveyard(
                        creatureCard),
                "Return the targeted creature card to your hand?"));
    }
}
