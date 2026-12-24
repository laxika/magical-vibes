package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.condition.TriggeringCardMatches;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.CardKeywordPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SLD", collectorNumber = "1874")
@CardRegistration(set = "C19", collectorNumber = "37")
public class AnjeFalkenrath extends Card {

    public AnjeFalkenrath() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new DiscardCardTypeCost(null, null), new DrawCardEffect()),
                "{T}, Discard a card: Draw a card."
        ));

        // "If it has madness" is checked again as the ability resolves (CR 603.4).
        CardKeywordPredicate hasMadness = new CardKeywordPredicate(Keyword.MADNESS);
        addTrigger(Triggers.youDiscardCard().withFilter(hasMadness),
                new ConditionalEffect(new TriggeringCardMatches(hasMadness),
                        new UntapPermanentsEffect(Subjects.source())));
    }
}
