package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "AKH", collectorNumber = "88")
@CardRegistration(set = "AKR", collectorNumber = "103")
public class DreadWanderer extends Card {

    public DreadWanderer() {
        // This creature enters tapped.
        addStaticEffect(new EntersTappedEffect());

        // {2}{B}: Return this card from your graveyard to the battlefield. Activate only as a
        // sorcery and only if you have one or fewer cards in hand.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{2}{B}",
                List.of(new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard())),
                "{2}{B}: Return this card from your graveyard to the battlefield. Activate only as a "
                        + "sorcery and only if you have one or fewer cards in hand.",
                ActivationTimingRestriction.SORCERY_SPEED
        ).withMaxCardsInHand(1));
    }
}
