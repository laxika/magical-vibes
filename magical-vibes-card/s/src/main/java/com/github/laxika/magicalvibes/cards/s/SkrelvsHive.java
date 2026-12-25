package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ToxicEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "ONE", collectorNumber = "34")
public class SkrelvsHive extends Card {

    public SkrelvsHive() {
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), SequenceEffect.of(
                new LoseLifeEffect(1),
                new CreateTokenEffect(
                        CardType.CREATURE,
                        1,
                        "Mite",
                        1,
                        1,
                        null,
                        null,
                        List.of(CardSubtype.PHYREXIAN, CardSubtype.MITE),
                        Set.of(Keyword.TOXIC),
                        Set.of(CardType.ARTIFACT),
                        false,
                        false,
                        List.of(
                                StaticAbility.of(SequenceEffect.of(
                                new CantBlockEffect(), new ToxicEffect(1)))),
                        List.of(),
                        false,
                        false,
                        false,
                        0,
                        Set.of()
                )));

        addStaticEffect(new ConditionalEffect(
                Conditions.anOpponent(Conditions.poisonCountersAtLeast(3)),
                new GrantKeywordEffect(Keyword.LIFELINK, Subjects.creaturesYouControl(),
                        new PermanentHasKeywordPredicate(Keyword.TOXIC))));
    }
}
