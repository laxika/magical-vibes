package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({CitanulFlute.class, AirElemental.class, GrizzlyBears.class, LlanowarElves.class, Ornithopter.class, Plains.class, Swamp.class})
class CitanulFluteTest extends BaseCardTest {

    @Test
    @DisplayName("Casting Citanul Flute puts it on the stack")
    void castingPutsItOnStack() {
        harness.setHand(player1, List.of(new CitanulFlute()));
        harness.addMana(player1, ManaColor.WHITE, 5);

        harness.castArtifact(player1, 0);

        GameData gd = harness.getGameData();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isInstanceOf(CitanulFlute.class);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Resolving Citanul Flute puts it on the battlefield")
    void resolvingPutsItOnBattlefield() {
        harness.setHand(player1, List.of(new CitanulFlute()));
        harness.addMana(player1, ManaColor.WHITE, 5);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();

        assertThat(harness.getGameData().playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() instanceof CitanulFlute);
    }

    @Test
    @DisplayName("Activating ability puts it on the stack with correct X value")
    void activatingAbilityPutsOnStack() {
        harness.addToBattlefield(player1, new CitanulFlute());
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.activateAbility(player1, 0, 3, null);

        GameData gd = harness.getGameData();
        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.ACTIVATED_ABILITY);
        assertThat(entry.getCard()).isInstanceOf(CitanulFlute.class);
        assertThat(entry.getXValue()).isEqualTo(3);
    }

    @Test
    @DisplayName("Activating ability taps the permanent")
    void activatingAbilityTapsPermanent() {
        harness.addToBattlefield(player1, new CitanulFlute());
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.activateAbility(player1, 0, 2, null);

        GameData gd = harness.getGameData();
        Permanent flute = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(flute.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Activating ability with X=0 requires no mana")
    void activatingWithXZeroRequiresNoMana() {
        harness.addToBattlefield(player1, new CitanulFlute());
        // No mana added

        harness.activateAbility(player1, 0, 0, null);

        GameData gd = harness.getGameData();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getXValue()).isEqualTo(0);
    }

    @Test
    @DisplayName("Mana is consumed when activating ability")
    void manaIsConsumedWhenActivating() {
        harness.addToBattlefield(player1, new CitanulFlute());
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.activateAbility(player1, 0, 3, null);

        GameData gd = harness.getGameData();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }

    @Test
    @DisplayName("Artifact does not have summoning sickness — can activate immediately")
    void noSummoningSicknessForArtifact() {
        harness.addToBattlefield(player1, new CitanulFlute());
        // addToBattlefield sets summoningSick=true, but artifacts ignore it

        harness.activateAbility(player1, 0, 0, null);

        GameData gd = harness.getGameData();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Cannot activate ability without enough mana")
    void cannotActivateWithoutEnoughMana() {
        harness.addToBattlefield(player1, new CitanulFlute());
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 3, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Cannot activate ability when already tapped")
    void cannotActivateWhenTapped() {
        harness.addToBattlefield(player1, new CitanulFlute());
        GameData gd = harness.getGameData();
        gd.playerBattlefields.get(player1.getId()).getFirst().tap();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already tapped");
    }

    @Test
    @DisplayName("Resolving ability presents only creatures with MV <= X for choice")
    void resolvingPresentsOnlyEligibleCreatures() {
        addFluteAndActivate(2);
        setupLibrary();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().playerId()).isEqualTo(player1.getId());
        // Library has: LlanowarElves (MV 1), GrizzlyBears (MV 2), AirElemental (MV 5), Plains, Swamp
        // X=2 → only creatures with MV <= 2: LlanowarElves (1) and GrizzlyBears (2)
        List<Card> offeredCards = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards();
        assertThat(offeredCards).hasSize(2);
        assertThat(offeredCards).allMatch(card -> card instanceof LlanowarElves || card instanceof GrizzlyBears);
        assertThat(offeredCards).anyMatch(card -> card instanceof LlanowarElves);
        assertThat(offeredCards).anyMatch(card -> card instanceof GrizzlyBears);
    }

    @Test
    @DisplayName("X=1 excludes creatures with MV > 1")
    void xOneExcludesHigherMVCreatures() {
        addFluteAndActivate(1);
        setupLibrary();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        // Only LlanowarElves (MV 1) qualifies
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards()).hasSize(1);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards().getFirst())
                .isInstanceOf(LlanowarElves.class);
    }

    @Test
    @DisplayName("X=5 includes all creatures in library")
    void xFiveIncludesAllCreatures() {
        addFluteAndActivate(5);
        setupLibrary();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        // LlanowarElves (MV 1), GrizzlyBears (MV 2), AirElemental (MV 5) — all qualify
        List<Card> offeredCards = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards();
        assertThat(offeredCards).hasSize(3);
        assertThat(offeredCards).allMatch(card -> card instanceof LlanowarElves
                || card instanceof GrizzlyBears || card instanceof AirElemental);
        assertThat(offeredCards).anyMatch(card -> card instanceof LlanowarElves);
        assertThat(offeredCards).anyMatch(card -> card instanceof GrizzlyBears);
        assertThat(offeredCards).anyMatch(card -> card instanceof AirElemental);
    }

    @Test
    @DisplayName("Non-creature cards are never offered even if MV matches")
    void nonCreatureCardsAreExcluded() {
        addFluteAndActivate(10);
        setupLibrary();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        // Plains (basic land) and Swamp (basic land) should NOT appear despite high X
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .allMatch(c -> c.hasType(CardType.CREATURE));
    }

    @Test
    @DisplayName("Choosing a creature puts it into hand and shuffles library")
    void choosingCreaturePutsItIntoHand() {
        addFluteAndActivate(2);
        setupLibrary();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();
        Card chosenCard = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards().getFirst();

        harness.handleCardChosen(player1, 0);

        // Card is in hand
        assertThat(gd.playerHands.get(player1.getId())).contains(chosenCard);

        // Library lost one card
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore - 1);

        // Awaiting state is cleared
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
    }

    @Test
    @DisplayName("Chosen card is revealed (oracle text says 'reveal it')")
    void chosenCardIsRevealed() {
        addFluteAndActivate(2);
        setupLibrary();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().reveals()).isTrue();

        harness.handleCardChosen(player1, 0);

        // Log should say that the card is revealed and where it goes
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(entry -> entry.contains("reveals")).anyMatch(entry -> entry.contains("puts") && entry.contains("into their hand"));
    }

    @Test
    @DisplayName("Search with stated qualities sets canFailToFind to true")
    void canFailToFindIsTrue() {
        addFluteAndActivate(2);
        setupLibrary();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().canFailToFind()).isTrue();
    }

    @Test
    @DisplayName("Player can fail to find by choosing index -1")
    void failToFindShufflesLibrary() {
        addFluteAndActivate(2);
        setupLibrary();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        int handSizeBefore = gd.playerHands.get(player1.getId()).size();
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        harness.handleCardChosen(player1, -1);

        // No card added to hand
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeBefore);

        // Library unchanged in size (just shuffled)
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore);

        // Awaiting state is cleared
        assertThat(gd.interaction.activeInteraction()).isNull();

        // Log mentions declining
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(entry -> entry.contains("chooses not to take a card"));
    }

    @Test
    @DisplayName("When no creatures with MV <= X exist, shuffles library and logs")
    void noEligibleCreaturesShufflesAndLogs() {
        addFluteAndActivate(0);
        setupLibrary(); // Lowest MV creature is LlanowarElves at MV 1

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(entry -> entry.contains("finds no creature card with mana value"));
    }

    @Test
    @DisplayName("When library has only non-creature cards, shuffles and logs")
    void onlyNonCreatureCardsInLibrary() {
        addFluteAndActivate(5);

        harness.setLibrary(player1, List.of(new Plains(), new Swamp()));

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(entry -> entry.contains("finds no creature card with mana value"));
    }

    @Test
    @DisplayName("Resolving with empty library logs and does not crash")
    void emptyLibrary() {
        addFluteAndActivate(3);

        harness.setLibrary(player1, List.of());

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(entry -> entry.contains("it is empty"));
    }

    @Test
    @DisplayName("X=0 finds a zero-mana artifact creature only in the controller's library")
    void xZeroFindsZeroManaCreatureInOwnLibrary() {
        Ornithopter ownCreature = new Ornithopter();
        Ornithopter opposingCreature = new Ornithopter();
        harness.setLibrary(player1, List.of(ownCreature, new LlanowarElves(), new Plains()));
        harness.setLibrary(player2, List.of(opposingCreature));
        addFluteAndActivate(0);

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .containsExactly(ownCreature);

        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).contains(ownCreature);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(ownCreature).hasSize(2);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(opposingCreature);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                .anyMatch(entry -> entry.contains("reveals")).anyMatch(entry -> entry.contains("puts") && entry.contains("into their hand"));
    }
    private void addFluteAndActivate(int xValue) {
        harness.addToBattlefield(player1, new CitanulFlute());
        harness.addMana(player1, ManaColor.GREEN, xValue);
        harness.activateAbility(player1, 0, xValue, null);
    }

    private void setupLibrary() {
        // LlanowarElves: MV 1 (creature), GrizzlyBears: MV 2 (creature), AirElemental: MV 5 (creature)
        // Plains: MV 0 (basic land), Swamp: MV 0 (basic land)
        harness.setLibrary(player1, List.of(new LlanowarElves(), new GrizzlyBears(), new AirElemental(), new Plains(), new Swamp()));
    }
}

