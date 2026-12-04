package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.AttacksAlone;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "MSC", collectorNumber = "603")
public class NickFurySpymaster extends Card {

    private static final CardAllOfPredicate CREATURE_MANA_VALUE_THREE_OR_LESS = new CardAllOfPredicate(List.of(
            new CardTypePredicate(CardType.CREATURE),
            new CardMaxManaValuePredicate(3)));

    public NickFurySpymaster() {
        addTrigger(Triggers.creatureYouControlAttacks(),
                TriggerOptions.DEFAULT.withEventCondition(new AttacksAlone()),
                SequenceEffect.of(
                        new DrawCardEffect(1),
                        new MayEffect(
                                SequenceEffect.of(
                                        ChooseCardEffect.exactly(
                                                Subjects.cardsInYourHand(CREATURE_MANA_VALUE_THREE_OR_LESS), 1,
                                                "a creature card with mana value 3 or less from your hand to put onto the battlefield"),
                                        new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE))
                                                .enteringTappedAndAttacking(),
                                        new GrantKeywordEffect(Keyword.INDESTRUCTIBLE,
                                                Subjects.returnedThisResolution())),
                                "Put a creature card with mana value 3 or less from your hand onto the battlefield tapped and attacking?")));
    }
}
