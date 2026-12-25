package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;
import com.github.laxika.magicalvibes.model.effect.ImprintFromTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PlayImprintedCardWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "LRW", collectorNumber = "269")
@CardRegistration(set = "SLD", collectorNumber = "438")
public class HowltoothHollow extends Card {

    public HowltoothHollow() {
        // Hideaway 4 — when this enters, look at the top four cards, exile one face down, rest on bottom.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new ImprintFromTopCardsEffect(4, true));
        // This land enters tapped.
        addStaticEffect(new EntersTappedEffect());
        // {B}, {T}: You may play the exiled card without paying its mana cost if each player has no cards in hand.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{B}",
                List.of(new ConditionalEffect(Conditions.eachPlayer(Conditions.noCardsInHand()),
                        new PlayImprintedCardWithoutPayingManaCostEffect())),
                "{B}, {T}: You may play the exiled card without paying its mana cost if each player has no cards in hand."
        ));
        // {T}: Add {B}.
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.BLACK));
    }
}
