package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SphereOfResistance;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The mana of a spell's costs is paid before what else they take, so a cast it can't pay takes nothing (CR 601.2h). */
@CardUsed({GrizzlyBears.class, SphereOfResistance.class})
@DisplayName("Order the costs of a spell are paid in")
class AdditionalCostPaymentOrderTest extends BaseCardTest {

    /** A {1} artifact: pay 1 life, pay 5 life or {2}; it may be cast for {3} and a creature sacrificed. */
    private Card spell() {
        Card card = new Card();
        card.setName("Costly Trinket");
        card.setType(CardType.ARTIFACT);
        card.setManaCost("{1}");
        card.addCastingCost(new PayLifeCost(1));
        card.addCastingCost(AnyOfCost.of(new PayLifeCost(5), new PayManaCost("{2}")));
        card.addCastingOption(new AlternateHandCast("{3}", List.of(
                SacrificePermanentCost.creature())));
        return card;
    }

    private void castForTheAlternativeCost(Card card, Permanent sacrificed) {
        harness.setHand(player1, List.of(card));
        harness.ensurePriority(player1);
        gs.playCard(gd, player1, CastRequest.forCard(0).forceAlternateCost(true)
                .pay(CostPayment.permanents(CostKey.alternativeCost(0), List.of(sacrificed.getId()))).build());
    }

    @Test
    @DisplayName("A \"[mana] or [life]\" cost whose mana can't be paid leaves the life and the sacrifice unpaid")
    void unpayableManaHalfPaysNothingElse() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> castForTheAlternativeCost(spell(), bears)).isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bears);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(4);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A \"[mana] or [life]\" cost paid with mana is paid with the alternative cost and the other life")
    void payableManaHalfPaysEverything() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        castForTheAlternativeCost(spell(), bears);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(bears);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(19);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("A cost increase paid with an alternative cost that has no mana counts once as mana spent on the spell")
    void increaseOfAnAlternativeCostWithoutManaIsSpentOnce() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new SphereOfResistance());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        Card card = new Card();
        card.setName("Costly Trinket");
        card.setType(CardType.ARTIFACT);
        card.setManaCost("{4}");
        card.addCastingOption(new AlternateHandCast(List.of(
                SacrificePermanentCost.creature())));
        harness.setHand(player1, List.of(card));
        harness.ensurePriority(player1);

        gs.playCard(gd, player1, CastRequest.forCard(0).forceAlternateCost(true)
                .pay(CostPayment.permanents(CostKey.alternativeCost(0), List.of(bears.getId()))).build());

        assertThat(gd.stack.getLast().getManaSpentOnCast().total()).isEqualTo(1);
    }

    /** A {0} artifact with the additional costs {@code costs}. */
    private Card spellCosting(CostEffect... costs) {
        Card card = new Card();
        card.setName("Costly Trinket");
        card.setType(CardType.ARTIFACT);
        card.setManaCost("{0}");
        for (CostEffect cost : costs) {
            card.addCastingCost(cost);
        }
        return card;
    }

    private void cast(Card card, Permanent first, Permanent second) {
        harness.setHand(player1, List.of(card));
        harness.ensurePriority(player1);
        gs.playCard(gd, player1, CastRequest.forCard(0)
                .pay(CostPayment.permanents(CostKey.additional(0), List.of(first.getId())))
                .pay(CostPayment.permanents(CostKey.additional(1), List.of(second.getId()))).build());
    }

    @Test
    @DisplayName("A spell with two costs of one kind pays both, each with the creature named for it")
    void twoCostsOfOneKindAreBothPaid() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent otherBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        cast(spellCosting(SacrificePermanentCost.creature(), SacrificePermanentCost.creature()), bears, otherBears);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(bears, otherBears);
    }

    @Test
    @DisplayName("One creature can't be sacrificed for two costs of a spell, and nothing is paid (CR 601.2h)")
    void oneCreatureCantPayTwoCosts() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThatThrownBy(() -> cast(spellCosting(SacrificePermanentCost.creature(),
                SacrificePermanentCost.creature()), bears, bears)).isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bears);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("A creature may be tapped for one cost and then sacrificed for another, whichever the text names first")
    void oneCreatureIsTappedThenSacrificed() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        cast(spellCosting(SacrificePermanentCost.creature(),
                new TapMultiplePermanentsCost(1, new PermanentIsCreaturePredicate())), bears, bears);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(bears);
    }
}
