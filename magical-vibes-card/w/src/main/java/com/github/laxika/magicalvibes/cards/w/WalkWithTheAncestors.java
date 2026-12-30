package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.DiscoverEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;

@CardRegistration(set = "LCI", collectorNumber = "218")
public class WalkWithTheAncestors extends Card {

    public WalkWithTheAncestors() {
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.upToOneTargetCard(
                new CardIsPermanentPredicate(),
                GraveyardSearchScope.CONTROLLERS_GRAVEYARD)));
        addSpellEffect(new DiscoverEffect(4));
    }
}
