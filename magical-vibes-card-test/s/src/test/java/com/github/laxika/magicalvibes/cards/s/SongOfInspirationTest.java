package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SongOfInspiration.class, AirElemental.class, GrizzlyBears.class, Shock.class})
class SongOfInspirationTest extends BaseCardTest {

    @Test
    @DisplayName("Returns two target permanent cards to hand and leaves an instant card")
    void returnsUpToTwoPermanentCardsAndExcludesNonpermanents() {
        Card creature = new GrizzlyBears();
        Card permanent = new AirElemental();
        Card instant = new Shock();
        harness.setGraveyard(player1, List.of(creature, permanent, instant));
        Card spell = new SongOfInspiration();
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.forceDieRolls(1);

        harness.castInstant(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId(), permanent.getId()));
        assertThat(gd.stack.getLast().getTargetCardIds()).contains(creature.getId(), permanent.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(creature, permanent);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(instant, spell);
    }

    @Test
    @DisplayName("A high result also gains life equal to the total mana value of the targets")
    void highResultGainsLifeEqualToSelectedCardsTotalManaValue() {
        Card first = new GrizzlyBears();
        Card second = new AirElemental();
        Card unselected = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(first, second, unselected));
        Card spell = new SongOfInspiration();
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.setLife(player1, 10);
        harness.forceDieRolls(8);

        harness.castInstant(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(first.getId(), second.getId()));
        assertThat(gd.stack.getLast().getTargetCardIds()).contains(first.getId(), second.getId());
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(17);
        assertThat(gd.playerHands.get(player1.getId())).contains(first, second);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(unselected, spell);
    }

    @ParameterizedTest
    @DisplayName("The mana values of the targets are added to the roll")
    @CsvSource({"7, 10", "8, 17", "20, 17"})
    void usesModifiedResultAtBothBoundariesAndAboveTwenty(int roll, int expectedLife) {
        Card first = new GrizzlyBears();
        Card second = new AirElemental();
        harness.setGraveyard(player1, List.of(first, second));
        harness.setHand(player1, List.of(new SongOfInspiration()));
        harness.addMana(player1, ManaColor.GREEN, 5);
        harness.setLife(player1, 10);
        harness.forceDieRolls(roll);

        harness.castInstant(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(first.getId(), second.getId()));
        harness.passBothPriorities();

        harness.assertLife(player1, expectedLife);
        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(first, second);
    }

    @Test
    @DisplayName("Resolves without targets and gains no life")
    void canResolveWithNoTargets() {
        Card spell = new SongOfInspiration();
        harness.setLife(player1, 10);
        harness.forceDieRolls(20);

        harness.castFromHand(player1, spell, "{3}{G}{G}");
        harness.passBothPriorities();

        harness.assertLife(player1, 10);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(spell);
    }

    @ParameterizedTest
    @DisplayName("A target that left the graveyard adds nothing to the roll or the life gained")
    @CsvSource({"8, 10, true", "13, 12, true", "8, 10, false", "13, 12, false"})
    void ignoresManaValueOfTargetThatLeftTheGraveyardBeforeResolution(int roll, int expectedLife, boolean exiled) {
        Card remaining = new GrizzlyBears();
        Card departed = new AirElemental();
        harness.setGraveyard(player1, List.of(remaining, departed));
        harness.setHand(player1, List.of(new SongOfInspiration()));
        harness.addMana(player1, ManaColor.GREEN, 5);
        harness.setLife(player1, 10);
        harness.forceDieRolls(roll);

        harness.castInstant(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(remaining.getId(), departed.getId()));
        harness.setGraveyard(player1, List.of(remaining));
        if (exiled) {
            harness.setExile(player1, List.of(departed));
        } else {
            harness.setHand(player1, List.of(departed));
        }
        harness.passBothPriorities();

        harness.assertLife(player1, expectedLife);
        if (exiled) {
            assertThat(gd.playerHands.get(player1.getId())).containsExactly(remaining);
            assertThat(gd.findExiledCard(departed.getId())).isNotNull();
        } else {
            assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(remaining, departed);
        }
    }

    @Test
    @DisplayName("Doesn't resolve, nor roll, when its only target left the graveyard")
    void doesNotResolveWhenItsOnlyTargetLeavesTheGraveyard() {
        Card target = new GrizzlyBears();
        Card spell = new SongOfInspiration();
        harness.setGraveyard(player1, List.of(target));
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.GREEN, 5);
        harness.setLife(player1, 10);

        harness.castInstant(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
        harness.setGraveyard(player1, List.of());
        harness.setExile(player1, List.of(target));
        harness.passBothPriorities();

        harness.assertLife(player1, 10);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(spell);
        assertThat(harness.diceRolled()).isEmpty();
    }

    @Test
    @DisplayName("Returns a single target and gains its mana value")
    void returnsOneTargetAndGainsItsManaValue() {
        Card target = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(target));
        harness.setHand(player1, List.of(new SongOfInspiration()));
        harness.addMana(player1, ManaColor.GREEN, 5);
        harness.setLife(player1, 10);
        harness.forceDieRolls(13);

        harness.castInstant(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        harness.assertLife(player1, 12);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(target);
    }

    @Test
    @DisplayName("An instant card is not offered as a target")
    void cannotTargetAnInstant() {
        Card instant = new Shock();
        harness.setGraveyard(player1, List.of(instant));
        harness.setHand(player1, List.of(new SongOfInspiration()));
        harness.addMana(player1, ManaColor.GREEN, 5);

        harness.castInstant(player1, 0);

        assertThat(gd.interaction.isAwaitingInput()).as("a graveyard card is offered").isFalse();
        assertThat(gd.stack.getLast().getTargetCardIds()).isEmpty();
    }

    @Test
    @DisplayName("A card in an opponent's graveyard is not offered as a target")
    void cannotTargetAnOpponentsPermanentCard() {
        Card opposing = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(opposing));
        harness.setHand(player1, List.of(new SongOfInspiration()));
        harness.addMana(player1, ManaColor.GREEN, 5);

        harness.castInstant(player1, 0);

        assertThat(gd.interaction.isAwaitingInput()).as("a graveyard card is offered").isFalse();
        assertThat(gd.stack.getLast().getTargetCardIds()).isEmpty();
    }
}
