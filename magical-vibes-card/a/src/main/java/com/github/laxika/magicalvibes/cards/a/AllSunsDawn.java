package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;

@CardRegistration(set = "5DN", collectorNumber = "81")
@CardRegistration(set = "MM2", collectorNumber = "138")
public class AllSunsDawn extends Card {

    public AllSunsDawn() {
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.allOf(target(CardColor.WHITE),
                target(CardColor.BLUE), target(CardColor.BLACK), target(CardColor.RED), target(CardColor.GREEN))));
        addSpellEffect(new ExileSpellEffect());
    }

    /** Up to one target card of {@code color}, none that is targeted for a color before it. */
    private static CardSubject target(CardColor color) {
        return Subjects.upToOneTargetCard(new CardColorPredicate(color), GraveyardSearchScope.CONTROLLERS_GRAVEYARD)
                .otherThanEarlierTargets();
    }
}
