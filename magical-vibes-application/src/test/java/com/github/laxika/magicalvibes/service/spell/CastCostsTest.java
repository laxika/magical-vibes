package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CostId;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Takes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("The costs a cast may name objects for")
class CastCostsTest {

    private static final UUID PERMANENT = UUID.randomUUID();
    private static final CostKey KICKER = CostKey.of(CostKey.Group.KICKER, 0);
    private static final CastCosts.CastChoices CHOICES = new CastCosts.CastChoices(null, null, true, false);

    private final GameData gameData = new GameData(UUID.randomUUID(), "test", UUID.randomUUID(), "creator");
    private final Card card = new Card();

    /** The enumeration listing one kicker cost that takes one permanent, as a group lists its costs. */
    private static final CastCosts ONE_KICKER_PERMANENT = new CastCosts() {
        @Override
        public List<PayableCost> payableCosts(GameData gameData, UUID playerId, Card face, CastChoices choices) {
            return choices.kicked()
                    ? List.of(new PayableCost(KICKER, "Sacrifice a creature", null, Takes.ONE, Takes.NONE, Takes.NONE))
                    : List.of();
        }
    };

    @Test
    @DisplayName("No cost is listed for any cast yet")
    void listsNothingYet() {
        assertThat(new CastCosts().payableCosts(gameData, UUID.randomUUID(), card,
                CastCosts.CastChoices.offering("evoke", "flashback"))).isEmpty();
    }

    @Test
    @DisplayName("A keyed payment is refused while its cost isn't listed")
    void unlistedKeyRefused() {
        assertThatThrownBy(() -> new CastCosts().validate(gameData, UUID.randomUUID(), card, CHOICES,
                List.of(CostPayment.permanent(KICKER, PERMANENT))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The spell has no cost KICKER 0 to pay");
    }

    @Test
    @DisplayName("A keyed payment of a cost the cast's choices don't list is refused")
    void keyOutsideChoicesRefused() {
        assertThatThrownBy(() -> ONE_KICKER_PERMANENT.validate(gameData, UUID.randomUUID(), card,
                new CastCosts.CastChoices(null, null, false, false), List.of(CostPayment.permanent(KICKER, PERMANENT))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A keyed payment fitting its listed cost passes")
    void fittingPaymentPasses() {
        assertThatCode(() -> ONE_KICKER_PERMANENT.validate(gameData, UUID.randomUUID(), card, CHOICES,
                List.of(CostPayment.permanent(KICKER, PERMANENT)))).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("A keyed payment naming objects its listed cost doesn't take is refused")
    void misfitRefused() {
        assertThatThrownBy(() -> ONE_KICKER_PERMANENT.validate(gameData, UUID.randomUUID(), card, CHOICES,
                List.of(CostPayment.permanents(KICKER, List.of(PERMANENT, UUID.randomUUID())))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The cost KICKER 0 takes one permanent, not 2");
        assertThatThrownBy(() -> ONE_KICKER_PERMANENT.validate(gameData, UUID.randomUUID(), card, CHOICES,
                List.of(CostPayment.handCard(KICKER, 0))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The cost KICKER 0 takes no hand card");
    }

    @Test
    @DisplayName("Payments named by an id are left to the routes that read them")
    void idPaymentsIgnored() {
        assertThatCode(() -> new CastCosts().validate(gameData, UUID.randomUUID(), card, CHOICES,
                List.of(CostPayment.permanent(CostId.SACRIFICE, PERMANENT)))).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("A keyed payment is refused when no card is being cast")
    void noCardRefused() {
        assertThatThrownBy(() -> ONE_KICKER_PERMANENT.validate(gameData, UUID.randomUUID(), null, CHOICES,
                List.of(CostPayment.permanent(KICKER, PERMANENT))))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
