package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "MSH", collectorNumber = "162")
public class CallDamageControl extends Card {

    public CallDamageControl() {
        CardAnyOfPredicate artifactCreatureEnchantmentOrLand = new CardAnyOfPredicate(List.of(
                new CardTypePredicate(CardType.ARTIFACT),
                new CardTypePredicate(CardType.CREATURE),
                new CardTypePredicate(CardType.ENCHANTMENT),
                new CardTypePredicate(CardType.LAND)));
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                artifactCreatureEnchantmentOrLand, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2)
                        .choosing(new CardSubject.TargetGraveyardCards.Together.OneForEach(artifactCreatureEnchantmentOrLand.predicates()))));
    }
}
