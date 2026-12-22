package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.MagicalHack;
import com.github.laxika.magicalvibes.cards.p.PhantasmalTerrain;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArmoredGalleon.class, Island.class, MagicalHack.class, PhantasmalTerrain.class, Swamp.class})
class ArmoredGalleonTest extends BaseCardTest {

    @Test
    @DisplayName("Casting Armored Galleon puts it on the stack")
    void castingPutsOnStack() {
        harness.castFromHand(player1, new ArmoredGalleon(), "{4}{U}");

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
    }

    @Test
    @DisplayName("Resolving puts Armored Galleon onto the battlefield")
    void resolvingPutsOnBattlefield() {
        harness.castFromHand(player1, new ArmoredGalleon(), "{4}{U}");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Armored Galleon");
    }

    @Test
    @DisplayName("Armored Galleon can attack when defending player controls an Island")
    void canAttackWhenDefenderControlsIsland() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player2, new Island());

        addCreatureReady(player1, new ArmoredGalleon());

        declareAttackers(List.of(0));

        // Combat auto-advances; 5/4 deals 5 damage when unblocked
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(15);
    }

    @Test
    @DisplayName("Armored Galleon cannot attack when defending player does not control an Island")
    void cannotAttackWhenDefenderDoesNotControlIsland() {
        addCreatureReady(player1, new ArmoredGalleon());

        assertThatThrownBy(() -> declareAttackers(List.of(0)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Armored Galleon cannot attack when only its controller controls an Island")
    void cannotAttackWhenOnlyControllerControlsIsland() {
        harness.addToBattlefield(player1, new Island());
        addCreatureReady(player1, new ArmoredGalleon());

        assertThatThrownBy(() -> declareAttackers(List.of(1)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A tapped Island still allows Armored Galleon to attack")
    void canAttackWhenDefendersIslandIsTapped() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player2, new Island());
        findPermanent(player2, "Island").tap();
        addCreatureReady(player1, new ArmoredGalleon());

        declareAttackers(List.of(0));

        harness.assertLife(player2, 15);
    }

    @Test
    @DisplayName("Islands in the defending player's hand and graveyard do not allow attacking")
    void cannotAttackWithIslandsOutsideBattlefield() {
        harness.setHand(player2, List.of(new Island()));
        harness.setGraveyard(player2, List.of(new Island()));
        addCreatureReady(player1, new ArmoredGalleon());

        assertThatThrownBy(() -> declareAttackers(List.of(0)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Armored Galleon uses the defending player's Islands when player two attacks")
    void canAttackFromSecondPlayerWhenFirstPlayerControlsIsland() {
        harness.setLife(player1, 20);
        harness.addToBattlefield(player1, new Island());
        addCreatureReady(player2, new ArmoredGalleon());

        declareAttackers(player2, List.of(0));

        harness.assertLife(player1, 15);
    }

    @Test
    @DisplayName("Armored Galleon can block when the attacking player controls no Island")
    void canBlockWithoutAttackingPlayersIsland() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player2, new Island());
        addCreatureReady(player1, new ArmoredGalleon());
        Permanent blocker = addCreatureReady(player2, new ArmoredGalleon());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(player2.getId()).indexOf(blocker), 0)));
        resolveCombat();

        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player1, "Armored Galleon");
        harness.assertInGraveyard(player2, "Armored Galleon");
    }

    @Test
    @DisplayName("Armored Galleon cannot attack when an effect has turned the defending player's only Island into a Swamp")
    @CardUsed(PhantasmalTerrain.class)
    void cannotAttackWhenDefendersIslandBecameSwamp() {
        Permanent island = harness.addToBattlefieldAndReturn(player2, new Island());
        addCreatureReady(player1, new ArmoredGalleon());
        harness.setHand(player1, List.of(new PhantasmalTerrain()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castEnchantment(player1, 0, island.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "SWAMP");

        assertThatThrownBy(() -> declareAttackers(List.of(0)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Changing Island to Swamp in its text lets Armored Galleon attack a player who controls a Swamp")
    @CardUsed({MagicalHack.class, Swamp.class})
    void textChangedRestrictionReadsTheNewLandType() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player2, new Swamp());
        Permanent galleon = addCreatureReady(player1, new ArmoredGalleon());
        harness.setHand(player1, List.of(new MagicalHack()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, galleon.getId());
        harness.handleListChoice(player1, "ISLAND");
        harness.handleListChoice(player1, "SWAMP");

        declareAttackers(List.of(0));

        harness.assertLife(player2, 15);
    }
}
