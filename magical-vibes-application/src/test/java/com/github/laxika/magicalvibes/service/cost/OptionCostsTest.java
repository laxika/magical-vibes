package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.cards.a.AngelOfJubilation;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LichsDuelMastery;
import com.github.laxika.magicalvibes.cards.p.PlatinumEmperion;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DiscardCardCastingCost;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * What {@link OptionCosts} adds to the handlers of the costs a spell is cast for: one life total and distinct permanents
 * for all of them.
 */
@CardUsed({AngelOfJubilation.class, Forest.class, GrizzlyBears.class, LichsDuelMastery.class, PlatinumEmperion.class})
@DisplayName("Costs a spell is cast for besides its mana")
class OptionCostsTest extends BaseCardTest {

    private final OptionCosts optionCosts = GameTestEngineContext.get().getBean(OptionCosts.class);
    private final Card spell = new GrizzlyBears();

    private boolean canPay(CostEffect... costs) {
        return optionCosts.canPayAll(gd, player1.getId(), spell, List.of(costs), 0);
    }

    private String refusal(CostEffect... costs) {
        return refusal(0, ChosenCost.withoutObjects(List.of(costs)).toArray(ChosenCost[]::new));
    }

    private String refusal(int xValue, ChosenCost... costs) {
        return optionCosts.check(CostContext.spellCast(gd, player1, spell), List.of(costs), xValue)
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

        assertThat(optionCosts.lifePayments(context, ChosenCost.withoutObjects(costs), 0)).containsExactly(3, 2);
        harness.inMutationScope(() -> optionCosts.pay(context, ChosenCost.withoutObjects(costs), 0));

        harness.assertLife(player1, 5);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    private static ChosenCost chosen(CostEffect cost, Permanent... permanents) {
        return new ChosenCost(cost, CostObjects.permanents(Stream.of(permanents).map(Permanent::getId).toList()));
    }

    @Test
    @DisplayName("One creature can't be sacrificed for one cost and returned to hand for another")
    void oneCreatureCantLeaveForTwoCosts() {
        CostEffect sacrifice = SacrificePermanentCost.creature();
        CostEffect returned = ReturnPermanentToHandCost.youControl(new PermanentIsCreaturePredicate(), "creature you control");
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThat(canPay(sacrifice)).isTrue();
        assertThat(canPay(returned)).isTrue();
        assertThat(canPay(sacrifice, returned)).isFalse();
        assertThat(refusal(0, chosen(sacrifice, bears), chosen(returned, bears)))
                .contains("One permanent can't pay two of the costs of");

        Permanent otherBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThat(canPay(sacrifice, returned)).isTrue();
        assertThat(refusal(0, chosen(sacrifice, bears), chosen(returned, otherBears))).isNull();
    }

    @Test
    @DisplayName("Costs that overlap in what they take are payable when each can take a permanent of its own")
    void overlappingCostsAreMatched() {
        CostEffect anyPermanent = SacrificePermanentCost.of(1, null, "a permanent");
        CostEffect creature = SacrificePermanentCost.creature();
        harness.addToBattlefield(player1, new GrizzlyBears());

        assertThat(canPay(anyPermanent, creature)).isFalse();

        harness.addToBattlefield(player1, new Forest());

        assertThat(canPay(anyPermanent, creature)).isTrue();
        assertThat(canPay(creature, creature)).isFalse();
    }

    @Test
    @DisplayName("One creature can't be tapped for two costs")
    void oneCreatureCantBeTappedForTwoCosts() {
        CostEffect tap = new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bears.setSummoningSick(false);

        assertThat(canPay(tap)).isTrue();
        assertThat(canPay(tap, tap)).isFalse();
        assertThat(refusal(0, chosen(tap, bears), chosen(tap, bears)))
                .contains("One permanent can't pay two of the costs of");
    }

    @Test
    @DisplayName("One creature can be tapped for one cost and then sacrificed for another listed before it")
    void creatureIsTappedThenSacrificed() {
        CostEffect sacrifice = SacrificePermanentCost.creature();
        CostEffect tap = new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bears.setSummoningSick(false);
        List<ChosenCost> costs = List.of(chosen(sacrifice, bears), chosen(tap, bears));
        CostContext context = CostContext.spellCast(gd, player1, spell);

        assertThat(canPay(sacrifice, tap)).isTrue();
        assertThat(optionCosts.check(context, costs, 0)).isEmpty();
        assertThat(optionCosts.sacrificed(costs)).containsExactly(bears.getId());
        harness.inMutationScope(() -> optionCosts.pay(context, costs, 0));

        assertThat(bears.isTapped()).isTrue();
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Sacrificing X creatures takes exactly X of them, none when X is 0")
    void sacrificingXTakesExactlyX() {
        CostEffect sacrificeX = SacrificePermanentCost.x(new PermanentIsCreaturePredicate());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent otherBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThat(refusal(0, chosen(sacrificeX))).isNull();
        assertThat(refusal(2, chosen(sacrificeX, bears, otherBears))).isNull();
        assertThat(refusal(2, chosen(sacrificeX, bears))).isNotNull();
        assertThat(refusal(1, chosen(sacrificeX, bears, otherBears))).isNotNull();
        assertThat(refusal(2, chosen(sacrificeX, bears, bears))).isNotNull();
    }
}
