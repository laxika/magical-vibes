package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AmbassadorLaquatus.class, Unsummon.class})
class AmbassadorLaquatusTest extends BaseCardTest {

    @Test
    @DisplayName("Can activate while tapped and summoning sick, paying with colored mana")
    void canActivateWhileTappedAndSummoningSick() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new AmbassadorLaquatus());
        source.setSummoningSick(true);
        source.tap();
        harness.setLibrary(player2, List.of(
                new AmbassadorLaquatus(), new AmbassadorLaquatus(), new AmbassadorLaquatus()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(3);
        assertThat(source.isTapped()).isTrue();
    }

    @Test
    @CardUsed({AmbassadorLaquatus.class, Unsummon.class})
    @DisplayName("Ability still mills three cards after its source leaves the battlefield in response")
    void abilityResolvesAfterSourceLeavesBattlefield() {
        Permanent source = addCreatureReady(player1, new AmbassadorLaquatus());
        List<AmbassadorLaquatus> library = List.of(
                new AmbassadorLaquatus(), new AmbassadorLaquatus(), new AmbassadorLaquatus(),
                new AmbassadorLaquatus());
        harness.setLibrary(player2, library);
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.castAndResolveInstant(player1, 0, source.getId());

        harness.assertInHand(player1, "Ambassador Laquatus");
        assertThat(gd.playerDecks.get(player2.getId())).containsExactlyElementsOf(library);
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(library.get(3));
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactlyElementsOf(library.subList(0, 3));
    }

    @Test
    @DisplayName("Can activate repeatedly without tapping and mills the top cards in order")
    void canActivateRepeatedlyWithoutTapping() {
        Permanent source = addCreatureReady(player1, new AmbassadorLaquatus());
        List<AmbassadorLaquatus> library = List.of(
                new AmbassadorLaquatus(), new AmbassadorLaquatus(), new AmbassadorLaquatus(),
                new AmbassadorLaquatus(), new AmbassadorLaquatus(), new AmbassadorLaquatus(),
                new AmbassadorLaquatus());
        harness.setLibrary(player2, library);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.activateAbility(player1, 0, null, player2.getId());
        assertThat(gd.playerDecks.get(player2.getId())).containsExactlyElementsOf(library);
        harness.passBothPriorities();
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactlyElementsOf(library.subList(0, 3));
        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(library.get(6));
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactlyElementsOf(library.subList(0, 6));
        assertThat(source.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Milling an empty library does not cause a player to lose")
    void canMillAnEmptyLibrary() {
        addCreatureReady(player1, new AmbassadorLaquatus());
        harness.setLibrary(player2, List.of());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.status).isNotEqualTo(com.github.laxika.magicalvibes.model.GameStatus.FINISHED);
    }

    @Test
    @DisplayName("Activated ability mills three cards from the target player")
    void millsThreeCardsFromTargetPlayer() {
        addCreatureReady(player1, new AmbassadorLaquatus());
        harness.setLibrary(player2, List.of(
                new AmbassadorLaquatus(),
                new AmbassadorLaquatus(),
                new AmbassadorLaquatus(),
                new AmbassadorLaquatus()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player2.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Activated ability can target its controller")
    void canTargetItsController() {
        addCreatureReady(player1, new AmbassadorLaquatus());
        harness.setLibrary(player1, List.of(
                new AmbassadorLaquatus(),
                new AmbassadorLaquatus(),
                new AmbassadorLaquatus()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, null, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Mills all remaining cards when the target has fewer than three")
    void millsAllRemainingCardsWhenTargetHasFewerThanThree() {
        addCreatureReady(player1, new AmbassadorLaquatus());
        harness.setLibrary(player2, List.of(
                new AmbassadorLaquatus(),
                new AmbassadorLaquatus()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Cannot activate the ability without three generic mana")
    void cannotActivateWithoutEnoughMana() {
        addCreatureReady(player1, new AmbassadorLaquatus());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Cannot target a permanent")
    void cannotTargetPermanent() {
        addCreatureReady(player1, new AmbassadorLaquatus());
        Permanent invalidTarget = addCreatureReady(player2, new AmbassadorLaquatus());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, invalidTarget.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a player");
    }
}
