package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

/**
 * Riches — back half of Rags // Riches.
 * Sorcery — Aftermath (cast only from your graveyard, then exile): Each opponent chooses a
 * creature they control. You gain control of those creatures.
 * Modeled as {@link FlashbackCast} on the back face; the engine routes graveyard casts through
 * {@code Card.graveyardCastHalf()}.
 */
public class Riches extends Card {

    public Riches() {
        // Each opponent chooses a creature they control. You gain control of those creatures.
        addSpellEffect(ChoosePermanentsEffect.eachChoosesOne(Subjects.eachOpponent(),
                Subjects.controlledBy(Subjects.eachOpponent(), new PermanentIsCreaturePredicate()), "a creature"));
        addSpellEffect(GainControlOfTargetEffect.of(Subjects.thisWay(StepKind.CHOOSE), Duration.PERMANENT));

        // Aftermath cost equals this half's mana cost; exile after leaving the stack.
        addCastingOption(new FlashbackCast("{5}{U}{U}"));
    }
}
