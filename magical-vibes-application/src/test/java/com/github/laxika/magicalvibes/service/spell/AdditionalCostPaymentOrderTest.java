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
import com.github.laxika.magicalvibes.model.SacrificePermanentsCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GrizzlyBears.class, SphereOfResistance.class})
@DisplayName("Order the costs of a spell are paid in")
class AdditionalCostPaymentOrderTest extends BaseCardTest {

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
                new SacrificePermanentsCost(1, new PermanentIsCreaturePredicate()))));
        harness.setHand(player1, List.of(card));
        harness.ensurePriority(player1);

        gs.playCard(gd, player1, CastRequest.forCard(0).forceAlternateCost(true)
                .pay(CostPayment.permanents(CostKey.alternativeCost(0), List.of(bears.getId()))).build());

        assertThat(gd.stack.getLast().getManaSpentToCast()).isEqualTo(1);
    }
}
