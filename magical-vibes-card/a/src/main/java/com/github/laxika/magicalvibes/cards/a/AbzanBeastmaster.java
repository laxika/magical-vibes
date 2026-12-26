package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.GreatestToughnessAmongControlled;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "FRF", collectorNumber = "119")
public class AbzanBeastmaster extends Card {

    public AbzanBeastmaster() {
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), new ConditionalEffect(
                new AllOf(List.of(new ControlsPermanent(new PermanentIsCreaturePredicate()),
                        new NotCondition(Conditions.anOpponentHasMore(new GreatestToughnessAmongControlled())))),
                new DrawCardEffect(1)));
    }
}
