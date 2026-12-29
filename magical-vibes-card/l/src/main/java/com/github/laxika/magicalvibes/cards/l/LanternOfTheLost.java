package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfCost;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileScope;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "VOW", collectorNumber = "259")
@CardRegistration(set = "DBL", collectorNumber = "526")
public class LanternOfTheLost extends Card {

    public LanternOfTheLost() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ExileCardsEffect.cards(Subjects.targetCard(null, GraveyardSearchScope.ALL_GRAVEYARDS)));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}",
                List.of(
                        new ExileSelfCost(),
                        new ExileCardsEffect(GraveyardExileScope.ALL_PLAYERS),
                        new DrawCardEffect()
                ),
                "{1}, {T}, Exile this artifact: Exile all cards from all graveyards, then draw a card."
        ));
    }
}
