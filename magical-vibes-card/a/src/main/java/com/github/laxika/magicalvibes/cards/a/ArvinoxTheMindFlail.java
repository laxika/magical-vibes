package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanentCount;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.AllowCastFromCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ExileBottomCardsToSourceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.RemoveCardTypeFromAttachedPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentOwnedBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SLD", collectorNumber = "340")
@CardRegistration(set = "SLX", collectorNumber = "1")
@CardRegistration(set = "DSC", collectorNumber = "130")
public class ArvinoxTheMindFlail extends Card {

    public ArvinoxTheMindFlail() {
        addStaticEffect(new ConditionalEffect(
                new NotCondition(new ControlsPermanentCount(3, new PermanentNotPredicate(
                        new PermanentOwnedBySourceControllerPredicate()))),
                new RemoveCardTypeFromAttachedPermanentEffect(CardType.CREATURE, Subjects.source())));
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                new ExileBottomCardsToSourceEffect(1, true, Subjects.eachOpponent()));
        addStaticEffect(new AllowCastFromCardsExiledWithSourceEffect(
                true,
                new CardIsPermanentPredicate(),
                false, false, 0, null, false, false, false, true).withManaAsThoughAnyColor().mayOnlyCast());
    }
}
