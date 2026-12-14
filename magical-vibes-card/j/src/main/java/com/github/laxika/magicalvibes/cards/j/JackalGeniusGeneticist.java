package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CopySpellOrAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueEqualsSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.Set;

@CardRegistration(set = "SPM", collectorNumber = "131")
@CardRegistration(set = "SPM", collectorNumber = "272")
@CardRegistration(set = "OM1", collectorNumber = "136")
public class JackalGeniusGeneticist extends Card {

    public JackalGeniusGeneticist() {
        addTrigger(Triggers.youCastSpell()
                        .withFilter(new CardTypePredicate(CardType.CREATURE))
                        .withStackEntryFilter(new StackEntryManaValueEqualsSourcePowerPredicate()),
                CopySpellOrAbilityEffect.triggering().withoutNewTargetChoice().permanentSpellCopiesAreTokens()
                        .withoutSupertypes(Set.of(CardSupertype.LEGENDARY)),
                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE));
    }
}
