package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "XLN", collectorNumber = "212")
public class VerdantRebirth extends Card {

    public VerdantRebirth() {
        target(TargetFilters.creature()).addSpellEffect(GrantEffectToTargetEffect.untilEndOfTurn(
                new TriggeredAbility(Triggers.dies(ObjectRelation.THIS),
                        new PutCardsIntoHandEffect(Subjects.sourceCard()))))
          .addSpellEffect(new DrawCardEffect());
    }
}
