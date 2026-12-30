package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.filter.PermanentStatAmountPredicate.Stat;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.PlayerCount;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.condition.ControllerTurn;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardHasGreatestAmongCardsPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "PIP", collectorNumber = "96")
@CardRegistration(set = "PIP", collectorNumber = "409")
@CardRegistration(set = "PIP", collectorNumber = "624")
@CardRegistration(set = "PIP", collectorNumber = "937")
public class CaitCageBrawler extends Card {

    public CaitCageBrawler() {
        // During your turn, Cait has indestructible.
        addStaticEffect(new ConditionalEffect(new ControllerTurn(),
                new GrantKeywordEffect(Keyword.INDESTRUCTIBLE, Subjects.source())));

        // Whenever Cait attacks, you and defending player each draw a card, then discard a card.
        // Put two +1/+1 counters on Cait if you discarded the card with the greatest mana value or tied for it.
        PlayerSubject youAndDefendingPlayer = Subjects.allOf(Subjects.you(), Subjects.defendingPlayer());
        PlayerSubject discardedTheGreatest = Subjects.playersThisWay(StepKind.DISCARD,
                new CardHasGreatestAmongCardsPredicate(Stat.MANA_VALUE, Subjects.cardsThisWay(StepKind.DISCARD)));
        addTrigger(Triggers.attacks(),
                new DrawCardEffect(1, youAndDefendingPlayer),
                new DiscardEffect(1, youAndDefendingPlayer),
                new ConditionalEffect(
                        AmountComparison.atLeast(new PlayerCount(Subjects.matching(discardedTheGreatest,
                                new PlayerRelationPredicate(PlayerRelation.SELF))), 1),
                        PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE, 2)));
    }
}
