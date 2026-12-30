package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.BuybackPaid;
import com.github.laxika.magicalvibes.model.effect.BuybackEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

/**
 * Corpse Dance — {@code {2}{B}} instant.
 *
 * <p>"Buyback {2}. Return the top creature card of your graveyard to the battlefield. That creature
 * gains haste until end of turn. Exile it at the beginning of the next end step."
 *
 * <p>Shallow Grave's reanimation plus buyback. Non-targeting: {@code topmost} forces the most
 * recently placed creature card, so no prompt is needed.
 */
@CardRegistration(set = "TMP", collectorNumber = "116")
@CardRegistration(set = "TPR", collectorNumber = "89")
public class CorpseDance extends Card {

    public CorpseDance() {
        addStaticEffect(new BuybackEffect("{2}"));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(
                Subjects.topMatchingOfGraveyard(Subjects.you(), new CardTypePredicate(CardType.CREATURE))));
        addSpellEffect(new GrantKeywordEffect(Keyword.HASTE, Subjects.returnedThisResolution(), Duration.UNTIL_END_OF_TURN));
        addSpellEffect(RegisterDelayedStepTriggerEffect.aboutPutOntoBattlefield(Triggers.endStep(ActivePlayer.ANY),
                                new ExileTargetPermanentEffect(Subjects.triggering())));
        addSpellEffect(new ConditionalEffect(new BuybackPaid(), ReturnToHandEffect.selfSpell()));
    }
}
