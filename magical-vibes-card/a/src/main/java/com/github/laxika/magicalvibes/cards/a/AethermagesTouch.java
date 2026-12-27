package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DIS", collectorNumber = "101")
@CardRegistration(set = "MM3", collectorNumber = "148")
@CardRegistration(set = "2X2", collectorNumber = "167")
@CardRegistration(set = "C13", collectorNumber = "176")
@CardRegistration(set = "C18", collectorNumber = "168")
@CardRegistration(set = "CMA", collectorNumber = "172")
public class AethermagesTouch extends Card {

    public AethermagesTouch() {
        addSpellEffect(new LookAtTopCardsEffect(
                new Fixed(4), new Fixed(1), new CardTypePredicate(CardType.CREATURE),
                LookDestination.BOTTOM_OF_LIBRARY, true, LibrarySearchDestination.BATTLEFIELD, true));
        // It gains "At the beginning of your end step, return this creature to its owner's hand".
        addSpellEffect(new GrantEffectToTargetEffect(
                new TriggeredAbility(Triggers.endStep(ActivePlayer.YOU), ReturnToHandEffect.self()),
                Duration.PERMANENT, false, Subjects.returnedThisResolution()));
    }
}
