package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachCombatEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTargetCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "GTC", collectorNumber = "99")
public class MarkForDeath extends Card {

    public MarkForDeath() {
        // Target creature an opponent controls blocks this turn if able. Untap that creature.
        // Other creatures that player controls can't block this turn.
        target(TargetFilters.creatureAnOpponentControls())
                .addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(new MustBlockEachCombatEffect(),
                        Subjects.target()))
                .addSpellEffect(new UntapPermanentsEffect(Subjects.target()))
                .addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                        new CantBlockEffect(Subjects.controlledBy(
                                Subjects.controllerOf(Subjects.target()),
                                new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(),
                                        new PermanentNotPredicate(new PermanentIsTargetCardPredicate())))))));
    }
}
