package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.ai.simulation.*;
import com.github.laxika.magicalvibes.model.*;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.*;

class CommanderSimulationTest {
    @Test
    @DisplayName("The simulator offers a commander cast from the command zone and casts it, paying the commander tax")
    void simulatorEnumeratesAndCastsCommanderWithoutAHandCard() {
        GameTestHarness harness = new GameTestHarness(); harness.skipMulligan();
        Player player = harness.getPlayer1(); GameData game = harness.getGameData();
        harness.setHand(player, List.of()); harness.forceActivePlayer(player); harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        game.priorityPassedBy.clear(); game.stack.clear(); game.format = DeckFormat.COMMANDER;
        Card commander = new Card(); commander.setName("Simulation Commander"); commander.setType(CardType.CREATURE);
        commander.setPower(2); commander.setToughness(2); commander.setManaCost("{1}"); commander.setOwnerId(player.getId()); commander.freeze();
        game.makeCommander(player.getId(), commander);
        game.playerCommandZones.put(player.getId(), new ArrayList<>(List.of(commander)));
        harness.addMana(player, ManaColor.COLORLESS, 1);
        GameSimulator simulator = HeadlessSimulationContext.getSimulator();
        SimulationAction.BeginCast cast = simulator.getLegalActions(game, player.getId()).stream()
                .filter(action -> action instanceof SimulationAction.BeginCast begin && commander.getId().equals(begin.commandCardId()))
                .map(SimulationAction.BeginCast.class::cast).findFirst().orElseThrow();
        simulator.applyAction(game, player.getId(), cast);
        assertThat(game.playerCommandZones.get(player.getId())).isEmpty();
        assertThat(game.commanderTaxByCardId.get(commander.getId())).isEqualTo(2);
        assertThat(game.playerHands.get(player.getId())).isEmpty();
        assertThat(game.commandCastCardId).isNull();
    }

    @Test
    @DisplayName("The simulator casts either of two commanders from the command zone")
    void simulatorCastsTheSecondOfTwoCommanders() {
        GameTestHarness harness = new GameTestHarness(); harness.skipMulligan();
        Player player = harness.getPlayer1(); GameData game = harness.getGameData();
        harness.setHand(player, List.of()); harness.forceActivePlayer(player); harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        game.priorityPassedBy.clear(); game.stack.clear(); game.format = DeckFormat.COMMANDER;
        List<Card> commanders = new ArrayList<>();
        for (String name : List.of("First", "Second")) {
            Card commander = new Card(); commander.setName(name); commander.setType(CardType.CREATURE);
            commander.setPower(2); commander.setToughness(2); commander.setManaCost("{1}"); commander.setOwnerId(player.getId()); commander.freeze();
            game.addCommander(player.getId(), commander); commanders.add(commander);
        }
        game.playerCommandZones.put(player.getId(), new ArrayList<>(commanders));
        harness.addMana(player, ManaColor.COLORLESS, 1);
        GameSimulator simulator = HeadlessSimulationContext.getSimulator();
        List<SimulationAction.BeginCast> casts = simulator.getLegalActions(game, player.getId()).stream()
                .filter(action -> action instanceof SimulationAction.BeginCast begin && begin.commandCardId() != null)
                .map(SimulationAction.BeginCast.class::cast).toList();
        assertThat(casts).extracting(SimulationAction.BeginCast::commandCardId)
                .containsExactlyInAnyOrder(commanders.get(0).getId(), commanders.get(1).getId());
        simulator.applyAction(game, player.getId(), casts.stream()
                .filter(cast -> cast.commandCardId().equals(commanders.get(1).getId())).findFirst().orElseThrow());
        assertThat(game.playerCommandZones.get(player.getId())).containsExactly(commanders.get(0));
        assertThat(game.commanderTaxByCardId).containsEntry(commanders.get(0).getId(), 0).containsEntry(commanders.get(1).getId(), 2);
    }
}
