package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import java.util.List;

@CardRegistration(set = "USG", collectorNumber = "96")
@CardRegistration(set = "SPG", collectorNumber = "21")
@CardRegistration(set = "MAR", collectorNumber = "60")
@CardRegistration(set = "MB2", collectorNumber = "171")
public class ShowAndTell extends Card {

    public ShowAndTell() {
        addSpellEffect(PutCardsOntoBattlefieldEffect.fromHandsOf(Subjects.eachPlayer(),
                new CardAnyOfPredicate(List.of(
                        new CardTypePredicate(CardType.ARTIFACT),
                        new CardTypePredicate(CardType.CREATURE),
                        new CardTypePredicate(CardType.ENCHANTMENT),
                        new CardTypePredicate(CardType.LAND))),
                "an artifact, creature, enchantment, or land card"));
    }
}
