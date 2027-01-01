package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "40K", collectorNumber = "45")
public class NurglesRot extends Card {

    public NurglesRot() {
        CreateTokenEffect plaguebearer =
                CreateTokenEffect.creature("Plaguebearer of Nurgle", 1, 3, CardColor.BLACK, CardSubtype.DEMON);

        target(TargetFilters.creatureAnOpponentControls())
                .addTrigger(Triggers.dies(ObjectRelation.ENCHANTED),
                        SequenceEffect.of(new PutCardsIntoHandEffect(Subjects.sourceCard()), plaguebearer));
    }
}
