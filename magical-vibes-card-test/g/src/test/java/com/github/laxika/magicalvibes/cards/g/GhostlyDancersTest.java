package com.github.laxika.magicalvibes.cards.g;

import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.cards.d.DazzlingTheaterPropRoom;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({GhostlyDancers.class, DazzlingTheaterPropRoom.class})
class GhostlyDancersTest extends BaseCardTest {

    @Test
    @DisplayName("Once the return is chosen, an enchantment card has to be returned")
    void chosenReturnIsNotOptional() {
        Card first = new DazzlingTheaterPropRoom();
        Card second = new DazzlingTheaterPropRoom();
        harness.setGraveyard(player1, List.of(first, second));
        castDancers(0);

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of()))
                .isInstanceOf(IllegalStateException.class);
        harness.handleMultipleCardsChosen(player1, List.of(second.getId()));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(second);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(first);
    }

    @Test
    void enteringEnchantmentCreatesAThreeOneFlyingSpirit() {
        addDancers();
        castRoom();
        harness.passBothPriorities();

        assertThat(findSpiritTokens(player1)).hasSize(1);
        assertThat(findSpiritTokens(player1).getFirst().getCard().getPower()).isEqualTo(3);
        assertThat(findSpiritTokens(player1).getFirst().getCard().getToughness()).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, findSpiritTokens(player1).getFirst(), Keyword.FLYING)).isTrue();
    }

    @Test
    void etbCanReturnAnEnchantmentFromTheGraveyard() {
        Permanent dancers = addDancers();
        Card enchantment = new DazzlingTheaterPropRoom();
        harness.setGraveyard(player1, List.of(enchantment));
        castDancers(0);

        assertThat(gd.playerHands.get(player1.getId())).contains(enchantment);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(enchantment);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(dancers);
    }

    @Test
    void etbCanUnlockAControlledRoomDoor() {
        Permanent room = castRoom();
        Permanent dancers = addDancers();
        castDancers(1);

        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.options()).hasSize(1);

        harness.handleListChoice(player1, choice.options().getFirst());
        harness.passBothPriorities();

        assertThat(room.isRoomDoorUnlocked(0)).isTrue();
        assertThat(room.isRoomDoorUnlocked(1)).isTrue();
        assertThat(findSpiritTokens(player1)).hasSize(1);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(dancers);
    }

    @Test
    void fullyUnlockingAControlledRoomCreatesAThreeOneFlyingSpirit() {
        castRoom();
        addDancers();
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.unlockRoomDoor(player1, 0, 1);
        harness.passBothPriorities();

        assertThat(findSpiritTokens(player1)).hasSize(1);
        assertThat(gqs.hasKeyword(gd, findSpiritTokens(player1).getFirst(), Keyword.FLYING)).isTrue();
    }

    @Test
    void etbChoiceIsOfferedDuringResolutionWhenBothActionsArePossible() {
        Permanent room = castRoom();
        Card enchantment = new DazzlingTheaterPropRoom();
        harness.setGraveyard(player1, List.of(enchantment));
        harness.setHand(player1, List.of(new GhostlyDancers()));
        harness.addMana(player1, ManaColor.WHITE, 5);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        assertThat(room.isRoomDoorUnlocked(1)).isFalse();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(enchantment);

        harness.passBothPriorities();
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.options()).contains(
                "Return an enchantment card from your graveyard to your hand",
                "Unlock a locked door of a Room you control");
        harness.handleListChoice(player1, "Unlock a locked door of a Room you control");
        PendingInteraction.ColorChoice doorChoice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, doorChoice.options().getFirst());
        harness.passBothPriorities();

        assertThat(room.isRoomFullyUnlocked()).isTrue();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(enchantment);
        assertThat(findSpiritTokens(player1)).hasSize(1);
    }

    @Test
    void unlockingOnlyTheFirstDoorDoesNotCreateASpirit() {
        Permanent room = harness.addToBattlefieldAndReturn(player1, new DazzlingTheaterPropRoom());
        addDancers();
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.unlockRoomDoor(player1, 0, 0);
        harness.passBothPriorities();

        assertThat(room.isRoomDoorUnlocked(0)).isTrue();
        assertThat(room.isRoomDoorUnlocked(1)).isFalse();
        assertThat(findSpiritTokens(player1)).isEmpty();
    }

    @Test
    void nonEnchantmentEnteringDoesNotCreateASpirit() {
        addDancers();
        harness.setGraveyard(player1, List.of(new DazzlingTheaterPropRoom()));
        castDancers(0);

        assertThat(findSpiritTokens(player1)).isEmpty();
    }

    @Test
    void opponentsEnchantmentEnteringDoesNotCreateASpirit() {
        addDancers();

        harness.enterBattlefieldAndReturn(player2, new DazzlingTheaterPropRoom());
        harness.passBothPriorities();

        assertThat(findSpiritTokens(player1)).isEmpty();
        assertThat(findSpiritTokens(player2)).isEmpty();
    }

    private Permanent addDancers() {
        return harness.addToBattlefieldAndReturn(player1, new GhostlyDancers());
    }

    private void castDancers(int mode) {
        harness.setHand(player1, List.of(new GhostlyDancers()));
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleListChoice(player1, mode == 0
                ? "Return an enchantment card from your graveyard to your hand"
                : "Unlock a locked door of a Room you control");
    }

    private Permanent castRoom() {
        harness.setHand(player1, List.of(new DazzlingTheaterPropRoom()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.castModalSorcery(player1, 0, 0, List.of());
        harness.passBothPriorities();
        return gd.playerBattlefields.get(player1.getId()).getFirst();
    }

    private List<Permanent> findSpiritTokens(com.github.laxika.magicalvibes.model.Player player) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .filter(permanent -> permanent.getCard().getSubtypes().contains(CardSubtype.SPIRIT))
                .toList();
    }
}
