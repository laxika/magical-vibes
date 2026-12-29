package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.BecomeCopyOfSubjectEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnExiledCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardHasCounterInExilePredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.ExiledCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ACR", collectorNumber = "69")
public class TheAnimus extends Card {

    public TheAnimus() {
        CardPredicate creatureCardWithMemoryCounter = new CardAllOfPredicate(List.of(
                new CardTypePredicate(CardType.CREATURE), new CardHasCounterInExilePredicate(CounterType.MEMORY)));
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                ExileCardsEffect.cards(Subjects.targetGraveyardCards(new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        new CardSupertypePredicate(CardSupertype.LEGENDARY))), GraveyardSearchScope.ALL_GRAVEYARDS, 1)),
                PutCounterOnExiledCardsEffect.onCardsExiledThisWay(CounterType.MEMORY));
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(BecomeCopyOfSubjectEffect.of(Subjects.targetExiledCard(creatureCardWithMemoryCounter))
                        .by(Subjects.target(0))
                        .lasting(Duration.UNTIL_YOUR_NEXT_TURN)),
                "{T}: Until your next turn, target legendary creature you control becomes a copy of target creature card in exile with a memory counter on it. Activate only as a sorcery.",
                null,
                null,
                null,
                ActivationTimingRestriction.SORCERY_SPEED,
                List.of(
                        new ControlledPermanentPredicateTargetFilter(
                                new PermanentAllOfPredicate(List.of(
                                        new PermanentIsCreaturePredicate(),
                                        new PermanentHasSupertypePredicate(CardSupertype.LEGENDARY))),
                                "Target must be a legendary creature you control."),
                        new ExiledCardPredicateTargetFilter(
                                creatureCardWithMemoryCounter,
                                "Target must be a creature card in exile with a memory counter on it.")
                ),
                2,
                2));
    }
}
