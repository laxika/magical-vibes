package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSpellEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;


@CardRegistration(set = "ELD", collectorNumber = "168")
public class OnceAndFuture extends Card {

    public OnceAndFuture() {
        CardSubject toHand = Subjects.targetGraveyardCards(null,
                GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1).exactly();
        CardSubject toLibrary = Subjects.targetGraveyardCards(null, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1)
                .otherThanEarlierTargets();
        addSpellEffect(new ConditionalReplacementEffect(
                Conditions.spentToCastAtLeast(3, ManaColor.GREEN),
                SequenceEffect.of(new PutCardsIntoHandEffect(toHand), PutCardsIntoLibraryEffect.onTop(toLibrary)),
                new PutCardsIntoHandEffect(Subjects.allOf(toHand, toLibrary))));
        addSpellEffect(new ExileSpellEffect());
    }
}
