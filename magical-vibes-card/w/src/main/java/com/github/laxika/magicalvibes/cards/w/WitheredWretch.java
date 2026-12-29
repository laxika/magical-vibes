package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "TSB", collectorNumber = "54")
@CardRegistration(set = "LGN", collectorNumber = "86")
@CardRegistration(set = "HOP", collectorNumber = "45")
@CardRegistration(set = "SCD", collectorNumber = "120")
public class WitheredWretch extends Card {

    public WitheredWretch() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}",
                List.of(ExileCardsEffect.cards(Subjects.targetCard(null, GraveyardSearchScope.ALL_GRAVEYARDS))),
                "{1}: Exile target card from a graveyard."
        ));
    }
}
