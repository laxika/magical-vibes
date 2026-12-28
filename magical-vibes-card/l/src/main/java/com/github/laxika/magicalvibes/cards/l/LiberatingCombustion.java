package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "KLD", collectorNumber = "267")
public class LiberatingCombustion extends Card {

    public LiberatingCombustion() {
        target(TargetFilters.creature())
                .addSpellEffect(DealDamageEffect.toTargetCreature(6))
                .addSpellEffect(new MayEffect(
                        new SearchLibraryEffect(
                                new CardNamedPredicate("Chandra, Pyrogenius")).andOrIn(Zone.GRAVEYARD),
                        "Search your library and/or graveyard for a card named Chandra, Pyrogenius?"));
    }
}
