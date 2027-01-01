package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

import java.util.List;

@CardRegistration(set = "LRW", collectorNumber = "42")
public class SummonTheSchool extends Card {

    public SummonTheSchool() {
        // Create two 1/1 blue Merfolk Wizard creature tokens.
        addSpellEffect(
                CreateTokenEffect.creature("Merfolk Wizard", 1, 1, CardColor.BLUE,
                        CardSubtype.MERFOLK, CardSubtype.WIZARD)
                        .withAmount(2));

        // Tap four untapped Merfolk you control: Return this card from your graveyard to your hand.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false, null,
                List.of(
                        new TapMultiplePermanentsCost(4, new PermanentHasSubtypePredicate(CardSubtype.MERFOLK)),
                        new PutCardsIntoHandEffect(Subjects.sourceCard())),
                "Tap four untapped Merfolk you control: Return Summon the School from your graveyard to your hand."
        ));
    }
}
