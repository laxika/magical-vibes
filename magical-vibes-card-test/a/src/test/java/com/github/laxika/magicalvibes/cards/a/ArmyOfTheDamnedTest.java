package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Cancel;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArmyOfTheDamned.class, Cancel.class})
class ArmyOfTheDamnedTest extends BaseCardTest {

    @Test
    @DisplayName("Casting Army of the Damned creates thirteen tapped 2/2 Zombie tokens")
    void createsThirteenTappedZombies() {
        harness.setHand(player1, List.of(new ArmyOfTheDamned()));
        harness.addMana(player1, ManaColor.BLACK, 8);

        harness.castAndResolveSorcery(player1, 0, 0);

        List<Permanent> zombies = findPermanents(player1, "Zombie");

        assertThat(zombies).hasSize(13);

        for (Permanent zombie : zombies) {
            assertThat(zombie.getCard().getPower()).isEqualTo(2);
            assertThat(zombie.getCard().getToughness()).isEqualTo(2);
            assertThat(zombie.isTapped()).isTrue();
        }
    }

    @Test
    @DisplayName("Spell goes to graveyard after resolving (normal cast)")
    void goesToGraveyardAfterResolving() {
        harness.setHand(player1, List.of(new ArmyOfTheDamned()));
        harness.addMana(player1, ManaColor.BLACK, 8);

        harness.castAndResolveSorcery(player1, 0, 0);

        harness.assertInGraveyard(player1, "Army of the Damned");
    }

    @Test
    @DisplayName("Flashback creates thirteen tapped Zombie tokens")
    void flashbackCreatesThirteenTappedZombies() {
        harness.setGraveyard(player1, List.of(new ArmyOfTheDamned()));
        harness.addMana(player1, ManaColor.BLACK, 10);

        harness.castAndResolveFlashback(player1, 0, null);

        List<Permanent> zombies = findPermanents(player1, "Zombie");

        assertThat(zombies).hasSize(13);

        for (Permanent zombie : zombies) {
            assertThat(zombie.isTapped()).isTrue();
        }
    }

    @Test
    @DisplayName("Flashback exiles the card after resolving")
    void flashbackExilesAfterResolving() {
        harness.setGraveyard(player1, List.of(new ArmyOfTheDamned()));
        harness.addMana(player1, ManaColor.BLACK, 10);

        harness.castAndResolveFlashback(player1, 0, null);

        GameData gd = harness.getGameData();
        harness.assertNotInGraveyard(player1, "Army of the Damned");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Army of the Damned"));
    }

    @Test
    @DisplayName("A countered flashback cast creates no Zombies and is still exiled")
    void counteredFlashbackIsExiled() {
        ArmyOfTheDamned army = new ArmyOfTheDamned();
        harness.setGraveyard(player1, List.of(army));
        harness.addMana(player1, ManaColor.BLACK, 10);
        harness.setHand(player2, List.of(new Cancel()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castFlashback(player1, 0);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, army.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(findPermanents(player1, "Zombie")).isEmpty();
        harness.assertNotInGraveyard(player1, "Army of the Damned");
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(army);
    }

    @Test
    @DisplayName("Flashback cannot be cast outside a main phase")
    void flashbackRequiresSorceryTiming() {
        harness.setGraveyard(player1, List.of(new ArmyOfTheDamned()));
        harness.addMana(player1, ManaColor.BLACK, 10);
        harness.forceStep(TurnStep.UPKEEP);

        assertThatThrownBy(() -> harness.castFlashback(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Army of the Damned");
    }

    @Test
    @DisplayName("Flashback cannot be cast for the card's mana cost")
    void flashbackRequiresItsOwnCost() {
        harness.setGraveyard(player1, List.of(new ArmyOfTheDamned()));
        harness.addMana(player1, ManaColor.BLACK, 8);

        assertThatThrownBy(() -> harness.castFlashback(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Army of the Damned");
    }

    @Test
    @DisplayName("Normal casting followed by flashback creates twenty-six tapped Zombies")
    void canFlashbackAfterNormalCasting() {
        harness.setHand(player1, List.of(new ArmyOfTheDamned()));
        harness.addMana(player1, ManaColor.BLACK, 18);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.assertInGraveyard(player1, "Army of the Damned");
        harness.castAndResolveFlashback(player1, 0, null);

        assertThat(findPermanents(player1, "Zombie")).hasSize(26)
                .allSatisfy(zombie -> assertThat(zombie.isTapped()).isTrue());
        assertThat(findPermanents(player2, "Zombie")).isEmpty();
        harness.assertNotInGraveyard(player1, "Army of the Damned");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Army of the Damned"));
    }
}
