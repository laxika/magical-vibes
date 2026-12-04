package com.github.laxika.magicalvibes.cards.q;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FIN", collectorNumber = "66")
@CardRegistration(set = "FIN", collectorNumber = "440")
public class QuistisTrepe extends Card {

    public QuistisTrepe() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), CastCardEffect.of(Subjects.targetCard(
                        CardPredicateUtils.instantOrSorcery(),
                        GraveyardSearchScope.ALL_GRAVEYARDS))
                .exilingInsteadOfGraveyard()
                .spendingManaOfAnyType());
    }
}
