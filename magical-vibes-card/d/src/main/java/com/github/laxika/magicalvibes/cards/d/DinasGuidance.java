package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ChooseOneAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutExiledCardsIntoOwnersGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "SOS", collectorNumber = "184")
public class DinasGuidance extends Card {

    public DinasGuidance() {
        addSpellEffect(new SearchLibraryEffect(
                new CardTypePredicate(CardType.CREATURE), LibrarySearchDestination.REVEAL_ONLY, null, false));
        addSpellEffect(new ConditionalEffect(HappenedThisWay.searched(), new ChooseOneAtResolutionEffect(
                new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption("Put it into your hand",
                        new PutCardsIntoHandEffect(Subjects.foundThisWay())),
                new ChooseOneEffect.ChooseOneOption("Put it into your graveyard",
                        new PutExiledCardsIntoOwnersGraveyardEffect(Subjects.foundThisWay())))))));
        addSpellEffect(new ShuffleLibraryEffect(false));
    }
}
