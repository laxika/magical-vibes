package com.github.laxika.magicalvibes.cards.n;

import java.util.List;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedControllerSpellCastTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "TLE", collectorNumber = "94")
public class NightmaresAndDaydreams extends Card {

    private static final CardPredicate INSTANT_OR_SORCERY = new CardAnyOfPredicate(List.of(
            new CardTypePredicate(CardType.INSTANT),
            new CardTypePredicate(CardType.SORCERY)));
    private static final TargetFilter ANY_PLAYER = new PlayerPredicateTargetFilter(
            new PlayerRelationPredicate(PlayerRelation.ANY), "Target must be a player");

    public NightmaresAndDaydreams() {
        addMillChapter(1);
        addMillChapter(2);
        addMillChapter(3);

        Condition twentyCards = Conditions.anyPlayer(Conditions.cardsInGraveyardAtLeast(20));
        addTrigger(Triggers.chapter(4),
                new ConditionalEffect(twentyCards, new DrawCardEffect(3)),
                new ConditionalEffect(new NotCondition(twentyCards), new DrawCardEffect(1)));
    }

    private void addMillChapter(int chapter) {
        addTrigger(Triggers.chapter(chapter), RegisterDelayedControllerSpellCastTriggerEffect.untilYourNextTurn(
                INSTANT_OR_SORCERY, List.of(new MillEffect(new EventValue(), Subjects.targetPlayer())))
                .withTargetFilter(ANY_PLAYER));
    }
}
