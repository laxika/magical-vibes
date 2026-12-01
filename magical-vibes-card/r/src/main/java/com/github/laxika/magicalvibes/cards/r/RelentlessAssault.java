package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.AdditionalCombatPhaseEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttackedThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import java.util.List;

@CardRegistration(set = "10E", collectorNumber = "225")
@CardRegistration(set = "S99", collectorNumber = "115")
@CardRegistration(set = "9ED", collectorNumber = "212")
@CardRegistration(set = "P02", collectorNumber = "115")
@CardRegistration(set = "PTK", collectorNumber = "119")
@CardRegistration(set = "8ED", collectorNumber = "214")
@CardRegistration(set = "7ED", collectorNumber = "214")
@CardRegistration(set = "6ED", collectorNumber = "202")
@CardRegistration(set = "VIS", collectorNumber = "91")
@CardRegistration(set = "HOP", collectorNumber = "62")
@CardRegistration(set = "DDT", collectorNumber = "54")
@CardRegistration(set = "MAR", collectorNumber = "25")
@CardRegistration(set = "OMB", collectorNumber = "25")
@CardRegistration(set = "MB2", collectorNumber = "132")
public class RelentlessAssault extends Card {

    public RelentlessAssault() {
        addSpellEffect(new UntapPermanentsEffect(Subjects.controlledBy(Subjects.eachPlayer(),
                new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(),
                        new PermanentAttackedThisTurnPredicate())))));
        addSpellEffect(AdditionalCombatPhaseEffect.followedByMainPhase(1).afterThisMainPhase());
    }
}
