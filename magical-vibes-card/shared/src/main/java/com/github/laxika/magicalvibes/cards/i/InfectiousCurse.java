package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.ModifyCostForTargetingEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.PlayerEnchantedBySourcePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

public class InfectiousCurse extends Card {

    public InfectiousCurse() {
        addStaticEffect(ModifyCostForTargetingEffect.spellsTargeting(
                TargetPredicates.players(new PlayerEnchantedBySourcePredicate()), -1, CostModificationScope.SELF));
        addTrigger(Triggers.upkeep(ActivePlayer.ENCHANTED_PLAYER), SequenceEffect.of(
                new LoseLifeEffect(1, Subjects.activePlayer()),
                new GainLifeEffect(1)));
    }
}
