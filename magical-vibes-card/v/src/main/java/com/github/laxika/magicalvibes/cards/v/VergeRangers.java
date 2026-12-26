package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PlayLandsFromTopOfLibraryEffect;

@CardRegistration(set = "DSC", collectorNumber = "108")
@CardRegistration(set = "LTC", collectorNumber = "180")
@CardRegistration(set = "C20", collectorNumber = "29")
public class VergeRangers extends Card {

    public VergeRangers() {
        addStaticEffect(new LookAtTopCardOfOwnLibraryEffect());
        addStaticEffect(new ConditionalEffect(
                Conditions.anOpponentHasMore(PermanentCount.landsYouControl()), new PlayLandsFromTopOfLibraryEffect()));
    }
}
