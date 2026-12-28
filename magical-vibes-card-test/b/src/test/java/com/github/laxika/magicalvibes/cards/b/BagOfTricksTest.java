package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.PixieGuide;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BagOfTricks.class, BrazenDwarf.class, Forest.class, GrafdiggersCage.class, GrizzlyBears.class,
        PixieGuide.class})
class BagOfTricksTest extends BaseCardTest {

    @Test
    @DisplayName("Puts the creature card with mana value equal to the roll onto the battlefield")
    void rollsAndPutsCreatureWithMatchingManaValueOntoBattlefield() {
        harness.forceDieRolls(2);
        Permanent bag = harness.addToBattlefieldAndReturn(player1, new BagOfTricks());
        harness.setLibrary(player1, List.of(new Forest(), new GrizzlyBears(), new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(bag.isTapped()).isTrue();
        assertThat(gd.playerDecks.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactlyInAnyOrder("Forest", "Forest");
        assertThat(harness.diceRolled()).containsOnly(8);
    }

    @Test
    @DisplayName("Puts the whole library back when no creature card matches the roll")
    void putsAllRevealedCardsOnBottomWhenNoCreatureMatchesTheRoll() {
        harness.forceDieRolls(3);
        harness.addToBattlefieldAndReturn(player1, new BagOfTricks());
        harness.setLibrary(player1, List.of(new Forest(), new GrizzlyBears(), new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactlyInAnyOrder("Forest", "Grizzly Bears", "Forest");
        assertThat(harness.diceRolled()).containsOnly(8);
    }

    @Test
    @DisplayName("Skips a noncreature card with the right mana value and stops at the first matching creature card")
    void skipsMatchingNoncreatureAndStopsAtFirstMatchingCreature() {
        harness.forceDieRolls(2);
        harness.addToBattlefield(player1, new BagOfTricks());
        BagOfTricks revealedArtifact = new BagOfTricks();
        Forest revealedLand = new Forest();
        GrizzlyBears firstCreature = new GrizzlyBears();
        GrizzlyBears secondCreature = new GrizzlyBears();
        Forest unrevealedLand = new Forest();
        harness.setLibrary(player1, List.of(revealedArtifact, revealedLand, firstCreature,
                secondCreature, unrevealedLand));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getId().equals(firstCreature.getId()))
                .hasSize(1);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().getId().equals(revealedArtifact.getId())
                        || permanent.getCard().getId().equals(secondCreature.getId()));
        List<Card> library = gd.playerDecks.get(player1.getId());
        assertThat(library).hasSize(4);
        assertThat(library.subList(0, 2)).containsExactly(secondCreature, unrevealedLand);
        assertThat(library.subList(2, 4)).containsExactlyInAnyOrder(revealedArtifact, revealedLand);
        assertThat(harness.diceRolled()).containsOnly(8);
    }

    @Test
    @DisplayName("Does nothing with an empty library and leaves the opponent's library alone")
    void resolvesWithAnEmptyLibraryWithoutDrawingOrUsingOpponentsLibrary() {
        harness.forceDieRolls(2);
        Permanent bag = harness.addToBattlefieldAndReturn(player1, new BagOfTricks());
        harness.setLibrary(player1, List.of());
        GrizzlyBears opponentsCreature = new GrizzlyBears();
        harness.setLibrary(player2, List.of(opponentsCreature));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(bag.isTapped()).isTrue();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(opponentsCreature);
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.stack).isEmpty();
        assertThat(harness.diceRolled()).containsOnly(8);
    }

    @Test
    @DisplayName("With Pixie Guide, the creature card is found with the higher of two rolls")
    void usesTheRollThatWasNotIgnored() {
        harness.forceDieRolls(2, 4);
        harness.addToBattlefield(player1, new BagOfTricks());
        harness.addToBattlefield(player1, new PixieGuide());
        GrizzlyBears lowerRollCreature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(lowerRollCreature));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(lowerRollCreature);
        assertThat(harness.diceRolled()).containsOnly(8);
    }

    @Test
    @DisplayName("An ability that triggers on the roll waits until the creature is on the battlefield")
    void diceTriggerWaitsForTheWholeAbilityToResolve() {
        harness.forceDieRolls(2);
        harness.addToBattlefield(player1, new BagOfTricks());
        harness.addToBattlefield(player1, new BrazenDwarf());
        harness.setLibrary(player1, List.of(new Forest(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertLife(player2, 20);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();
        harness.assertLife(player2, 19);
        assertThat(harness.diceRolled()).containsOnly(8);
    }

    @Test
    @DisplayName("With Grafdigger's Cage, the creature card stays in the library and the rest go to the bottom")
    void creatureThatCannotEnterStaysInTheLibrary() {
        harness.forceDieRolls(2);
        harness.addToBattlefield(player1, new BagOfTricks());
        harness.addToBattlefield(player2, new GrafdiggersCage());
        Forest revealedLand = new Forest();
        GrizzlyBears creature = new GrizzlyBears();
        Forest unrevealedLand = new Forest();
        harness.setLibrary(player1, List.of(revealedLand, creature, unrevealedLand));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(creature, unrevealedLand, revealedLand);
        assertThat(harness.diceRolled()).containsOnly(8);
    }

    /** Rolls the given results in order, repeating the last one. */
}
