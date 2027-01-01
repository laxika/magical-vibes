package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaValueParity;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.filter.CardManaValueParityPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

/** Back face of Soundwave, Sonic Spy. */
public class SoundwaveSuperiorCaptain extends Card {

    public SoundwaveSuperiorCaptain() {
        CreateTokenEffect ravage =
                CreateTokenEffect.noncreature(CardType.ARTIFACT, "Ravage", List.of(CardColor.BLACK), CardSubtype.ROBOT)
                        .withPowerToughness(3, 3).withTypes(CardType.CREATURE).legendary()
                        .withKeywords(Keyword.MENACE, Keyword.DEATHTOUCH);
        CreateTokenEffect laserbeak =
                CreateTokenEffect.noncreature(CardType.ARTIFACT, "Laserbeak", List.of(CardColor.BLUE),
                        CardSubtype.ROBOT)
                        .withPowerToughness(2, 2).withTypes(CardType.CREATURE).legendary()
                        .withKeywords(Keyword.FLYING, Keyword.HEXPROOF);

        addTrigger(Triggers.youCastSpell().withFilter(new CardManaValueParityPredicate(ManaValueParity.ODD)),
                SequenceEffect.of(new TransformSelfEffect(),
                        new ConditionalEffect(HappenedThisWay.transformed(), ravage)));
        addTrigger(Triggers.youCastSpell().withFilter(new CardManaValueParityPredicate(ManaValueParity.EVEN)),
                SequenceEffect.of(new TransformSelfEffect(),
                        new ConditionalEffect(HappenedThisWay.transformed(), laserbeak)));
    }
}
