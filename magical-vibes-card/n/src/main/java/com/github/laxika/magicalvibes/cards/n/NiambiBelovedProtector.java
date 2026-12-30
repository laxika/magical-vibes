package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.WasCast;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyGrantAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate.Way;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerLimit;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "YDMU", collectorNumber = "24")
public class NiambiBelovedProtector extends Card {

    private static final CardSubject.TargetGraveyardCards TARGET = Subjects.targetCard(new CardAllOfPredicate(List.of(
            new CardTypePredicate(CardType.CREATURE),
            new CardNotPredicate(new CardSupertypePredicate(CardSupertype.LEGENDARY)),
            CardPutIntoGraveyardPredicate.thisTurn(Way.FROM_BATTLEFIELD))),
            GraveyardSearchScope.CONTROLLERS_GRAVEYARD);

    public NiambiBelovedProtector() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                TriggerOptions.DEFAULT.withInterveningIf(new WasCast(true)),
                new PutCardsOntoBattlefieldEffect(TARGET).underControlOf(Subjects.you()),
                // The card gains it even if it stays in the graveyard.
                new PerpetuallyGrantAbilitiesEffect(Subjects.allOf(Subjects.cardsOf(Subjects.returned()), TARGET),
                        List.of(new TriggeredAbility(Triggers.becomesTargetOfSpellOrAbility(),
                                TriggerOptions.DEFAULT.withLimit(TriggerLimit.ONCE_EACH_TURN),
                                new DrawCardEffect(1)))));
    }
}
