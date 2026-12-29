package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.cards.a.AngelOfJubilation;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LichsDuelMastery;
import com.github.laxika.magicalvibes.cards.p.PlatinumEmperion;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DiscardCardCastingCost;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** What {@link OptionCosts} adds to the handlers of the costs a spell is cast for: one life total for all of them. */
@CardUsed({AngelOfJubilation.class, GrizzlyBears.class, LichsDuelMastery.class, PlatinumEmperion.class})
@DisplayName("Costs a spell is cast for besides its mana")
class OptionCostsTest extends BaseCardTest {

    private final OptionCosts optionCosts = GameTestEngineContext.get().getBean(OptionCosts.class);
    private final Card spell = new GrizzlyBears();

    private boolean canPay(CostEffect... costs) {
        return optionCosts.canPayAll(gd, player1.getId(), spell, List.of(costs), 0);
    }

    private String refusal(CostEffect... costs) {
        return optionCosts.check(CostContext.spellCast(gd, player1, spell), List.of(costs), 0)
                .map(GameText::renderPublic).orElse(null);
    }

    @Test
    @DisplayName("Costs that don't exist can be paid")
    void noCostsCanBePaid() {
        assertThat(canPay()).isTrue();
        assertThat(refusal()).isNull();
    }

    @Test
    @DisplayName("One life payment needs a life total of at least that much")
    void oneLifePaymentNeedsThatMuchLife() {
        harness.setLife(player1, 3);

        assertThat(canPay(new PayLifeCost(3))).isTrue();
        assertThat(refusal(new PayLifeCost(3))).isNull();
        assertThat(canPay(new PayLifeCost(4))).isFalse();
        assertThat(refusal(new PayLifeCost(4))).contains("Not enough life to pay 4 life (have 3)");
    }

    @Test
    @DisplayName("Two life payments need the life both take, though the player could make either alone")
    void severalLifePaymentsAreSummed() {
        harness.setLife(player1, 5);

        assertThat(canPay(new PayLifeCost(3), new PayLifeCost(2))).isTrue();
        assertThat(refusal(new PayLifeCost(3), new PayLifeCost(2))).isNull();
        assertThat(canPay(new PayLifeCost(3), new PayLifeCost(3))).isFalse();
        assertThat(refusal(new PayLifeCost(3), new PayLifeCost(3))).contains("Not enough life");
    }

    @Test
    @DisplayName("A life payment that a permanent is sacrificed for instead takes no life from the others")
    void replacedLifePaymentTakesNoLife() {
        harness.setLife(player1, 3);
        assertThat(canPay(new PayLifeCost(3), new PayLifeCost(2))).isFalse();

        harness.addToBattlefield(player1, new LichsDuelMastery());

        assertThat(canPay(new PayLifeCost(3), new PayLifeCost(2))).isTrue();
        assertThat(refusal(new PayLifeCost(3), new PayLifeCost(2))).isNull();
    }

    @Test
    @DisplayName("Paying 0 life is possible while players can't pay life, and more isn't")
    void zeroLifeIsPayableWhilePlayersCantPayLife() {
        harness.addToBattlefield(player2, new AngelOfJubilation());

        assertThat(canPay(new PayLifeCost(0))).isTrue();
        assertThat(refusal(new PayLifeCost(0))).isNull();
        assertThat(canPay(new PayLifeCost(1))).isFalse();
        assertThat(refusal(new PayLifeCost(1))).contains("can't pay life");
    }

    @Test
    @DisplayName("Paying 0 life is possible while the player's life total can't change, and more isn't")
    void zeroLifeIsPayableWhileLifeCantBeLost() {
        harness.addToBattlefield(player1, new PlatinumEmperion());

        assertThat(canPay(new PayLifeCost(0))).isTrue();
        assertThat(refusal(new PayLifeCost(0))).isNull();
        assertThat(canPay(new PayLifeCost(1))).isFalse();
    }

    @Test
    @DisplayName("0 life can be paid at a negative life total")
    void zeroLifeIsPayableAtANegativeLifeTotal() {
        harness.setLife(player1, -3);

        assertThat(optionCosts.hasLife(gd, player1.getId(), 0)).isTrue();
        assertThat(canPay(new PayLifeCost(0), new PayLifeCost(0))).isTrue();
        assertThat(canPay(new PayLifeCost(1))).isFalse();
    }

    @Test
    @DisplayName("Paying makes one life payment for each life cost and leaves a cost the cast pays itself to the cast")
    void paysEachLifeCostApart() {
        harness.setLife(player1, 10);
        harness.setHand(player1, List.of(new GrizzlyBears()));
        List<CostEffect> costs = List.of(new PayLifeCost(3), new DiscardCardCastingCost(), new PayLifeCost(0),
                new PayLifeCost(2));
        CostContext context = CostContext.spellCast(gd, player1, spell);

        assertThat(optionCosts.lifePayments(context, costs, 0)).containsExactly(3, 2);
        harness.inMutationScope(() -> optionCosts.pay(context, costs, 0));

        harness.assertLife(player1, 5);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }
}
