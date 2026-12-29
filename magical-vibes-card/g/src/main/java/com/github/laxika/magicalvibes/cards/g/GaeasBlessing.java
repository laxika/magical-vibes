package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleGraveyardIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DOM", collectorNumber = "161")
@CardRegistration(set = "WTH", collectorNumber = "129")
@CardRegistration(set = "TSB", collectorNumber = "77")
@CardRegistration(set = "EMA", collectorNumber = "168")
@CardRegistration(set = "DDR", collectorNumber = "10")
@CardRegistration(set = "SLD", collectorNumber = "735")
@CardRegistration(set = "SLD", collectorNumber = "1303")
@CardRegistration(set = "MB1", collectorNumber = "161")
public class GaeasBlessing extends Card {

    public GaeasBlessing() {
        addSpellEffect(PutCardsIntoLibraryEffect.shuffledIn(
                Subjects.targetCardsFromTargetPlayersGraveyard(null, 3))
                .alwaysShuffling(Subjects.targetPlayer()));
        addSpellEffect(new DrawCardEffect(1));
        addTrigger(Triggers.putIntoGraveyardFrom(Zone.LIBRARY, ObjectRelation.THIS), new ShuffleGraveyardIntoLibraryEffect(false));
    }
}
