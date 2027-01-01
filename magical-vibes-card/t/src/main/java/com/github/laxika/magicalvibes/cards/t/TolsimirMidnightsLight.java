package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.SourceAttackedThisCombat;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockSourceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MKM", collectorNumber = "236")
@CardRegistration(set = "MKM", collectorNumber = "371")
public class TolsimirMidnightsLight extends Card {

    public TolsimirMidnightsLight() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Voja Fenstalker", 5, 5, List.of(CardColor.GREEN, CardColor.WHITE),
                        CardSubtype.WOLF)
                        .legendary().withKeywords(Keyword.TRAMPLE));

        target(TargetFilters.creatureAnOpponentControls())
                .addTrigger(Triggers.creatureYouControlAttacks()
                                .withFilter(new PermanentHasSubtypePredicate(CardSubtype.WOLF)),
                        TriggerOptions.DEFAULT.withInterveningIf(new SourceAttackedThisCombat()),
                        new MustBlockSourceEffect(null, null, true, Subjects.triggering()));
    }
}
