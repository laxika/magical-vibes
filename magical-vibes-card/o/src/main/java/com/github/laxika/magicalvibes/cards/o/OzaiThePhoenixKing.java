package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.UnspentMana;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.effect.AwardManaUntilEndOfCombatEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ReplaceManaDrainWithColorlessEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.Set;

@CardRegistration(set = "TLA", collectorNumber = "235")
public class OzaiThePhoenixKing extends Card {

    public OzaiThePhoenixKing() {
        addTrigger(Triggers.attacks(), new AwardManaUntilEndOfCombatEffect(ManaColor.RED, 4));
        addStaticEffect(new ReplaceManaDrainWithColorlessEffect(ManaColor.RED));
        addStaticEffect(new ConditionalEffect(
                AmountComparison.atLeast(UnspentMana.ofAnyKind(), 6),
                new StaticBoostEffect(0, 0, Set.of(Keyword.FLYING, Keyword.INDESTRUCTIBLE), Subjects.source())));
    }
}
