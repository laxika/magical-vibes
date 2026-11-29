package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ExileXCardsFromGraveyardCastingCost;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.AmassGoblinsEffect;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;

import java.util.List;

@CardRegistration(set = "LTC", collectorNumber = "70")
@CardRegistration(set = "LTC", collectorNumber = "150")
@CardRegistration(set = "LTC", collectorNumber = "480")
public class SummonsOfSaruman extends Card {

    public SummonsOfSaruman() {
        addSpellEffect(new AmassGoblinsEffect(new XValue(), CardSubtype.ORC));
        addSpellEffect(new MillEffect(new XValue(), Subjects.you()));
        addSpellEffect(CastCardsWithoutPayingManaCostEffect.upTo(1,
                        Subjects.cardsThisWay(StepKind.MILL, CardPredicateUtils.instantOrSorcery()))
                .withTotalManaValueAtMost(new XValue()));
        addCastingOption(new FlashbackCast(List.of(
                new ManaCastingCost("{3}{U}{R}"),
                new ExileXCardsFromGraveyardCastingCost(null, null))));
    }
}
