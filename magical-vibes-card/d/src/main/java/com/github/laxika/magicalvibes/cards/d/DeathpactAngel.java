package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "GTC", collectorNumber = "153")
@CardRegistration(set = "GK2", collectorNumber = "38")
public class DeathpactAngel extends Card {

    private static final String NAME = "Deathpact Angel";

    public DeathpactAngel() {
        final ActivatedAbility tokenAbility = new ActivatedAbility(
                true,
                "{3}{W}{B}{B}",
                List.of(
                        new SacrificeSelfCost(),
                        PutCardsOntoBattlefieldEffect.fromYourGraveyard(
                                new Fixed(1),
                                new CardNamedPredicate(NAME),
                                "a card named Deathpact Angel")),
                "{3}{W}{B}{B}, {T}, Sacrifice this token: Return a card named " + NAME
                        + " from your graveyard to the battlefield."
        );

        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.creature("Cleric", 1, 1, List.of(CardColor.WHITE, CardColor.BLACK),
                        CardSubtype.CLERIC)
                        .withActivatedAbilities(List.of(tokenAbility)));
    }
}
