package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SOC", collectorNumber = "2")
public class ExcavaTheRisenPast extends Card {

    public ExcavaTheRisenPast() {
        CardPredicate returnableCard = new CardAllOfPredicate(List.of(
                new CardAnyOfPredicate(List.of(
                        new CardTypePredicate(CardType.ARTIFACT),
                        new CardTypePredicate(CardType.CREATURE),
                        new CardAllOfPredicate(List.of(
                                new CardTypePredicate(CardType.ENCHANTMENT),
                                new CardNotPredicate(new CardIsAuraPredicate()))))),
                new CardMaxManaValuePredicate(3)));

        addTrigger(Triggers.attacks(),
                new PutCardsOntoBattlefieldEffect(Subjects.upToOneTargetCard(
                        returnableCard,
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
                        .underControlOf(Subjects.you())
                        .withCounters(CounterType.FINALITY, 1)
                        .enteringWith(
                                new GrantCardTypeEffect(CardType.CREATURE, Subjects.target()),
                                new GrantSubtypeEffect(CardSubtype.SPIRIT, Subjects.target()),
                                SetBasePowerToughnessEffect.indefinitely(1, 1),
                                new GrantKeywordEffect(Keyword.FLYING, Subjects.target(), Duration.PERMANENT)));
    }
}
