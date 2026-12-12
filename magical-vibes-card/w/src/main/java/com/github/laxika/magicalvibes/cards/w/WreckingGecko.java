package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "120")
public class WreckingGecko extends Card {

    public WreckingGecko() {
        // Ward {2}
        addTrigger(Triggers.becomesTargetOfOpponentSpellOrAbility(), UnlessPaysEffect.counterUnlessPays(2));

        // {6}{G}{G}: This creature gets +4/+4 and gains trample until end of turn.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{6}{G}{G}",
                List.of(BoostEffect.self(4, 4), new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.source())),
                "{6}{G}{G}: This creature gets +4/+4 and gains trample until end of turn."
        ));
    }
}
