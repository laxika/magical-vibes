package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.ai.simulation.GameSimulator;
import com.github.laxika.magicalvibes.ai.simulation.HeadlessSimulationContext;
import com.github.laxika.magicalvibes.ai.simulation.SimulationAction;
import com.github.laxika.magicalvibes.cards.d.DanceWithCalamity;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("scryfall")
@DisplayName("Exiling the top card of the library as many times as the AI chooses, for a total mana value of 13 or less")
class PushYourLuckTest extends HardAiDecisionEngineTestSupport {

    /** Dance with Calamity on the stack above a library of {@code count} cards. */
    private void castDance(Player caster, int count, Supplier<Card> card) {
        pinLibrariesAndHands();
        giveAiPriority(caster);
        harness.setLibrary(caster, Stream.generate(card).limit(count).toList());
        harness.castFromHand(caster, new DanceWithCalamity(), "{7}{R}");
    }

    /** How many cards are left in player1's library once {@code ai} has answered every offer to exile another. */
    private int libraryLeftBy(AiDecisionEngine ai) {
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        int offered = gd.playerDecks.get(player1.getId()).size();
        for (int i = 0; i < offered && gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class) != null;
                i++) {
            ai.handleEvent(AiDecisionKind.INTERACTION);
        }
        return gd.playerDecks.get(player1.getId()).size();
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    @DisplayName("The AI stops when another card would take the total over 13")
    void stopsBeforePassingTheBound(Difficulty difficulty) {
        castDance(player1, 40, GrizzlyBears::new);

        assertThat(libraryLeftBy(createAi(difficulty))).isEqualTo(34);
        assertThat(gd.getPlayerExiledCards(player1.getId()).size()
                + gd.stack.stream().filter(entry -> entry.getCard().getName().equals("Grizzly Bears")).count()).isEqualTo(6);
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    @DisplayName("The AI keeps ten cards in its library, whatever the total")
    void keepsTenCards(Difficulty difficulty) {
        castDance(player1, 12, GrizzlyBears::new);

        assertThat(libraryLeftBy(createAi(difficulty))).isEqualTo(10);
    }

    @Test
    @DisplayName("The AI exiles nothing of a library without a spell to cast")
    void exilesNoLands() {
        castDance(player1, 40, Forest::new);

        assertThat(libraryLeftBy(createAi(Difficulty.EASY))).isEqualTo(40);
    }

    @Test
    @DisplayName("The simulated opponent stops in time too")
    void simulatedOpponentStops() {
        castDance(player2, 40, GrizzlyBears::new);
        harness.passPriority(player2);
        GameSimulator simulator = HeadlessSimulationContext.getSimulator();
        GameData copy = simulator.copyOf(gd);

        simulator.applyAction(copy, player1.getId(), new SimulationAction.PassPriority());

        assertThat(copy.playerDecks.get(player2.getId())).hasSize(34);
    }
}
