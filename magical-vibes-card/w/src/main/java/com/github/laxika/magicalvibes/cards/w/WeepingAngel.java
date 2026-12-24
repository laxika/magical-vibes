package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.RemoveCardTypeFromTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleTargetPermanentIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "WHO", collectorNumber = "168")
@CardRegistration(set = "WHO", collectorNumber = "453")
@CardRegistration(set = "WHO", collectorNumber = "549")
@CardRegistration(set = "WHO", collectorNumber = "773")
@CardRegistration(set = "WHO", collectorNumber = "1044")
@CardRegistration(set = "WHO", collectorNumber = "1140")
public class WeepingAngel extends Card {

    public WeepingAngel() {
        // Whenever an opponent casts a creature spell, Weeping Angel isn't a creature until end of turn.
        addTrigger(Triggers.opponentCastsSpell().withFilter(new CardTypePredicate(CardType.CREATURE)),
                new RemoveCardTypeFromTargetPermanentEffect(CardType.CREATURE, Subjects.source()));

        // If Weeping Angel would deal combat damage to a creature, prevent that damage and shuffle
        // that creature into its owner's library.
        addStaticEffect(PreventDamageEffect.to(Subjects.allCreatures())
                .from(new PermanentIsSourcePermanentPredicate()).combatOnly().andThen(PreventionRider.forEachRecipient(
                        ShuffleTargetPermanentIntoLibraryEffect.of(Subjects.triggering())).countingUnpreventable()));
    }
}
