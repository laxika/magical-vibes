package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.p.PowerArtifact;
import com.github.laxika.magicalvibes.cards.r.RosheenMeanderer;
import com.github.laxika.magicalvibes.cards.u.UnboundFlourishing;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BargainingTable.class, Forest.class, PowerArtifact.class, RosheenMeanderer.class,
        UnboundFlourishing.class})
class BargainingTableTest extends BaseCardTest {

    @Test
    @DisplayName("Pays the opponent's hand size and draws a card")
    void paysOpponentHandSizeAndDraws() {
        Permanent table = addTable();
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Forest(), new Forest(), new Forest()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, null, null);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(table.isTapped()).isTrue();

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player1.getId()).getFirst().getName()).isEqualTo("Forest");
    }

    @Test
    @DisplayName("Cannot activate without enough mana for the opponent's hand size")
    void cannotPayOpponentHandSize() {
        Permanent table = addTable();
        harness.setHand(player2, List.of(new Forest(), new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        assertThat(table.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Can activate for zero mana when the opponent's hand is empty")
    void activatesForZeroWhenOpponentHandIsEmpty() {
        Permanent table = addTable();
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest()));

        harness.activateAbility(player1, 0, null, null);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(table.isTapped()).isTrue();

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player1.getId()).getFirst().getName()).isEqualTo("Forest");
    }

    @Test
    @DisplayName("The controller's hand size does not increase the activation cost")
    void ignoresControllerHandSize() {
        addTable();
        harness.setHand(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.setHand(player2, List.of(new Forest()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(4);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Changing the opponent's hand after activation does not change the paid cost")
    void handSizeChangesAfterActivationDoNotChangeCost() {
        addTable();
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Forest(), new Forest()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, null, null);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
        harness.setHand(player2, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("A tapped table cannot activate even when the mana cost is zero")
    void tappedTableCannotActivate() {
        Permanent table = addTable();
        table.tap();
        harness.setHand(player2, List.of());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already tapped");

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A newly entered noncreature table can activate its tap ability")
    void newlyEnteredTableCanActivate() {
        Permanent table = harness.addToBattlefieldAndReturn(player1, new BargainingTable());
        table.setSummoningSick(true);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest()));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(table.isTapped()).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @CardUsed({PowerArtifact.class})
    @DisplayName("Power Artifact lowers the mana paid for X")
    void costReductionAppliesToX() {
        Permanent table = addTable();
        harness.setHand(player1, List.of(new PowerArtifact()));
        harness.setHand(player2, List.of(new Forest(), new Forest(), new Forest()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castEnchantment(player1, 0, table.getId());
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @CardUsed({RosheenMeanderer.class})
    @DisplayName("Mana that can be spent only on costs that contain {X} can pay for the ability")
    void xCostOnlyManaPaysForAbility() {
        Permanent table = addTable();
        Permanent rosheen = harness.addToBattlefieldAndReturn(player1, new RosheenMeanderer());
        rosheen.setSummoningSick(false);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Forest(), new Forest(), new Forest(), new Forest()));
        harness.setLibrary(player1, List.of(new Forest()));

        harness.activateAbility(player1, 1, null, null);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(table.isTapped()).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @CardUsed({UnboundFlourishing.class})
    @DisplayName("Unbound Flourishing copies the ability because its activation cost contains {X}")
    void unboundFlourishingCopiesAbility() {
        addTable();
        harness.addToBattlefield(player1, new UnboundFlourishing());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Forest()));
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    private Permanent addTable() {
        Permanent table = harness.addToBattlefieldAndReturn(player1, new BargainingTable());
        table.setSummoningSick(false);
        return table;
    }
}
