package com.github.laxika.magicalvibes.cards.q;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "SOC", collectorNumber = "7")
public class QuintoriusHistoryChaser extends Card {

    public QuintoriusHistoryChaser() {
        addTrigger(new TriggerCondition(Triggers.leavesGraveyard(null, ObjectRelation.YOU_OWN)),
                TriggerOptions.ONE_OR_MORE,
                        CreateTokenEffect.creature("Spirit", 3, 2, List.of(CardColor.RED, CardColor.WHITE),
                                CardSubtype.SPIRIT));

        addActivatedAbility(new ActivatedAbility(
                +1,
                List.of(new MayEffect(
                        SequenceEffect.of(
                                new DiscardEffect(1, Subjects.you()),
                                new ConditionalEffect(HappenedThisWay.discarded(),
                                        SequenceEffect.of(
                                                new DrawCardEffect(2),
                                                new MillEffect(1, Subjects.you())))),
                        "Discard a card?")),
                "+1: You may discard a card. If you do, draw two cards, then mill a card."
        ));

        addActivatedAbility(new ActivatedAbility(
                -4,
                List.of(new GrantKeywordEffect(
                        Set.of(Keyword.DOUBLE_STRIKE, Keyword.VIGILANCE),
                        Subjects.permanentsYouControl(),
                        new PermanentHasSubtypePredicate(CardSubtype.SPIRIT))),
                "−4: Spirits you control gain double strike and vigilance until end of turn."
        ));
    }
}
