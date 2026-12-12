package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.a.AjaniGoldmane;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({LichsRelic.class, GrizzlyBears.class, AjaniGoldmane.class})
class LichsRelicTest extends BaseCardTest {

    @Test
    @DisplayName("Equipped creature gets +2/+1")
    void equippedCreatureGetsBoost() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent relic = harness.addToBattlefieldAndReturn(player1, new LichsRelic());
        relic.setAttachedTo(bear.getId());

        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, bear)).isEqualTo(3);
    }

    @Test
    @DisplayName("Paying {2} on entry destroys a chosen creature an opponent controls")
    void payingDestroysOpposingCreature() {
        Permanent bear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castRelicAndPay(true);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player1, List.of(bear.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Paying {2} on entry can destroy a planeswalker an opponent controls")
    void payingDestroysOpposingPlaneswalker() {
        Permanent ajani = harness.addToBattlefieldAndReturn(player2, new AjaniGoldmane());
        ajani.setCounterCount(CounterType.LOYALTY, 4);
        castRelicAndPay(true);

        harness.handleMultiplePermanentsChosen(player1, List.of(ajani.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Ajani Goldmane");
    }

    @Test
    @DisplayName("Only one target can be chosen for the opponent")
    void destroysOnlyOneOfTwoOpposingCreatures() {
        Permanent first = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castRelicAndPay(true);

        harness.handleMultiplePermanentsChosen(player1, List.of(first.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(second);
    }

    @Test
    @DisplayName("Cannot target a creature you control")
    void ownCreatureIsNotAValidTarget() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        castRelicAndPay(true);

        PendingInteraction.MultiPermanentChoice choice =
                (PendingInteraction.MultiPermanentChoice) gd.interaction.activeInteraction();
        assertThat(choice.validIds())
                .doesNotContainAnyElementsOf(gd.playerBattlefields.get(player1.getId()).stream()
                        .map(Permanent::getId).toList());
    }

    @Test
    @DisplayName("Declining to pay destroys nothing and keeps the mana")
    void decliningDestroysNothing() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        castRelicAndPay(false);

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Lich's Relic");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
    }

    private void castRelicAndPay(boolean pay) {
        harness.setHand(player1, List.of(new LichsRelic()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, pay);
        if (pay) {
            harness.passBothPriorities();
        }
    }
}
