package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.l.LibraryOfLeng;
import com.github.laxika.magicalvibes.cards.l.LoxodonWarhammer;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArtilleryEnthusiast.class, AirElemental.class, AssaultBattery.class, GrizzlyBears.class, HillGiant.class,
        LibraryOfLeng.class, LoxodonWarhammer.class, Mountain.class, Pacifism.class})
class ArtilleryEnthusiastTest extends BaseCardTest {

    @Test
    @DisplayName("Discarding a land seeks a card with mana value 0")
    void discardingALandSeeksAManaValueZeroCard() {
        Mountain discarded = new Mountain();
        Mountain matching = new Mountain();
        GrizzlyBears nonmatching = new GrizzlyBears();
        harness.setHand(player1, List.of(discarded));
        harness.setLibrary(player1, List.of(nonmatching, matching));
        harness.enterBattlefieldAndReturn(player1, new ArtilleryEnthusiast());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(matching);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(nonmatching);
    }

    @Test
    @DisplayName("Discarding a split card seeks by the combined mana value of its halves")
    void discardingASplitCardUsesItsCombinedManaValue() {
        AssaultBattery discarded = new AssaultBattery();
        HillGiant sameAsOneHalf = new HillGiant();
        AirElemental matching = new AirElemental();
        harness.setHand(player1, List.of(discarded));
        harness.setLibrary(player1, List.of(sameAsOneHalf, matching));
        harness.enterBattlefieldAndReturn(player1, new ArtilleryEnthusiast());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(matching);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(sameAsOneHalf);
    }

    @Test
    @DisplayName("Library of Leng doesn't replace the discard, as \"you may discard. If you do\" is a cost")
    void libraryOfLengDoesNotReplaceTheDiscard() {
        GrizzlyBears discarded = new GrizzlyBears();
        GrizzlyBears matching = new GrizzlyBears();
        harness.addToBattlefield(player1, new LibraryOfLeng());
        harness.setHand(player1, List.of(discarded));
        harness.setLibrary(player1, List.of(matching));
        harness.enterBattlefieldAndReturn(player1, new ArtilleryEnthusiast());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(matching);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Modified creatures you control have menace, but unmodified and opposing creatures don't")
    void modifiedCreaturesYouControlHaveMenace() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new ArtilleryEnthusiast());
        Permanent modified = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent unmodified = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentModified = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        modified.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        opponentModified.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        assertThat(gqs.hasKeyword(gd, modified, Keyword.MENACE)).isTrue();
        assertThat(gqs.hasKeyword(gd, unmodified, Keyword.MENACE)).isFalse();
        assertThat(gqs.hasKeyword(gd, opponentModified, Keyword.MENACE)).isFalse();
        assertThat(gqs.hasKeyword(gd, source, Keyword.MENACE)).isFalse();
    }

    @Test
    @DisplayName("Entering lets you discard a card to seek a card with the same mana value")
    void mayDiscardToSeekCardWithTheDiscardedCardsManaValue() {
        GrizzlyBears discarded = new GrizzlyBears();
        GrizzlyBears matching = new GrizzlyBears();
        HillGiant nonmatching = new HillGiant();
        harness.setHand(player1, List.of(discarded));
        harness.setLibrary(player1, List.of(nonmatching, matching));

        harness.enterBattlefieldAndReturn(player1, new ArtilleryEnthusiast());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(matching);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(nonmatching);
    }

    @Test
    @DisplayName("Declining the discard leaves the hand and library unchanged")
    void decliningDiscardLeavesHandAndLibraryUnchanged() {
        harness.enterBattlefieldAndReturn(player1, new ArtilleryEnthusiast());
        GrizzlyBears card = new GrizzlyBears();
        HillGiant libraryCard = new HillGiant();
        harness.setHand(player1, List.of(card));
        harness.setLibrary(player1, List.of(libraryCard));

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(card);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The seek happens during the same resolution as the discard")
    void seekingCompletesDuringTheSameResolutionAsDiscarding() {
        GrizzlyBears discarded = new GrizzlyBears();
        GrizzlyBears matching = new GrizzlyBears();
        harness.setHand(player1, List.of(discarded));
        harness.setLibrary(player1, List.of(matching));
        harness.enterBattlefieldAndReturn(player1, new ArtilleryEnthusiast());

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(matching);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Nothing is sought when no library card has the discarded card's mana value")
    void discardingWithoutAMatchingCardDoesNotSeekAnotherManaValue() {
        GrizzlyBears discarded = new GrizzlyBears();
        HillGiant nonmatching = new HillGiant();
        harness.setHand(player1, List.of(discarded));
        harness.setLibrary(player1, List.of(nonmatching));
        harness.enterBattlefieldAndReturn(player1, new ArtilleryEnthusiast());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(nonmatching);
    }

    @Test
    @DisplayName("Nothing is sought when there is no card to discard")
    void acceptingWithAnEmptyHandDoesNotSeek() {
        GrizzlyBears libraryCard = new GrizzlyBears();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(libraryCard));
        harness.enterBattlefieldAndReturn(player1, new ArtilleryEnthusiast());
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class) != null) {
            harness.handleMayAbilityChosen(player1, true);
        }
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("With an empty library the card is still discarded and the ability finishes resolving")
    void discardingWithAnEmptyLibraryStillDiscardsAndFinishesResolving() {
        GrizzlyBears discarded = new GrizzlyBears();
        harness.setHand(player1, List.of(discarded));
        harness.setLibrary(player1, List.of());
        harness.enterBattlefieldAndReturn(player1, new ArtilleryEnthusiast());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Only the controller of Artillery Enthusiast discards and seeks")
    void opponentControlledEnthusiastDiscardsAndSeeksOnlyForItsController() {
        GrizzlyBears untouchedHand = new GrizzlyBears();
        GrizzlyBears untouchedLibrary = new GrizzlyBears();
        GrizzlyBears discarded = new GrizzlyBears();
        GrizzlyBears matching = new GrizzlyBears();
        harness.setHand(player1, List.of(untouchedHand));
        harness.setLibrary(player1, List.of(untouchedLibrary));
        harness.setHand(player2, List.of(discarded));
        harness.setLibrary(player2, List.of(matching));
        harness.enterBattlefieldAndReturn(player2, new ArtilleryEnthusiast());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(discarded);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(matching);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(untouchedHand);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(untouchedLibrary);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Artillery Enthusiast itself has menace only while it is modified")
    void sourceGainsAndLosesMenaceAsItsCountersChange() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new ArtilleryEnthusiast());
        source.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        assertThat(gqs.hasKeyword(gd, source, Keyword.MENACE)).isTrue();

        source.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 0);
        assertThat(gqs.hasKeyword(gd, source, Keyword.MENACE)).isFalse();
    }

    @Test
    @DisplayName("Any kind of counter modifies a creature, and menace ends when Artillery Enthusiast leaves")
    void anyCounterModifiesACreatureAndMenaceEndsWhenTheSourceLeaves() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new ArtilleryEnthusiast());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        creature.setCounterCount(CounterType.CHARGE, 1);

        assertThat(gqs.hasKeyword(gd, creature, Keyword.MENACE)).isTrue();

        gd.playerBattlefields.get(player1.getId()).remove(source);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.MENACE)).isFalse();
    }

    @Test
    @DisplayName("Seeking moves exactly one matching card and keeps the order of the rest of the library")
    void seekingMovesExactlyOneMatchingCardAndPreservesOtherLibraryCards() {
        GrizzlyBears discarded = new GrizzlyBears();
        GrizzlyBears firstMatch = new GrizzlyBears();
        GrizzlyBears secondMatch = new GrizzlyBears();
        HillGiant nonmatching = new HillGiant();
        harness.setHand(player1, List.of(discarded));
        harness.setLibrary(player1, List.of(firstMatch, nonmatching, secondMatch));
        harness.enterBattlefieldAndReturn(player1, new ArtilleryEnthusiast());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        var sought = gd.playerHands.get(player1.getId()).getFirst();
        assertThat(sought).isIn(firstMatch, secondMatch);
        var remaining = sought == firstMatch ? secondMatch : firstMatch;
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyElementsOf(
                sought == firstMatch ? List.of(nonmatching, remaining) : List.of(remaining, nonmatching));
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
    }

    @Test
    @DisplayName("An Equipment modifies the equipped creature no matter who controls the Equipment")
    void equipmentModifiesACreatureRegardlessOfItsController() {
        harness.addToBattlefield(player1, new ArtilleryEnthusiast());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent equipment = harness.addToBattlefieldAndReturn(player2, new LoxodonWarhammer());
        equipment.setAttachedTo(creature.getId());

        assertThat(gqs.hasKeyword(gd, creature, Keyword.MENACE)).isTrue();

        equipment.setAttachedTo(null);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.MENACE)).isFalse();
    }

    @Test
    @DisplayName("An Aura modifies a creature only if the creature's controller controls the Aura")
    void onlyAnAuraControlledByTheCreatureControllerModifiesIt() {
        harness.addToBattlefield(player1, new ArtilleryEnthusiast());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opposingAura = harness.addToBattlefieldAndReturn(player2, new Pacifism());
        opposingAura.setAttachedTo(creature.getId());
        assertThat(gqs.hasKeyword(gd, creature, Keyword.MENACE)).isFalse();

        Permanent ownAura = harness.addToBattlefieldAndReturn(player1, new Pacifism());
        ownAura.setAttachedTo(creature.getId());
        assertThat(gqs.hasKeyword(gd, creature, Keyword.MENACE)).isTrue();

        gd.playerBattlefields.get(player1.getId()).remove(ownAura);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.MENACE)).isFalse();
    }
}
