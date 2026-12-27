package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.e.EvolvingWilds;
import com.github.laxika.magicalvibes.cards.f.FieldMarshal;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ChangelingWayfinder.class, FieldMarshal.class, Forest.class, GrizzlyBears.class,
        Island.class, Mountain.class, Plains.class, EvolvingWilds.class})
class ChangelingWayfinderTest extends BaseCardTest {

    @Test
    @DisplayName("Casting Changeling Wayfinder puts it on the stack")
    void castingPutsItOnStack() {
        harness.setHand(player1, List.of(new ChangelingWayfinder()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castCreature(player1, 0);

        GameData gd = harness.getGameData();
        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
        assertThat(entry.getCard().getName()).isEqualTo("Changeling Wayfinder");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Resolving Changeling Wayfinder puts it on the battlefield with may prompt")
    void resolvingPutsItOnBattlefieldWithMayPrompt() {
        setupAndCast();
        harness.passBothPriorities(); // resolve creature spell → may on stack

        GameData gd = harness.getGameData();

        // Changeling Wayfinder is on the battlefield
        harness.assertOnBattlefield(player1, "Changeling Wayfinder");

        harness.passBothPriorities(); // resolve MayEffect → may prompt

        // May ability prompt is pending
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId()).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Accepting may ability resolves inner effect inline — library search proceeds")
    void acceptingMayResolvesInline() {
        setupAndCast();
        setupLibraryWithBasicLands();
        harness.passBothPriorities(); // resolve creature spell → may on stack
        harness.passBothPriorities(); // resolve MayEffect → may prompt
        harness.handleMayAbilityChosen(player1, true); // accept → inner effect resolves inline

        GameData gd = harness.getGameData();
        // Inner effect resolved inline — library search prompt appears immediately
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
    }

    @Test
    @DisplayName("ETB resolves and presents basic lands from library for choice")
    void etbPresentsBasicLandsForChoice() {
        setupAndCast();
        setupLibraryWithBasicLands();

        harness.passBothPriorities(); // resolve creature spell → may on stack
        harness.passBothPriorities(); // resolve MayEffect → may prompt
        harness.handleMayAbilityChosen(player1, true); // accept → inner effect resolves inline

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().playerId()).isEqualTo(player1.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards()).hasSize(3);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards().stream().map(Card::getName))
                .containsExactlyInAnyOrder("Plains", "Forest", "Island");
    }

    @Test
    @DisplayName("Choosing a basic land puts it into hand and shuffles library")
    void choosingBasicLandPutsItIntoHand() {
        setupAndCast();
        setupLibraryWithBasicLands();

        harness.passBothPriorities(); // resolve creature spell → may on stack
        harness.passBothPriorities(); // resolve MayEffect → may prompt
        harness.handleMayAbilityChosen(player1, true); // accept → inner effect resolves inline

        GameData gd = harness.getGameData();
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        // Choose the first basic land (index 0)
        harness.handleCardChosen(player1, 0);

        // Card is in hand
        assertThat(gd.playerHands.get(player1.getId()))
                .anyMatch(c -> c.hasType(CardType.LAND) && c.getSupertypes().contains(CardSupertype.BASIC));

        // Library lost one card
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore - 1);

        // Awaiting state is cleared
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();

        // Log mentions the reveal
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(entry -> entry.contains("reveals")).anyMatch(entry -> entry.contains("puts") && entry.contains("into their hand"));
    }

    @Test
    @DisplayName("Can choose a specific basic land when multiple are available")
    void canChooseSpecificBasicLand() {
        setupAndCast();
        setupLibraryWithBasicLands();

        harness.passBothPriorities(); // resolve creature spell → may on stack
        harness.passBothPriorities(); // resolve MayEffect → may prompt
        harness.handleMayAbilityChosen(player1, true); // accept → inner effect resolves inline

        GameData gd = harness.getGameData();
        List<Card> searchCards = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards();
        String chosenName = searchCards.get(2).getName(); // pick the third card

        harness.handleCardChosen(player1, 2);

        assertThat(gd.playerHands.get(player1.getId()))
                .anyMatch(c -> c.getName().equals(chosenName));
    }

    @Test
    @DisplayName("Player can fail to find by choosing index -1")
    void failToFindShufflesLibrary() {
        setupAndCast();
        setupLibraryWithBasicLands();

        harness.passBothPriorities(); // resolve creature spell → may on stack
        harness.passBothPriorities(); // resolve MayEffect → may prompt
        harness.handleMayAbilityChosen(player1, true); // accept → inner effect resolves inline

        GameData gd = harness.getGameData();
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        harness.handleCardChosen(player1, -1);

        // No card added to hand
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();

        // Library unchanged in size (just shuffled)
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore);

        // Awaiting state is cleared
        assertThat(gd.interaction.activeInteraction()).isNull();

        // Log mentions declining
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(entry -> entry.contains("chooses not to take a card"));
    }

    @Test
    @DisplayName("Declining may ability does not search library")
    void decliningMayAbilitySkipsSearch() {
        setupAndCast();
        setupLibraryWithBasicLands();

        harness.passBothPriorities(); // resolve creature spell → may on stack
        harness.passBothPriorities(); // resolve MayEffect → may prompt
        harness.handleMayAbilityChosen(player1, false); // decline

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).noneMatch(entry -> entry.contains("searches their library"));
    }

    @Test
    @DisplayName("ETB with no basic lands in library shuffles and logs")
    void noBasicLandsInLibrary() {
        setupAndCast();

        // Library has only non-basic-land cards
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        harness.passBothPriorities(); // resolve creature spell → may on stack
        harness.passBothPriorities(); // resolve MayEffect → may prompt
        harness.handleMayAbilityChosen(player1, true); // accept → inner effect resolves inline

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(entry -> entry.contains("finds no basic land cards"));
    }

    @Test
    @DisplayName("ETB with empty library logs and does not crash")
    void emptyLibrary() {
        setupAndCast();

        // Clear the library
        harness.setLibrary(player1, List.of());

        harness.passBothPriorities(); // resolve creature spell → may on stack
        harness.passBothPriorities(); // resolve MayEffect → may prompt
        harness.handleMayAbilityChosen(player1, true); // accept → inner effect resolves inline

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(entry -> entry.contains("it is empty"));
    }

    @Test
    @DisplayName("Only basic land cards are offered, non-lands are excluded")
    void onlyBasicLandsOffered() {
        setupAndCast();

        harness.setLibrary(player1, List.of(new GrizzlyBears(), new Plains(), new GrizzlyBears(), new Mountain()));

        harness.passBothPriorities(); // resolve creature spell → may on stack
        harness.passBothPriorities(); // resolve MayEffect → may prompt
        harness.handleMayAbilityChosen(player1, true); // accept → inner effect resolves inline

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards()).hasSize(2);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards()).allMatch(c -> c.hasType(CardType.LAND) && c.getSupertypes().contains(CardSupertype.BASIC));
    }

    @Test
    @DisplayName("Changeling gets boost from Field Marshal (Soldier lord) due to being every creature type")
    void changelingGetsSubtypeBoost() {
        harness.addToBattlefield(player1, new FieldMarshal());
        harness.addToBattlefield(player1, new ChangelingWayfinder());

        GameData gd = harness.getGameData();
        Permanent wayfinder = findPermanent(player1, "Changeling Wayfinder");

        // Field Marshal gives other Soldiers +1/+1 and first strike
        // Changeling Wayfinder is 1/2 base → should be 2/3
        assertThat(harness.getGameQueryService().getEffectivePower(gd, wayfinder)).isEqualTo(2);
        assertThat(harness.getGameQueryService().getEffectiveToughness(gd, wayfinder)).isEqualTo(3);
        assertThat(harness.getGameQueryService().hasKeyword(gd, wayfinder, Keyword.FIRST_STRIKE)).isTrue();
    }

    @Test
    @DisplayName("ETB search still resolves after Wayfinder leaves the battlefield")
    void searchResolvesAfterSourceLeavesBattlefield() {
        setupAndCast();
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setHand(player2, List.of());
        Island opponentsCard = new Island();
        harness.setLibrary(player2, List.of(opponentsCard));
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        Permanent wayfinder = findPermanent(player1, "Changeling Wayfinder");
        gd.playerBattlefields.get(player1.getId()).remove(wayfinder);
        gd.playerGraveyards.get(player1.getId()).add(wayfinder.getCard());

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1)
                .allMatch(card -> card instanceof Forest);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(opponentsCard);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Basic-land search excludes nonbasic lands")
    void searchExcludesNonbasicLand() {
        setupAndCast();
        harness.setLibrary(player1, List.of(new EvolvingWilds(), new Forest()));
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        GameData gd = harness.getGameData();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .hasSize(1).allMatch(card -> card instanceof Forest);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1)
                .allMatch(card -> card instanceof Forest);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1)
                .allMatch(card -> card instanceof EvolvingWilds);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    private void setupAndCast() {
        harness.setHand(player1, List.of(new ChangelingWayfinder()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castCreature(player1, 0);
    }

    private void setupLibraryWithBasicLands() {
        harness.setLibrary(player1, List.of(new Plains(), new Forest(), new Island(), new GrizzlyBears(), new GrizzlyBears()));
    }
}

