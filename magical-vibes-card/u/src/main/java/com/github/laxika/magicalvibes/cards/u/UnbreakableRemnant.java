package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.condition.CastFromZone;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBoostCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "YSOS", collectorNumber = "2")
public class UnbreakableRemnant extends Card {

    public UnbreakableRemnant() {
        addCastingOption(new GraveyardCast(null, "{1}{W}", List.of(
                new ExileCardsFromGraveyardCost(2, null)), null,
                false, false, true));
        addTrigger(Triggers.youCastThisSpell(),
                TriggerOptions.DEFAULT.withEventCondition(new CastFromZone(Zone.GRAVEYARD)),
                PerpetuallyBoostCardEffect.toCards(Subjects.cardsYouOwn(new CardNamedPredicate("Unbreakable Remnant")), 1, 1));
    }
}
