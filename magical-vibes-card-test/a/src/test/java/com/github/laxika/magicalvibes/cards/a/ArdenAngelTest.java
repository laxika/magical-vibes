package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BrazenDwarf;
import com.github.laxika.magicalvibes.cards.d.DuskmantleHouseOfShadow;
import com.github.laxika.magicalvibes.cards.p.PixieGuide;
import com.github.laxika.magicalvibes.cards.r.Reclaim;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArdenAngel.class, BrazenDwarf.class, DuskmantleHouseOfShadow.class, PixieGuide.class, Reclaim.class})
class ArdenAngelTest extends BaseCardTest {

    @Test
    @DisplayName("Returns from the graveyard to the battlefield on a roll of 1")
    void returnsFromGraveyardOnOne() {
        harness.forceDieRolls(1);
        ArdenAngel angel = new ArdenAngel();
        harness.setGraveyard(player1, List.of(angel));

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(angel.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(card -> card.getId().equals(angel.getId()));
    }

    @Test
    @DisplayName("No die is rolled if Arden Angel left the graveyard before the ability resolves")
    void doesNotRollAfterLeavingGraveyardBeforeResolution() {
        ArdenAngel angel = new ArdenAngel();
        harness.setGraveyard(player1, List.of(angel));

        advanceToUpkeep(player1);
        assertThat(gd.stack).hasSize(1);
        harness.setGraveyard(player1, List.of());
        harness.setExile(player1, List.of(angel));
        harness.passBothPriorities();

        assertThat(harness.diceRolled()).isEmpty();
        harness.assertNotOnBattlefield(player1, "Arden Angel");
    }

    @Test
    @DisplayName("No die is rolled if Arden Angel left the graveyard and came back before the ability resolves")
    void doesNotRollIfItLeftGraveyardAndCameBack() {
        ArdenAngel angel = new ArdenAngel();
        harness.setGraveyard(player1, List.of(angel));
        harness.setLibrary(player1, List.of());
        harness.setHand(player1, List.of(new Reclaim()));
        harness.addToBattlefield(player1, new DuskmantleHouseOfShadow());

        advanceToUpkeep(player1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player1, 0, angel.getId());
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(angel);

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.activateAbility(player1, 0, 0, null, player1.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Arden Angel");
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(harness.diceRolled()).isEmpty();
        harness.assertInGraveyard(player1, "Arden Angel");
        harness.assertNotOnBattlefield(player1, "Arden Angel");
    }

    @Test
    @DisplayName("Doesn't trigger during an opponent's upkeep")
    void doesNotTriggerDuringOpponentsUpkeep() {
        harness.setGraveyard(player1, List.of(new ArdenAngel()));

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(harness.diceRolled()).isEmpty();
        harness.assertInGraveyard(player1, "Arden Angel");
        harness.assertNotOnBattlefield(player1, "Arden Angel");
    }

    @Test
    @DisplayName("Doesn't trigger while Arden Angel is on the battlefield")
    void doesNotTriggerFromBattlefield() {
        harness.addToBattlefield(player1, new ArdenAngel());

        advanceToUpkeep(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(harness.diceRolled()).isEmpty();
    }

    @Test
    @DisplayName("Each Arden Angel in the graveyard triggers and rolls separately")
    void eachGraveyardCopyReturnsIndependently() {
        harness.forceDieRolls(1, 1);
        ArdenAngel first = new ArdenAngel();
        ArdenAngel second = new ArdenAngel();
        harness.setGraveyard(player1, List.of(first, second));

        advanceToUpkeep(player1);
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(harness.diceRolled()).hasSize(2);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard().getId())
                .contains(first.getId(), second.getId());
        harness.assertNotInGraveyard(player1, "Arden Angel");
    }

    @Test
    @DisplayName("Stays in the graveyard on a roll of 2")
    void staysInGraveyardOnOtherResults() {
        harness.forceDieRolls(2);
        ArdenAngel angel = new ArdenAngel();
        harness.setGraveyard(player1, List.of(angel));

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().getId().equals(angel.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(angel.getId()));
    }

    @ParameterizedTest
    @ValueSource(ints = {3, 4})
    @DisplayName("Stays in the graveyard on a roll of 3 or 4")
    void higherDieResultsDoNotReturnAngel(int result) {
        harness.forceDieRolls(result);
        harness.setGraveyard(player1, List.of(new ArdenAngel()));

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(harness.diceRolled()).hasSize(1);
        harness.assertInGraveyard(player1, "Arden Angel");
        harness.assertNotOnBattlefield(player1, "Arden Angel");
    }

    @Test
    @DisplayName("A 1 that Pixie Guide's extra die makes the ignored lowest roll doesn't return Arden Angel")
    void ignoredOneDoesNotReturnAngel() {
        harness.forceDieRolls(1, 3);
        harness.addToBattlefield(player1, new PixieGuide());
        harness.setGraveyard(player1, List.of(new ArdenAngel()));

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(harness.diceRolled()).hasSize(2);
        harness.assertInGraveyard(player1, "Arden Angel");
        harness.assertNotOnBattlefield(player1, "Arden Angel");
    }

    @Test
    @DisplayName("Rolling for Arden Angel triggers an ability that watches for its controller rolling dice")
    void rollTriggersDiceWatcher() {
        harness.forceDieRolls(1);
        harness.addToBattlefield(player1, new BrazenDwarf());
        harness.setGraveyard(player1, List.of(new ArdenAngel()));
        int opponentLifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Arden Angel");
        assertThat(gd.stack).hasSize(1);
        harness.assertLife(player2, opponentLifeBefore);

        harness.passBothPriorities();

        harness.assertLife(player2, opponentLifeBefore - 1);
    }

    /** Makes the d4 roll the given results in order, repeating the last one. */
}
