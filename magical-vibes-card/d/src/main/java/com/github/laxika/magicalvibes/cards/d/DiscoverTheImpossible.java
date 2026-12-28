package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import java.util.List;

@CardRegistration(set = "NEO", collectorNumber = "50")
public class DiscoverTheImpossible extends Card {

    public DiscoverTheImpossible() {
        addSpellEffect(LookAtTopCardsEffect.exileOneFaceDownRestOnBottomRandom(5));
        addSpellEffect(CastCardEffect.of(Subjects.cardsThisWay(StepKind.EXILE), new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.INSTANT), new CardMaxManaValuePredicate(2))))
                .ifTheSpellMatchesFilter().withoutPayingItsManaCost());
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.EXILE)));
    }
}
