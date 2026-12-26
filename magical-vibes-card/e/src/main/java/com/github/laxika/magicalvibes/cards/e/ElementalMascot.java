package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardMayPlayThisTurnEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "SOS", collectorNumber = "185")
public class ElementalMascot extends Card {

    public ElementalMascot() {
        // Flying, vigilance are loaded from Scryfall.

        // Opus — Whenever you cast an instant or sorcery spell, this creature gets +1/+0 until end of turn.
        // If five or more mana was spent to cast that spell, exile the top card of your library.
        // You may play that card until the end of your next turn.
        addTrigger(Triggers.youCastSpell()
                        .withFilter(new CardAnyOfPredicate(List.of(
                                new CardTypePredicate(CardType.INSTANT),
                                new CardTypePredicate(CardType.SORCERY)
                        ))),
                BoostEffect.self(1, 0),
                new ConditionalEffect(Conditions.manaSpentOnThatSpellAtLeast(5),
                        new ExileTopCardMayPlayThisTurnEffect(1, false)
                        .until(Duration.UNTIL_END_OF_YOUR_NEXT_TURN)));
    }
}
