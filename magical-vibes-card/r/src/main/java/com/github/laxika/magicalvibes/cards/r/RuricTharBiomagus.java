package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "219")
public class RuricTharBiomagus extends Card {

    public RuricTharBiomagus() {
        // "Prowess, prowess": the second, separately triggering instance (the first is the loaded keyword).
        addExtraPrintedKeywordInstances(Keyword.PROWESS, 1);

        addTrigger(Triggers.becomesTargetOfOpponentSpellOrAbility(), new DrawCardEffect());
    }
}
