package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "12")
public class HexhavenBattalion extends Card {

    public HexhavenBattalion() {
        // Create three 2/2 colorless Wizard Soldier creature tokens named Cadet. Empower Jace 2.
        addSpellEffect(new CreateTokenEffect(3, "Cadet", 2, 2, null,
                List.of(CardSubtype.WIZARD, CardSubtype.SOLDIER), Set.of(), Set.of()));
        addSpellEffect(new EmpowerJaceEffect(2));

        // Basic landcycling {2} — discard cost is intrinsic.
        addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(false, "{2}",
                List.of(new SearchLibraryEffect(CardPredicateUtils.basicLand())),
                "Basic landcycling {2} ({2}, Discard this card: Search your library for a basic land card, "
                        + "reveal it, put it into your hand, then shuffle.)"));
    }
}
