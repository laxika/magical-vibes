package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "MOR", collectorNumber = "77")
public class ScarbladeElite extends Card {

    public ScarbladeElite() {
        // {T}, Exile an Assassin card from your graveyard: Destroy target creature.
        addActivatedAbility(new ActivatedAbility(
                true, null,
                List.of(ExileCardsFromGraveyardCost.one(CardSubtype.ASSASSIN), new DestroyTargetPermanentEffect()),
                "{T}, Exile an Assassin card from your graveyard: Destroy target creature.",
                TargetFilters.creature()
        ));
    }
}
