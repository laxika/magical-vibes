package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileSelfFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "M15", collectorNumber = "115")
@CardRegistration(set = "C20", collectorNumber = "137")
@CardRegistration(set = "C19", collectorNumber = "130")
@CardRegistration(set = "C18", collectorNumber = "118")
public class SoulOfInnistrad extends Card {

    public SoulOfInnistrad() {
        // {3}{B}{B}: Return up to three target creature cards from your graveyard to your hand.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{3}{B}{B}",
                List.of(returnUpToThreeCreatureCards()),
                "{3}{B}{B}: Return up to three target creature cards from your graveyard to your hand."
        ));

        // {3}{B}{B}, Exile this card from your graveyard: Return up to three target creature cards
        // from your graveyard to your hand.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{3}{B}{B}",
                List.of(new ExileSelfFromGraveyardCost(), returnUpToThreeCreatureCards()),
                "{3}{B}{B}, Exile this card from your graveyard: Return up to three target creature "
                        + "cards from your graveyard to your hand."
        ));
    }

    private static PutCardsIntoHandEffect returnUpToThreeCreatureCards() {
        return new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                new CardTypePredicate(CardType.CREATURE), GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 3));
    }
}
