package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomePreparedEffect;
import com.github.laxika.magicalvibes.model.effect.CopyTriggeringSpellEffect;
import com.github.laxika.magicalvibes.model.filter.StackEntryCastAsPrepareSpellPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "168")
public class CodieRavenousCodex extends Card {

    public CodieRavenousCodex() {
        // Whenever you cast a prepared spell, copy it. You may choose new targets for the copy.
        addTrigger(Triggers.youCastSpell().anySpell().withStackEntryFilter(new StackEntryCastAsPrepareSpellPredicate()),
                new CopyTriggeringSpellEffect());

        // {W}{U}{B}{R}{G}, {T}: Each creature you control becomes prepared.
        addActivatedAbility(new ActivatedAbility(true, "{W}{U}{B}{R}{G}",
                List.of(BecomePreparedEffect.ofEachCreatureYouControl()),
                "{W}{U}{B}{R}{G}, {T}: Each creature you control becomes prepared."));
    }
}
