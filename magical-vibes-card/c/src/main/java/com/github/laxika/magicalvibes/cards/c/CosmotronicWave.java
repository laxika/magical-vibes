package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

@CardRegistration(set = "GRN", collectorNumber = "95")
public class CosmotronicWave extends Card {

    public CosmotronicWave() {
        PermanentNotPredicate opponentPermanent =
                new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate());
        addSpellEffect(DealDamageEffect.toEachCreature(1, opponentPermanent));
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                new CantBlockEffect(Subjects.controlledBy(Subjects.eachPlayer(), opponentPermanent))));
    }
}
