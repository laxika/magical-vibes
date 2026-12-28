package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SetAllOwnCreaturesBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;

@CardRegistration(set = "ELD", collectorNumber = "312")
public class OkosHospitality extends Card {

    public OkosHospitality() {
        addSpellEffect(new SetAllOwnCreaturesBasePowerToughnessEffect(3, 3));
        addSpellEffect(new MayEffect(
                new SearchLibraryEffect(
                        new CardNamedPredicate("Oko, the Trickster")).andOrIn(Zone.GRAVEYARD),
                "Search your library and/or graveyard for a card named Oko, the Trickster?"));
    }
}
