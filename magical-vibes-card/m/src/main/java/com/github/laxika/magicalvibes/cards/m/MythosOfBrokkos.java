package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.AllConditions;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardsFromControllerGraveyardToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;

import java.util.List;

@CardRegistration(set = "IKO", collectorNumber = "168")
public class MythosOfBrokkos extends Card {

    public MythosOfBrokkos() {
        addSpellEffect(new ConditionalEffect(
                new AllConditions(List.of(
                        Conditions.spentToCast(ManaColor.BLUE),
                        Conditions.spentToCast(ManaColor.BLACK))),
                new SearchLibraryEffect(null, LibrarySearchDestination.GRAVEYARD)));
        addSpellEffect(new ReturnCardsFromControllerGraveyardToHandEffect(
                new CardIsPermanentPredicate(), new Fixed(2)));
    }
}
