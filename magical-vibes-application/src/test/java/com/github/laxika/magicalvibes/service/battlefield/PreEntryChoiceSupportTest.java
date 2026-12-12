package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PreEntryChoiceSupportTest {

    private static final EnterWithCountersEffect ONE_COUNTER =
            new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new Fixed(1));

    private static Card cardWithStatic(CardEffect effect) {
        Card card = new Card();
        card.setName("Entering Permanent");
        card.addStaticEffect(effect);
        return card;
    }

    private static ReturnPermanentToHandCost returnOne() {
        return ReturnPermanentToHandCost.youControl(new PermanentTruePredicate(), "permanent you control");
    }

    @Nested
    @DisplayName("asEntersPayment: \"as this enters, you may [cost]. If you do, it enters with [counters]\"")
    class AsEntersPayment {

        @Test
        @DisplayName("Finds a static \"you may return ... If you do, it enters with counters\"")
        void findsReturnForCounters() {
            UnlessPaysEffect payment = UnlessPaysEffect.youMayPay(returnOne(), ONE_COUNTER);

            assertThat(PreEntryChoiceSupport.asEntersPayment(cardWithStatic(payment))).isEqualTo(payment);
        }

        @Test
        @DisplayName("A static \"you may ... If you do\" without entry counters isn't an as-enters payment")
        void ignoresOtherIfYouDo() {
            Card card = cardWithStatic(UnlessPaysEffect.youMayPay(returnOne(), new DrawCardEffect(1)));

            assertThat(PreEntryChoiceSupport.asEntersPayment(card)).isNull();
        }

        @Test
        @DisplayName("A payment another player makes can't be asked as the permanent enters")
        void rejectsOtherPayer() {
            Card card = cardWithStatic(UnlessPaysEffect.mayPay(Subjects.eachOpponent(), returnOne(), ONE_COUNTER));

            assertThatThrownBy(() -> PreEntryChoiceSupport.asEntersPayment(card))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("A cost other than returning permanents can't be asked as the permanent enters")
        void rejectsOtherCost() {
            Card card = cardWithStatic(UnlessPaysEffect.youMayPay("{1}", ONE_COUNTER));

            assertThatThrownBy(() -> PreEntryChoiceSupport.asEntersPayment(card))
                    .isInstanceOf(IllegalStateException.class);
        }
    }
}
