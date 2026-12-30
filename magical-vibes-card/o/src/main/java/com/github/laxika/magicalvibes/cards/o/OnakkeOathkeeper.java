package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.ExileSelfFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RequirePaymentToAttackEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "CMM", collectorNumber = "722")
@CardRegistration(set = "CMM", collectorNumber = "755")
public class OnakkeOathkeeper extends Card {

    public OnakkeOathkeeper() {
        // Creatures attacking a planeswalker you control cost its controller {1} per creature.
        addStaticEffect(RequirePaymentToAttackEffect.planeswalkersOnly(1));

        // {4}{W}{W}, Exile this card from your graveyard: Return target planeswalker card
        // from your graveyard to the battlefield.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{4}{W}{W}",
                List.of(
                        new ExileSelfFromGraveyardCost(),
                        PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(
                                CardType.PLANESWALKER))),
                "{4}{W}{W}, Exile this card from your graveyard: Return target planeswalker card from your graveyard to the battlefield."
        ));
    }
}
