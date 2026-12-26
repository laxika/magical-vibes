package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "9ED", collectorNumber = "54")
@CardRegistration(set = "ONS", collectorNumber = "59")
@CardRegistration(set = "2X2", collectorNumber = "34")
@CardRegistration(set = "LTC", collectorNumber = "183")
@CardRegistration(set = "SLD", collectorNumber = "2126")
public class WeatheredWayfarer extends Card {

    public WeatheredWayfarer() {
        // {W}, {T}: Search your library for a land card, reveal it, put it into your hand,
        // then shuffle. Activate only if an opponent controls more lands than you.
        addActivatedAbility(new ActivatedAbility(
                true, "{W}",
                List.of(new SearchLibraryEffect(new CardTypePredicate(CardType.LAND))),
                "{W}, {T}: Search your library for a land card, reveal it, put it into your hand, then shuffle. Activate only if an opponent controls more lands than you."
        ).withActivationCondition(Conditions.anOpponentHasMore(PermanentCount.landsYouControl()),
                "Activate only if an opponent controls more lands than you."));
    }
}
