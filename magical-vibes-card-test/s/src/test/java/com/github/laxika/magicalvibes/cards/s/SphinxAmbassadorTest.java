package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.rules.LibraryEvent;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.PendingInteraction;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import com.github.laxika.magicalvibes.cards.m.MindlockOrb;
import com.github.laxika.magicalvibes.cards.p.PsychogenicProbe;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingSphinxAmbassadorChoice;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SphinxAmbassador.class, GrizzlyBears.class, Shock.class, MindlockOrb.class, GrafdiggersCage.class})
class SphinxAmbassadorTest extends BaseCardTest {

    // ===== Combat damage trigger =====

    @Test
    @DisplayName("Combat damage to player initiates library search of that player's library")
    void combatDamageTriggerInitiatesLibrarySearch() {
        Permanent sphinx = addCreatureReady(player1, new SphinxAmbassador());
        sphinx.setAttacking(true);

        // Put known cards in opponent's library
        Card bears = new GrizzlyBears();
        Card shock = new Shock();
        harness.setLibrary(player2, List.of(bears, shock));

        resolveCombat();

        // Should trigger library search
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().playerId()).isEqualTo(player1.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards()).hasSize(2);
    }

    // ===== Full flow: creature selected, wrong name guessed =====

    @Test
    @DisplayName("Selected creature with wrong name guess can be put onto battlefield under controller's control")
    void creatureWrongNamePutOntoBattlefield() {
        Permanent sphinx = addCreatureReady(player1, new SphinxAmbassador());
        sphinx.setAttacking(true);

        Card bears = new GrizzlyBears();
        harness.setLibrary(player2, List.of(bears));

        resolveCombat();

        // Controller selects the card from library
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        // Opponent should now be prompted to name a card
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);

        // Opponent names wrong card
        harness.handleListChoice(player2, "Shock");

        // Controller gets may ability prompt
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        // Controller accepts
        harness.handleMayAbilityChosen(player1, true);

        // Creature should be on controller's battlefield
        harness.assertOnBattlefield(player1, "Grizzly Bears");

        // Card should not be in opponent's library
        assertThat(gd.playerDecks.get(player2.getId()))
                .noneMatch(c -> c.getName().equals("Grizzly Bears"));

        // Pending choice should be cleared
        assertThat(gd.peekPendingInteraction(PendingSphinxAmbassadorChoice.class)).isNull();
    }

    // ===== Creature selected, correct name guessed =====

    @Test
    @DisplayName("Selected creature with correct name guess returns card to library")
    void creatureCorrectNameReturnsToLibrary() {
        Permanent sphinx = addCreatureReady(player1, new SphinxAmbassador());
        sphinx.setAttacking(true);

        Card bears = new GrizzlyBears();
        harness.setLibrary(player2, List.of(bears));

        resolveCombat();

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        // Opponent names the correct card
        harness.handleListChoice(player2, "Grizzly Bears");

        // No may ability — card should be returned to library
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");

        // Card should be back in opponent's library (shuffled, so just check presence)
        assertThat(gd.playerDecks.get(player2.getId()))
                .anyMatch(c -> c.getName().equals("Grizzly Bears"));

        // Pending choice should be cleared
        assertThat(gd.peekPendingInteraction(PendingSphinxAmbassadorChoice.class)).isNull();

        // Log should indicate conditions not met (card not revealed per rules)
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("conditions") && log.contains("not met"));
    }

    // ===== Non-creature selected =====

    @Test
    @DisplayName("Selected non-creature card returns to library regardless of name guess")
    void nonCreatureReturnsToLibrary() {
        Permanent sphinx = addCreatureReady(player1, new SphinxAmbassador());
        sphinx.setAttacking(true);

        Card shock = new Shock();
        harness.setLibrary(player2, List.of(shock));

        resolveCombat();

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        // Opponent names a wrong card
        harness.handleListChoice(player2, "Grizzly Bears");

        // No may ability — non-creature card should be returned to library
        harness.assertNotOnBattlefield(player1, "Shock");

        // Card should be back in opponent's library
        assertThat(gd.playerDecks.get(player2.getId()))
                .anyMatch(c -> c.getName().equals("Shock"));

        // Pending choice should be cleared
        assertThat(gd.peekPendingInteraction(PendingSphinxAmbassadorChoice.class)).isNull();

        // Log should indicate conditions not met (card not revealed per rules)
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("conditions") && log.contains("not met"));

        // The selected noncreature card must not be revealed.
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).noneMatch(log -> log.contains("reveals") && log.contains("Shock"));
    }

    // ===== Non-creature card name not revealed =====

    @Test
    @DisplayName("Non-creature card name is not revealed in log when conditions not met")
    void nonCreatureCardNameNotRevealed() {
        Permanent sphinx = addCreatureReady(player1, new SphinxAmbassador());
        sphinx.setAttacking(true);

        Card shock = new Shock();
        harness.setLibrary(player2, List.of(shock));

        resolveCombat();

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));
        harness.handleListChoice(player2, "Grizzly Bears");

        // Card name should NOT appear in any "reveals" log entry
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).noneMatch(log -> log.contains("reveals") && log.contains("Shock"));
    }

    // ===== Controller declines to put creature =====

    @Test
    @DisplayName("Controller declining may ability returns creature to library and shuffles")
    void declineMayAbilityReturnsCreatureToLibrary() {
        Permanent sphinx = addCreatureReady(player1, new SphinxAmbassador());
        sphinx.setAttacking(true);

        Card bears = new GrizzlyBears();
        harness.setLibrary(player2, List.of(bears));

        resolveCombat();

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));
        harness.handleListChoice(player2, "Shock"); // wrong guess
        harness.handleMayAbilityChosen(player1, false); // decline

        // Creature should NOT be on controller's battlefield
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");

        // Card should be back in opponent's library
        assertThat(gd.playerDecks.get(player2.getId()))
                .anyMatch(c -> c.getName().equals("Grizzly Bears"));

        // Pending choice should be cleared
        assertThat(gd.peekPendingInteraction(PendingSphinxAmbassadorChoice.class)).isNull();

        // Log should mention decline
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("declines"));
    }

    // ===== Library shuffled =====

    @Test
    @DisplayName("Opponent's library is shuffled after the interaction completes")
    void libraryIsShuffled() {
        Permanent sphinx = addCreatureReady(player1, new SphinxAmbassador());
        sphinx.setAttacking(true);

        Card bears = new GrizzlyBears();
        harness.setLibrary(player2, List.of(bears));

        resolveCombat();

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));
        harness.handleListChoice(player2, "Shock");
        harness.handleMayAbilityChosen(player1, true);

        // Log should mention shuffling
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("shuffled") || log.contains("library is shuffled"));
    }

    // ===== Combat damage still dealt =====

    @Test
    @DisplayName("Sphinx Ambassador deals combat damage even during the search flow")
    void dealsCombatDamage() {
        harness.setLife(player2, 20);
        Permanent sphinx = addCreatureReady(player1, new SphinxAmbassador());
        sphinx.setAttacking(true);

        harness.setLibrary(player2, List.of(new GrizzlyBears()));

        resolveCombat();

        // Sphinx Ambassador is 5/5, should deal 5 damage
        harness.assertLife(player2, 15);
    }

    // ===== Empty library =====

    @Test
    @DisplayName("Empty opponent library skips search")
    void emptyLibrarySkipsSearch() {
        Permanent sphinx = addCreatureReady(player1, new SphinxAmbassador());
        sphinx.setAttacking(true);

        harness.setLibrary(player2, List.of());

        resolveCombat();

        // Should not present library search for empty library
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
    }

    @Test
    @DisplayName("Player still chooses a card name when their library is empty")
    void emptyLibraryStillRequiresCardName() {
        Permanent sphinx = addCreatureReady(player1, new SphinxAmbassador());
        sphinx.setAttacking(true);
        harness.setLibrary(player2, List.of());

        resolveCombat();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player2, "Sphinx Ambassador");
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("An unrestricted search cannot fail to find in a nonempty library")
    void mustChooseCardFromNonemptyLibrary() {
        Permanent sphinx = addCreatureReady(player1, new SphinxAmbassador());
        sphinx.setAttacking(true);
        harness.setLibrary(player2, List.of(new Shock()));

        resolveCombat();

        assertThatThrownBy(() -> gs.handleInteractionAnswer(gd, player1,
                new InteractionAnswer.LibraryCardChosen(-1))).isInstanceOf(IllegalStateException.class);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));
        harness.handleListChoice(player2, "Sphinx Ambassador");
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(1);
        assertThat(gd.peekPendingInteraction(PendingSphinxAmbassadorChoice.class)).isNull();
    }

    @Test
    @CardUsed({SphinxAmbassador.class, Shock.class, MindlockOrb.class})
    @DisplayName("A prevented search still makes the damaged player name a card and shuffle")
    void preventedSearchStillNamesAndShufflesDamagedPlayersLibrary() {
        Permanent sphinx = addCreatureReady(player1, new SphinxAmbassador());
        sphinx.setAttacking(true);
        harness.addToBattlefield(player2, new MindlockOrb());
        Card shock = new Shock();
        harness.setLibrary(player2, List.of(shock));

        resolveCombat();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player2, "Sphinx Ambassador");
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(shock);
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                .anyMatch(log -> log.contains(player2.getUsername()) && log.contains("shuffled"));
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @CardUsed({SphinxAmbassador.class, Shock.class, MindlockOrb.class, PsychogenicProbe.class})
    @DisplayName("A prevented search shuffles only the damaged player's library, never the controller's")
    void preventedSearchShufflesOnlyTheDamagedPlayersLibrary() {
        Permanent sphinx = addCreatureReady(player1, new SphinxAmbassador());
        sphinx.setAttacking(true);
        harness.addToBattlefield(player2, new MindlockOrb());
        harness.addToBattlefield(player2, new PsychogenicProbe());
        harness.setLibrary(player2, List.of(new Shock()));

        resolveCombat();
        harness.handleListChoice(player2, "Sphinx Ambassador");
        resolveAllTriggers();

        // Psychogenic Probe deals 2 to each player who shuffles: only the damaged player does.
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20 - 5 - 2);
        assertThat(gd.turnHistory().events(LibraryEvent.Searched.class)).isEmpty();
    }

    @Test
    @CardUsed({SphinxAmbassador.class, GrizzlyBears.class, GrafdiggersCage.class})
    @DisplayName("Grafdigger's Cage prevents the selected creature from entering the battlefield")
    void cagePreventsSelectedCreatureFromEnteringBattlefield() {
        Permanent sphinx = addCreatureReady(player1, new SphinxAmbassador());
        sphinx.setAttacking(true);
        harness.addToBattlefield(player2, new GrafdiggersCage());
        Card bears = new GrizzlyBears();
        harness.setLibrary(player2, List.of(bears));

        resolveCombat();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));
        harness.handleListChoice(player2, "Sphinx Ambassador");
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, true);
        }

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(bears);
        assertThat(gd.peekPendingInteraction(PendingSphinxAmbassadorChoice.class)).isNull();
    }
}
