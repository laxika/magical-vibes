package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.ElvesOfDeepShadow;
import com.github.laxika.magicalvibes.cards.g.GrayscaledGharial;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AutochthonWurm.class, ElvesOfDeepShadow.class, GrayscaledGharial.class})
class AutochthonWurmTest extends BaseCardTest {

    @Test
    @DisplayName("Convoke taps creatures to help pay the cost")
    void castsWithConvoke() {
        Permanent firstCreature = harness.addToBattlefieldAndReturn(player1, new ElvesOfDeepShadow());
        Permanent secondCreature = harness.addToBattlefieldAndReturn(player1, new ElvesOfDeepShadow());
        harness.setHand(player1, List.of(new AutochthonWurm()));
        harness.addMana(player1, ManaColor.COLORLESS, 10);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 2);

        gs.playCard(gd, player1, CastRequest.forCard(0)
                .convokeCreatureIds(List.of(firstCreature.getId(), secondCreature.getId())).build());

        assertThat(firstCreature.isTapped()).isTrue();
        assertThat(secondCreature.isTapped()).isTrue();

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard() instanceof AutochthonWurm)
                .hasSize(1);
    }

    @Test
    @DisplayName("Trample assigns excess combat damage to the defending player")
    void trampleDealsExcessCombatDamage() {
        harness.setLife(player2, 20);
        Permanent attacker = addCreatureReady(player1, new AutochthonWurm());
        Permanent blocker = addCreatureReady(player2, new GrayscaledGharial());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(player2.getId()).indexOf(blocker),
                gd.playerBattlefields.get(player1.getId()).indexOf(attacker))));
        resolveCombat();

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.CombatDamageAssignment.class);
        harness.handleCombatDamageAssigned(player1, 0, Map.of(
                blocker.getId(), 1,
                player2.getId(), 8));

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(12);
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getId().equals(blocker.getId()));
    }

    @Test
    @DisplayName("A blue creature can convoke the generic portion of the cost")
    void offColorCreaturePaysGenericCost() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrayscaledGharial());
        harness.setHand(player1, List.of(new AutochthonWurm()));
        harness.addMana(player1, ManaColor.COLORLESS, 9);
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.addMana(player1, ManaColor.WHITE, 2);

        gs.playCard(gd, player1, CastRequest.forCard(0).convokeCreatureIds(List.of(creature.getId()))
                .build());
        harness.passBothPriorities();

        assertThat(creature.isTapped()).isTrue();
        harness.assertOnBattlefield(player1, "Autochthon Wurm");
    }

    @ParameterizedTest
    @EnumSource(value = ManaColor.class, names = {"GREEN", "WHITE"})
    @DisplayName("A multicolored creature can convoke either of its colors as needed")
    void multicoloredCreaturePaysMissingColor(ManaColor missingColor) {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new AutochthonWurm());
        harness.setHand(player1, List.of(new AutochthonWurm()));
        harness.addMana(player1, ManaColor.COLORLESS, 10);
        harness.addMana(player1, ManaColor.GREEN, missingColor == ManaColor.GREEN ? 2 : 3);
        harness.addMana(player1, ManaColor.WHITE, missingColor == ManaColor.WHITE ? 1 : 2);

        gs.playCard(gd, player1, CastRequest.forCard(0).convokeCreatureIds(List.of(creature.getId()))
                .build());
        harness.passBothPriorities();

        assertThat(creature.isTapped()).isTrue();
        assertThat(countPermanents(player1, "Autochthon Wurm")).isEqualTo(2);
    }

    @Test
    @DisplayName("Convoke availability requires creatures of the missing mana color")
    void unavailableWhenConvokeCannotPayMissingWhiteMana() {
        harness.addToBattlefield(player1, new GrayscaledGharial());
        harness.setHand(player1, List.of(new AutochthonWurm()));
        harness.addMana(player1, ManaColor.COLORLESS, 10);
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableCardIndices(gd, player1.getId())).doesNotContain(0);
    }

    @Test
    @DisplayName("Fifteen summoning-sick green and white creatures can convoke the entire cost")
    void convokesEntireCost() {
        List<Permanent> creatures = IntStream.range(0, 15)
                .mapToObj(i -> harness.addToBattlefieldAndReturn(player1, new AutochthonWurm()))
                .toList();
        creatures.forEach(creature -> creature.setSummoningSick(true));
        harness.setHand(player1, List.of(new AutochthonWurm()));

        gs.playCard(gd, player1, CastRequest.forCard(0)
                .convokeCreatureIds(creatures.stream().map(Permanent::getId).toList()).build());

        assertThat(creatures).allMatch(Permanent::isTapped);
        harness.passBothPriorities();
        assertThat(countPermanents(player1, "Autochthon Wurm")).isEqualTo(16);
    }

    @Test
    @DisplayName("An opponent's creature cannot be tapped for convoke")
    void cannotConvokeWithOpponentsCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new ElvesOfDeepShadow());
        harness.setHand(player1, List.of(new AutochthonWurm()));
        harness.addMana(player1, ManaColor.COLORLESS, 10);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0)
                .convokeCreatureIds(List.of(creature.getId())).build()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(creature.isTapped()).isFalse();
        harness.assertInHand(player1, "Autochthon Wurm");
    }

    @Test
    @DisplayName("Trample requires lethal damage to the blocker before damage to the player")
    void cannotTrampleWithoutAssigningLethalDamage() {
        addCreatureReady(player1, new AutochthonWurm());
        Permanent blocker = addCreatureReady(player2, new GrayscaledGharial());
        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();

        assertThatThrownBy(() -> harness.handleCombatDamageAssigned(player1, 0,
                Map.of(blocker.getId(), 0, player2.getId(), 9)))
                .isInstanceOf(IllegalStateException.class);

        harness.handleCombatDamageAssigned(player1, 0,
                Map.of(blocker.getId(), 1, player2.getId(), 8));
        harness.assertLife(player2, 12);
    }
}
