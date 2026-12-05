package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "C14", collectorNumber = "37")
@CardRegistration(set = "CM2", collectorNumber = "108")
public class InciteRebellion extends Card {

    public InciteRebellion() {
        // For each player, Incite Rebellion deals damage to that player and each creature that player controls equal
        // to the number of creatures they control. All of it is dealt at once (ruling).
        addSpellEffect(SequenceEffect.simultaneous(
                DealDamageEffect.eachEvaluatedFor(
                        new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.CONTROLLER),
                        Subjects.eachPlayer()),
                DealDamageEffect.eachEvaluatedFor(
                        new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.SOURCE_CONTROLLER),
                        Subjects.allCreatures())));
    }
}
