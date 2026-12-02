package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromTopUntilEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

import static com.github.laxika.magicalvibes.model.effect.Subjects.cardsThisWay;
import static com.github.laxika.magicalvibes.model.effect.Subjects.triggeringPlayer;

@CardRegistration(set = "C21", collectorNumber = "25")
@CardRegistration(set = "OTC", collectorNumber = "93")
public class DazzlingSphinx extends Card {

    public DazzlingSphinx() {
        CardPredicate instantOrSorcery = new CardAnyOfPredicate(List.of(
                new CardTypePredicate(CardType.INSTANT), new CardTypePredicate(CardType.SORCERY)));
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                new ExileCardsFromTopUntilEffect(triggeringPlayer(), instantOrSorcery),
                CastCardEffect.of(cardsThisWay(StepKind.EXILE, instantOrSorcery)).withoutPayingItsManaCost(),
                PutCardsIntoLibraryEffect.onBottomInRandomOrder(cardsThisWay(StepKind.EXILE)));
    }
}
