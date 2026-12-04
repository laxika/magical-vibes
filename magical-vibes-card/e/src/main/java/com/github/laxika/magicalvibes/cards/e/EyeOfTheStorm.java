package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetSpellEffect;
import com.github.laxika.magicalvibes.model.effect.CopyImprintedCardAndMayCastCopyEffect;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsCopyPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "RAV", collectorNumber = "48")
public class EyeOfTheStorm extends Card {

    public EyeOfTheStorm() {
        // Whenever a player casts an instant or sorcery card (a cast copy isn't a card), exile it. Then that player
        // copies each instant or sorcery card exiled with this enchantment and may cast the copies for free.
        CardPredicate instantOrSorcery = new CardAnyOfPredicate(List.of(
                new CardTypePredicate(CardType.INSTANT),
                new CardTypePredicate(CardType.SORCERY)));
        addTrigger(Triggers.playerCastsSpell()
                        .withFilter(instantOrSorcery)
                        .withStackEntryFilter(new StackEntryNotPredicate(new StackEntryIsCopyPredicate(true))),
                SequenceEffect.of(
                        ExileTargetSpellEffect.triggeringSpellWithSource(),
                        CopyImprintedCardAndMayCastCopyEffect.of(Subjects.exiledWithSourceMatching(instantOrSorcery))
                                .castingAnyNumber()
                                .castBy(Subjects.controllerOf(Subjects.triggeringSpell()))));
    }
}
