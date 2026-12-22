package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.h.HillGiantHerdgorger;
import com.github.laxika.magicalvibes.cards.i.InfernoOfTheStarMounts;
import com.github.laxika.magicalvibes.cards.o.Opt;
import com.github.laxika.magicalvibes.model.Dungeon;
import com.github.laxika.magicalvibes.model.DungeonProgress;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BarTheGate.class, GrizzlyBears.class, JaceBeleren.class, Opt.class, HillGiantHerdgorger.class,
        InfernoOfTheStarMounts.class})
class BarTheGateTest extends BaseCardTest {

    @Test
    @DisplayName("Counters a creature spell and ventures into the dungeon")
    void countersCreatureSpellAndVenturesIntoDungeon() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.setHand(player2, List.of(new BarTheGate()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        gd.playerDungeonProgress.put(player2.getId(),
                new DungeonProgress(Dungeon.LOST_MINE_OF_PHANDELVER, 1));
        harness.castAndResolveInstant(player2, 0, bears.getId());
        harness.handleListChoice(player2, "Storeroom");

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerDungeonProgress.get(player2.getId()))
                .isEqualTo(new DungeonProgress(Dungeon.LOST_MINE_OF_PHANDELVER, 3));
    }

    @Test
    @DisplayName("Counters a planeswalker spell")
    void countersPlaneswalkerSpell() {
        JaceBeleren jace = new JaceBeleren();
        harness.setHand(player1, List.of(jace));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.setHand(player2, List.of(new BarTheGate()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castPlaneswalker(player1, 0);
        harness.passPriority(player1);
        gd.playerDungeonProgress.put(player2.getId(),
                new DungeonProgress(Dungeon.LOST_MINE_OF_PHANDELVER, 1));
        harness.castAndResolveInstant(player2, 0, jace.getId());
        harness.handleListChoice(player2, "Storeroom");

        harness.assertInGraveyard(player1, "Jace Beleren");
        harness.assertNotOnBattlefield(player1, "Jace Beleren");
        assertThat(gd.playerDungeonProgress.get(player2.getId()))
                .isEqualTo(new DungeonProgress(Dungeon.LOST_MINE_OF_PHANDELVER, 3));
    }

    @Test
    @DisplayName("Cannot target a noncreature, nonplaneswalker spell")
    void cannotTargetNoncreatureNonplaneswalkerSpell() {
        Opt opt = new Opt();
        harness.setHand(player1, List.of(opt));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.setHand(player2, List.of(new BarTheGate()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castInstant(player1, 0);
        harness.passPriority(player1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, opt.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("creature or planeswalker spell");
    }

    @Test
    @DisplayName("Starting a dungeon requires the controller to choose it")
    void startingDungeonRequiresControllerChoice() {
        HillGiantHerdgorger giant = new HillGiantHerdgorger();
        harness.setHand(player1, List.of(giant));
        harness.addMana(player1, ManaColor.GREEN, 6);
        harness.setHand(player2, List.of(new BarTheGate()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, giant.getId());

        harness.assertInGraveyard(player1, "Hill Giant Herdgorger");
        assertThat(gd.playerDungeonProgress).doesNotContainKey(player2.getId());
        PendingInteraction.ColorChoice choice = gd.interaction
                .activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.options()).contains("Lost Mine of Phandelver");
    }

    @Test
    @DisplayName("Does not venture when its only target leaves the stack")
    void doesNotVentureWhenTargetLeavesStack() {
        HillGiantHerdgorger giant = new HillGiantHerdgorger();
        harness.setHand(player1, List.of(giant, new BarTheGate()));
        harness.addMana(player1, ManaColor.GREEN, 6);
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.setHand(player2, List.of(new BarTheGate()));
        harness.addMana(player2, ManaColor.BLUE, 3);
        gd.playerDungeonProgress.put(player1.getId(),
                new DungeonProgress(Dungeon.LOST_MINE_OF_PHANDELVER, 2));
        gd.playerDungeonProgress.put(player2.getId(),
                new DungeonProgress(Dungeon.LOST_MINE_OF_PHANDELVER, 2));

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, giant.getId());
        harness.castAndResolveInstant(player1, 0, giant.getId());
        harness.handleListChoice(player1, "Dark Pool");
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Hill Giant Herdgorger");
        harness.assertInGraveyard(player2, "Bar the Gate");
        assertThat(gd.playerDungeonProgress.get(player2.getId()))
                .isEqualTo(new DungeonProgress(Dungeon.LOST_MINE_OF_PHANDELVER, 2));
    }

    @Test
    @DisplayName("The chosen dungeon is entered at its first room and that room's ability resolves")
    void entersFirstRoomOfChosenDungeon() {
        HillGiantHerdgorger giant = new HillGiantHerdgorger();
        harness.setHand(player1, List.of(giant));
        harness.addMana(player1, ManaColor.GREEN, 6);
        harness.setHand(player2, List.of(new BarTheGate()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, giant.getId());
        harness.handleListChoice(player2, "Dungeon of the Mad Mage");

        assertThat(gd.playerDungeonProgress.get(player2.getId()))
                .isEqualTo(new DungeonProgress(Dungeon.DUNGEON_OF_THE_MAD_MAGE, 0));
        harness.assertLife(player2, 20);
        resolveAllTriggers();

        harness.assertLife(player2, 21);
        harness.assertLife(player1, 20);
        assertThat(gd.playerDungeonProgress).doesNotContainKey(player1.getId());
        harness.assertInGraveyard(player1, "Hill Giant Herdgorger");
        harness.assertInGraveyard(player2, "Bar the Gate");
    }

    @Test
    @DisplayName("Ventures even when the targeted creature spell can't be countered")
    void venturesWhenTargetCannotBeCountered() {
        InfernoOfTheStarMounts inferno = new InfernoOfTheStarMounts();
        harness.setHand(player1, List.of(inferno));
        harness.addMana(player1, ManaColor.RED, 6);
        harness.setHand(player2, List.of(new BarTheGate()));
        harness.addMana(player2, ManaColor.BLUE, 3);
        gd.playerDungeonProgress.put(player2.getId(),
                new DungeonProgress(Dungeon.LOST_MINE_OF_PHANDELVER, 1));

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, inferno.getId());
        harness.handleListChoice(player2, "Dark Pool");
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Inferno of the Star Mounts");
        harness.assertNotInGraveyard(player1, "Inferno of the Star Mounts");
        assertThat(gd.playerDungeonProgress.get(player2.getId()))
                .isEqualTo(new DungeonProgress(Dungeon.LOST_MINE_OF_PHANDELVER, 4));
        harness.assertLife(player1, 19);
        harness.assertLife(player2, 21);
    }

    @Test
    @DisplayName("Venturing again while the last room's ability is on the stack completes that dungeon and starts a new one")
    void venturingFromLastRoomCompletesDungeonAndStartsNewOne() {
        InfernoOfTheStarMounts inferno = new InfernoOfTheStarMounts();
        harness.setHand(player1, List.of(inferno));
        harness.addMana(player1, ManaColor.RED, 6);
        harness.setHand(player2, List.of(new BarTheGate(), new BarTheGate()));
        harness.addMana(player2, ManaColor.BLUE, 6);
        gd.playerDungeonProgress.put(player2.getId(),
                new DungeonProgress(Dungeon.LOST_MINE_OF_PHANDELVER, 4));

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, inferno.getId());
        assertThat(gd.playerDungeonProgress.get(player2.getId()))
                .isEqualTo(new DungeonProgress(Dungeon.LOST_MINE_OF_PHANDELVER, 6));

        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, inferno.getId());
        assertThat(gd.completedDungeonsByPlayer.get(player2.getId()))
                .containsExactly(Dungeon.LOST_MINE_OF_PHANDELVER);
        harness.handleListChoice(player2, "Dungeon of the Mad Mage");
        resolveAllTriggers();

        assertThat(gd.playerDungeonProgress.get(player2.getId()))
                .isEqualTo(new DungeonProgress(Dungeon.DUNGEON_OF_THE_MAD_MAGE, 0));
        harness.assertLife(player2, 21);
        // The Temple of Dumathoin's ability still resolves after its dungeon left the game.
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        harness.assertOnBattlefield(player1, "Inferno of the Star Mounts");
    }
}
