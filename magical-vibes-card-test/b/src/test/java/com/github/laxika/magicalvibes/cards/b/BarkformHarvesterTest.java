package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.FountainportBell;
import com.github.laxika.magicalvibes.cards.g.GroundSeal;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BarkformHarvester.class, FountainportBell.class, GroundSeal.class})
class BarkformHarvesterTest extends BaseCardTest {

    @Test
    @DisplayName("Puts a target card from its graveyard on the bottom of its library")
    void putsTargetCardOnBottomOfLibrary() {
        Permanent harvester = harness.addToBattlefieldAndReturn(player1, new BarkformHarvester());
        Card target = new BarkformHarvester();
        Card existingLibraryCard = new BarkformHarvester();
        harness.setGraveyard(player1, List.of(target));
        harness.setLibrary(player1, List.of(existingLibraryCard));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        int harvesterIndex = gd.playerBattlefields.get(player1.getId()).indexOf(harvester);
        harness.activateAbilityWithGraveyardTargets(player1, harvesterIndex, 0, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(existingLibraryCard, target);
    }

    @Test
    @DisplayName("Cannot target a card in an opponent's graveyard")
    void cannotTargetOpponentGraveyard() {
        Permanent harvester = harness.addToBattlefieldAndReturn(player1, new BarkformHarvester());
        Card target = new BarkformHarvester();
        harness.setGraveyard(player2, List.of(target));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        int harvesterIndex = gd.playerBattlefields.get(player1.getId()).indexOf(harvester);
        assertThatThrownBy(() -> harness.activateAbilityWithGraveyardTargets(
                player1, harvesterIndex, 0, List.of(target.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can put a noncreature card into an empty library")
    void returnsNoncreatureCardToEmptyLibrary() {
        harness.addToBattlefield(player1, new BarkformHarvester());
        Card target = new FountainportBell();
        harness.setGraveyard(player1, List.of(target));
        harness.setLibrary(player1, List.of());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(target);
    }

    @Test
    @DisplayName("Can activate twice immediately without tapping, preserving resolution order")
    void canActivateTwiceWithoutTapping() {
        Permanent harvester = harness.addToBattlefieldAndReturn(player1, new BarkformHarvester());
        Card first = new BarkformHarvester();
        Card second = new FountainportBell();
        harness.setGraveyard(player1, List.of(first, second));
        harness.setLibrary(player1, List.of());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(first.getId()));
        harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(second.getId()));
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(harvester.isTapped()).isFalse();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(second, first);
    }

    @Test
    @DisplayName("Cannot activate with only one mana")
    void cannotActivateWithInsufficientMana() {
        harness.addToBattlefield(player1, new BarkformHarvester());
        Card target = new BarkformHarvester();
        harness.setGraveyard(player1, List.of(target));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbilityWithGraveyardTargets(
                player1, 0, 0, List.of(target.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(target);
    }

    @Test
    @DisplayName("Cannot activate without choosing a target")
    void cannotActivateWithoutTarget() {
        harness.addToBattlefield(player1, new BarkformHarvester());
        Card card = new FountainportBell();
        harness.setGraveyard(player1, List.of(card));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(card);
    }

    @Test
    @DisplayName("Cannot target two cards with one activation")
    void cannotTargetTwoCards() {
        harness.addToBattlefield(player1, new BarkformHarvester());
        Card first = new FountainportBell();
        Card second = new BarkformHarvester();
        harness.setGraveyard(player1, List.of(first, second));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbilityWithGraveyardTargets(
                player1, 0, 0, List.of(first.getId(), second.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(first, second);
    }

    @Test
    @CardUsed({BarkformHarvester.class, FountainportBell.class, GroundSeal.class})
    @DisplayName("Cannot be activated while cards in graveyards can't be targeted")
    void cannotActivateUnderGroundSeal() {
        harness.addToBattlefield(player1, new BarkformHarvester());
        harness.addToBattlefield(player2, new GroundSeal());
        Card target = new FountainportBell();
        harness.setGraveyard(player1, List.of(target));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbilityWithGraveyardTargets(
                player1, 0, 0, List.of(target.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed({BarkformHarvester.class, FountainportBell.class, GroundSeal.class})
    @DisplayName("Does nothing if cards in graveyards can't be targeted anymore as the ability resolves")
    void targetBecomesIllegalBeforeResolution() {
        harness.addToBattlefield(player1, new BarkformHarvester());
        Card target = new FountainportBell();
        harness.setGraveyard(player1, List.of(target));
        harness.setLibrary(player1, List.of());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(target.getId()));
        harness.addToBattlefield(player2, new GroundSeal());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(target);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A second activation on the same card makes the first target illegal")
    void doesNotMoveTargetAgainAfterItLeavesGraveyard() {
        harness.addToBattlefield(player1, new BarkformHarvester());
        Card target = new FountainportBell();
        Card remaining = new BarkformHarvester();
        harness.setGraveyard(player1, List.of(target, remaining));
        harness.setLibrary(player1, List.of());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(target.getId()));
        harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(target.getId()));
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(remaining);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(target);
    }
}
