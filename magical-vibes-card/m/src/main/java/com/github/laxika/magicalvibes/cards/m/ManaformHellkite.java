package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.ManaSpentToCast;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "VOW", collectorNumber = "170")
@CardRegistration(set = "SOC", collectorNumber = "248")
@CardRegistration(set = "DBL", collectorNumber = "437")
@CardRegistration(set = "TDC", collectorNumber = "224")
public class ManaformHellkite extends Card {

    public ManaformHellkite() {
        CreateTokenEffect dragonIllusion =
                CreateTokenEffect.creature("Dragon Illusion", new ManaSpentToCast(), CardColor.RED,
                        CardSubtype.DRAGON, CardSubtype.ILLUSION)
                        .withKeywords(Keyword.FLYING, Keyword.HASTE).exiledAtNextEndStep();

        addTrigger(Triggers.youCastSpell().withFilter(new CardNotPredicate(new CardTypePredicate(CardType.CREATURE))),
                dragonIllusion);
    }
}
