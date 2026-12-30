package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

/**
 * Shallow Grave — {@code {1}{B}} instant.
 *
 * <p>"Return the top creature card of your graveyard to the battlefield. That creature gains haste
 * until end of turn. Exile it at the beginning of the next end step."
 *
 * <p>Non-targeting: the topmost (most recently placed) creature card is forced, so {@code topmost}
 * resolves it without a prompt. Unlike Unearth there is no "exile it instead if it would leave the
 * battlefield" clause, so {@code exileIfLeavesBattlefield} stays off.
 */
@CardRegistration(set = "MIR", collectorNumber = "141")
public class ShallowGrave extends Card {

    public ShallowGrave() {
        addSpellEffect(new PutCardsOntoBattlefieldEffect(
                Subjects.topMatchingOfGraveyard(Subjects.you(), new CardTypePredicate(CardType.CREATURE))));
        addSpellEffect(new GrantKeywordEffect(Keyword.HASTE, Subjects.returnedThisResolution(), Duration.UNTIL_END_OF_TURN));
        addSpellEffect(RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(Triggers.endStep(ActivePlayer.ANY),
                                new ExileTargetPermanentEffect(Subjects.triggering())));
    }
}
