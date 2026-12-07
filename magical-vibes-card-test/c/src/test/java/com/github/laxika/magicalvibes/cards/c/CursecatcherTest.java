package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Cursecatcher.class, Shock.class, GrizzlyBears.class, CruelEdict.class, Mountain.class})
class CursecatcherTest extends BaseCardTest {

    // ===== Counters an instant when its controller cannot pay {1} =====

    @Test
    @DisplayName("Counters target instant when controller has no mana to pay")
    void countersInstantWhenControllerCannotPay() {
        Cursecatcher cursecatcher = new Cursecatcher();
        harness.addToBattlefield(player1, cursecatcher);

        Shock shock = new Shock();
        harness.setHand(player2, List.of(shock));
        harness.addMana(player2, ManaColor.RED, 1); // just enough to cast, nothing left to pay

        harness.forceActivePlayer(player2);
        harness.castInstant(player2, 0, player1.getId());
        harness.passPriority(player2);

        harness.activateAbility(player1, 0, null, shock.getId());
        harness.passBothPriorities();

        GameData gd = harness.getGameData();

        // Shock is countered — player1 takes no damage
        harness.assertInGraveyard(player2, "Shock");
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
        assertThat(gd.stack).isEmpty();

        // Cursecatcher is sacrificed
        harness.assertInGraveyard(player1, "Cursecatcher");
        harness.assertNotOnBattlefield(player1, "Cursecatcher");
    }

    // ===== Spell survives when controller pays {1} =====

    @Test
    @DisplayName("Instant is not countered when controller pays {1}")
    void notCounteredWhenControllerPays() {
        Cursecatcher cursecatcher = new Cursecatcher();
        harness.addToBattlefield(player1, cursecatcher);

        GrizzlyBears bears = new GrizzlyBears();
        harness.addToBattlefield(player1, bears);

        Shock shock = new Shock();
        harness.setHand(player2, List.of(shock));
        harness.addMana(player2, ManaColor.RED, 2); // 1 to cast, 1 to pay

        harness.forceActivePlayer(player2);
        harness.castInstant(player2, 0, harness.getPermanentId(player1, "Grizzly Bears"));
        harness.passPriority(player2);

        harness.activateAbility(player1, 0, null, shock.getId());
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());

        // Player2 pays {1}
        harness.handleMayAbilityChosen(player2, true);

        // Shock resolves and kills the Grizzly Bears
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    // ===== Counters a sorcery too =====

    @Test
    @DisplayName("Counters target sorcery when controller cannot pay {1}")
    void countersSorcery() {
        Cursecatcher cursecatcher = new Cursecatcher();
        harness.addToBattlefield(player1, cursecatcher);

        GrizzlyBears victim = new GrizzlyBears();
        harness.addToBattlefield(player1, victim);

        CruelEdict edict = new CruelEdict();
        harness.setHand(player2, List.of(edict));
        harness.addMana(player2, ManaColor.BLACK, 2); // exactly enough to cast, nothing to pay

        harness.forceActivePlayer(player2);
        harness.castSorcery(player2, 0, player1.getId());
        harness.passPriority(player2);

        harness.activateAbility(player1, 0, null, edict.getId());
        harness.passBothPriorities();

        GameData gd = harness.getGameData();

        // Cruel Edict is countered — Grizzly Bears survives
        harness.assertInGraveyard(player2, "Cruel Edict");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.stack).isEmpty();
    }

    // ===== Cannot target a non-instant/sorcery spell =====

    @Test
    @DisplayName("Cannot target a creature spell")
    void cannotTargetCreatureSpell() {
        Cursecatcher cursecatcher = new Cursecatcher();
        harness.addToBattlefield(player1, cursecatcher);

        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player2, List.of(bears));
        harness.addMana(player2, ManaColor.GREEN, 2);

        harness.forceActivePlayer(player2);
        harness.castCreature(player2, 0);
        harness.passPriority(player2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Controller can decline payment even with enough mana")
    void countersWhenControllerDeclinesPayment() {
        harness.addToBattlefield(player1, new Cursecatcher());
        Shock shock = new Shock();
        harness.setHand(player2, List.of(shock));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.forceActivePlayer(player2);
        harness.castInstant(player2, 0, player1.getId());
        harness.passPriority(player2);

        harness.activateAbility(player1, 0, null, shock.getId());
        harness.assertInGraveyard(player1, "Cursecatcher");
        harness.assertNotOnBattlefield(player1, "Cursecatcher");
        assertThat(harness.getGameData().stack).hasSize(2);
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player2, false);

        harness.assertInGraveyard(player2, "Shock");
        harness.assertLife(player1, 20);
        assertThat(harness.getGameData().stack).isEmpty();
    }

    @Test
    @DisplayName("Tapped Cursecatcher can sacrifice itself to counter its controller's spell")
    void tappedCursecatcherCanCounterOwnSpell() {
        harness.addToBattlefield(player1, new Cursecatcher());
        harness.getGameData().playerBattlefields.get(player1.getId()).getFirst().tap();
        Shock shock = new Shock();
        harness.setHand(player1, List.of(shock));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());

        harness.activateAbility(player1, 0, null, shock.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Cursecatcher");
        harness.assertInGraveyard(player1, "Shock");
        harness.assertLife(player2, 20);
        assertThat(harness.getGameData().stack).isEmpty();
    }

    @Test
    @DisplayName("Payment choice is offered with an untapped mana source and no floating mana")
    void canActivateManaAbilitiesToPayDuringResolution() {
        harness.addToBattlefield(player1, new Cursecatcher());
        harness.addToBattlefield(player2, new Mountain());
        Shock shock = new Shock();
        harness.setHand(player2, List.of(shock));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.forceActivePlayer(player2);
        harness.castInstant(player2, 0, player1.getId());
        harness.passPriority(player2);

        harness.activateAbility(player1, 0, null, shock.getId());
        harness.passBothPriorities();

        assertThat(harness.getGameData().interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(harness.getGameData().interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)
                .playerId()).isEqualTo(player2.getId());
        // Cursecatcher's ability stays on the stack above Shock until it finishes resolving (CR 608.2n).
        assertThat(harness.getGameData().stack).extracting(entry -> entry.getCard().getName())
                .containsExactly("Shock", "Cursecatcher");
        assertThat(harness.getGameData().stack.getFirst().getCard().getId()).isEqualTo(shock.getId());
        harness.assertLife(player1, 20);
    }
}
