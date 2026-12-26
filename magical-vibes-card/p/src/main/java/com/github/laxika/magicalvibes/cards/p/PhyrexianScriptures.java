package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.AddCardTypeToTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileScope;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

/**
 * Phyrexian Scriptures — {2}{B}{B} Enchantment — Saga
 *
 * (As this Saga enters and after your draw step, add a lore counter. Sacrifice after III.)
 * I — Put a +1/+1 counter on up to one target creature. That creature becomes an artifact
 *     in addition to its other types.
 * II — Destroy all nonartifact creatures.
 * III — Exile all opponents' graveyards.
 */
@CardRegistration(set = "DOM", collectorNumber = "100")
@CardRegistration(set = "MOC", collectorNumber = "266")
public class PhyrexianScriptures extends Card {

    public PhyrexianScriptures() {
        // Chapter I: Put a +1/+1 counter on up to one target creature.
        // That creature becomes an artifact in addition to its other types (permanently).
        target(TargetFilters.creature(), 0, 1)
                .addTrigger(Triggers.chapter(1),
                        new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, 1),
                        new AddCardTypeToTargetPermanentEffect(CardType.ARTIFACT, true));

        // Chapter II: Destroy all nonartifact creatures
        addTrigger(Triggers.chapter(2), DestroyTargetPermanentEffect.all(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentNotPredicate(new PermanentIsArtifactPredicate())
                ))));

        // Chapter III: Exile all opponents' graveyards
        addTrigger(Triggers.chapter(3), new ExileCardsEffect(GraveyardExileScope.ALL_OPPONENTS));
    }
}
