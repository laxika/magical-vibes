package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "TDM", collectorNumber = "3")
public class ArashinSunshield extends Card {

    public ArashinSunshield() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), ExileCardsEffect.cards(
                Subjects.targetGraveyardCards(null, GraveyardSearchScope.ALL_GRAVEYARDS, 2).fromASingleGraveyard()));
        addActivatedAbility(new ActivatedAbility(
                true,
                "{W}",
                List.of(new TapPermanentsEffect(Subjects.target())),
                "{W}, {T}: Tap target creature.",
                TargetFilters.creature()
        ));
    }
}
