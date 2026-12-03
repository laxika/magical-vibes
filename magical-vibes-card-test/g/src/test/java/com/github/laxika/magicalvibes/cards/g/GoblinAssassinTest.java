package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.f.FugitiveWizard;
import com.github.laxika.magicalvibes.cards.c.ChanceEncounter;
import com.github.laxika.magicalvibes.cards.e.EdgarKingOfFigaro;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GoblinAssassin.class, FugitiveWizard.class, GoblinGrappler.class, ChanceEncounter.class,
        EdgarKingOfFigaro.class})
class GoblinAssassinTest extends BaseCardTest {

    @Test
    @DisplayName("Its entry makes each player flip and tails players sacrifice a creature")
    void eachPlayerFlipsAndTailsPlayersSacrifice() {
        harness.addToBattlefield(player1, new FugitiveWizard());
        harness.addToBattlefield(player1, new GoblinGrappler());
        harness.addToBattlefield(player2, new FugitiveWizard());
        harness.addToBattlefield(player2, new GoblinGrappler());

        harness.setHand(player1, List.of(new GoblinAssassin()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
        resolveAllTriggers();
        resolveSacrificeChoices();

        List<String> flipLogs = flipLogs();
        long tails = flipLogs.stream().filter(log -> log.contains(" comes up tails")).count();
        long sacrificedSupportingCreatures = countInGraveyard(player1, "Fugitive Wizard")
                + countInGraveyard(player1, "Goblin Grappler")
                + countInGraveyard(player2, "Fugitive Wizard")
                + countInGraveyard(player2, "Goblin Grappler");

        assertThat(flipLogs).hasSize(2);
        assertThat(sacrificedSupportingCreatures).isEqualTo(tails);
        assertThat(countPermanents(player1, "Goblin Assassin")).isEqualTo(1);
    }

    @Test
    @DisplayName("Triggers for an opponent's Goblin but not for a non-Goblin creature")
    void triggersForGoblinEntriesOnly() {
        harness.addToBattlefield(player1, new FugitiveWizard());
        harness.addToBattlefield(player1, new GoblinGrappler());
        harness.addToBattlefield(player1, new GoblinAssassin());
        harness.setHand(player2, List.of(new GoblinGrappler(), new FugitiveWizard()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.forceActivePlayer(player2);

        harness.castCreature(player2, 0);
        resolveAllTriggers();
        resolveSacrificeChoices();
        assertThat(flipLogs()).hasSize(2);

        harness.castCreature(player2, 0);
        harness.passBothPriorities();

        assertThat(flipLogs()).hasSize(2);
        assertThat(countPermanents(player1, "Goblin Assassin")).isEqualTo(1);
    }

    @Test
    @DisplayName("The only creature can sacrifice itself and a creatureless player still flips")
    void assassinCanSacrificeItselfWithCreaturelessOpponent() {
        harness.setHand(player1, List.of(new GoblinAssassin()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(flipLogs()).hasSize(2);
        boolean controllerTails = flipLogs().stream().anyMatch(log ->
                log.startsWith(gd.playerIdToName.get(player1.getId())
                        + "'s coin flip for Goblin Assassin comes up tails"));
        assertThat(countInGraveyard(player1, "Goblin Assassin")).isEqualTo(controllerTails ? 1 : 0);
        assertThat(countPermanents(player1, "Goblin Assassin")).isEqualTo(controllerTails ? 0 : 1);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Heads or tails flips do not trigger Chance Encounter")
    void flipsHaveNoWinner() {
        Permanent firstEncounter = harness.addToBattlefieldAndReturn(player1, new ChanceEncounter());
        Permanent secondEncounter = harness.addToBattlefieldAndReturn(player2, new ChanceEncounter());
        harness.setHand(player1, List.of(new GoblinAssassin()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        resolveSacrificeChoices();

        assertThat(flipLogs()).hasSize(2)
                .noneMatch(log -> log.contains("wins the coin flip") || log.contains("loses the coin flip"));
        assertThat(firstEncounter.getCounterCount(CounterType.LUCK)).isZero();
        assertThat(secondEncounter.getCounterCount(CounterType.LUCK)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A flip Edgar, King of Figaro makes come up heads is won, and that player sacrifices nothing")
    void edgarMakesItsControllersFlipAWonHeads() {
        harness.addToBattlefield(player1, new EdgarKingOfFigaro());
        Permanent encounter = harness.addToBattlefieldAndReturn(player1, new ChanceEncounter());
        harness.setHand(player1, List.of(new GoblinAssassin()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        resolveSacrificeChoices();
        resolveAllTriggers();

        assertThat(flipLogs()).anyMatch(log -> log.startsWith(gd.playerIdToName.get(player1.getId())
                + "'s coin flip for Goblin Assassin comes up heads"));
        assertThat(encounter.getCounterCount(CounterType.LUCK)).isEqualTo(1);
        harness.assertOnBattlefield(player1, "Edgar, King of Figaro");
        harness.assertOnBattlefield(player1, "Goblin Assassin");
    }

    @Test
    @DisplayName("Every tails player chooses before the chosen creatures are sacrificed together")
    void tailsPlayersChooseThenSacrificeTogether() {
        harness.addToBattlefield(player1, new FugitiveWizard());
        harness.addToBattlefield(player1, new GoblinGrappler());
        harness.addToBattlefield(player2, new FugitiveWizard());
        harness.addToBattlefield(player2, new GoblinGrappler());
        harness.setHand(player1, List.of(new GoblinAssassin()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        long tails = flipLogs().stream().filter(log -> log.contains(" comes up tails")).count();
        if (tails == 2) {
            PendingInteraction.PermanentChoice first =
                    gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
            assertThat(first.playerId()).isEqualTo(player1.getId());
            harness.handlePermanentChosen(player1, first.validPermanentIds().getFirst());
            assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        }
        resolveSacrificeChoices();

        long sacrificed = gd.playerGraveyards.get(player1.getId()).size()
                + gd.playerGraveyards.get(player2.getId()).size();
        assertThat(sacrificed).isEqualTo(tails);
    }

    private void resolveSacrificeChoices() {
        PendingInteraction.PermanentChoice choice;
        while ((choice = gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)) != null) {
            harness.handlePermanentChosen(playerFor(choice.playerId()), choice.validPermanentIds().getFirst());
        }
    }

    private Player playerFor(java.util.UUID playerId) {
        return player1.getId().equals(playerId) ? player1 : player2;
    }

    private List<String> flipLogs() {
        return gd.gameLog.stream().map(GameLogEntry::plainText)
                .filter(log -> log.contains("coin flip for Goblin Assassin"))
                .toList();
    }

    private long countInGraveyard(Player player, String cardName) {
        return gd.playerGraveyards.get(player.getId()).stream()
                .filter(card -> card.getName().equals(cardName))
                .count();
    }
}
