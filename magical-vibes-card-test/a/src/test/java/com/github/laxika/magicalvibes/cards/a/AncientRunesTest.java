package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BottleGnomes;
import com.github.laxika.magicalvibes.cards.d.Disenchant;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

@CardUsed({AncientRunes.class, BottleGnomes.class, Disenchant.class})
class AncientRunesTest extends BaseCardTest {

    @Test
    @DisplayName("Deals damage to the active player equal to the artifacts they control")
    void damagesActivePlayerByArtifactCount() {
        harness.addToBattlefield(player1, new AncientRunes());
        harness.addToBattlefield(player1, new BottleGnomes());
        harness.addToBattlefield(player1, new BottleGnomes());

        advanceToUpkeep(player1);
        harness.passBothPriorities(); // resolve trigger

        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Damages each player based on their own artifacts during their own upkeep")
    void damagesEachPlayerByOwnArtifacts() {
        harness.addToBattlefield(player1, new AncientRunes());
        harness.addToBattlefield(player2, new BottleGnomes());
        harness.addToBattlefield(player2, new BottleGnomes());
        harness.addToBattlefield(player2, new BottleGnomes());

        advanceToUpkeep(player2);
        harness.passBothPriorities(); // resolve trigger

        harness.assertLife(player2, 17);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Deals no damage when the active player controls no artifacts")
    void noDamageWithoutArtifacts() {
        harness.addToBattlefield(player1, new AncientRunes());

        advanceToUpkeep(player1);
        harness.passBothPriorities(); // resolve trigger

        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Counts artifacts when the upkeep trigger resolves")
    void countsArtifactsAtResolution() {
        harness.addToBattlefield(player1, new AncientRunes());
        harness.addToBattlefield(player1, new BottleGnomes());

        advanceToUpkeep(player1);
        harness.addToBattlefield(player1, new BottleGnomes());
        harness.passBothPriorities(); // resolve trigger

        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Does not count artifacts controlled by the nonactive player")
    void doesNotCountNonactivePlayersArtifacts() {
        harness.addToBattlefield(player1, new AncientRunes());
        harness.addToBattlefield(player1, new BottleGnomes());
        harness.addToBattlefield(player2, new BottleGnomes());

        advanceToUpkeep(player2);
        harness.passBothPriorities(); // resolve trigger

        harness.assertLife(player2, 19);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("An artifact sacrificed in response is not counted when the trigger resolves")
    void excludesArtifactsSacrificedInResponse() {
        harness.addToBattlefield(player1, new AncientRunes());
        harness.addToBattlefield(player1, new BottleGnomes());
        harness.addToBattlefield(player1, new BottleGnomes());

        advanceToUpkeep(player1);
        harness.activateAbility(player1, 1, null, null);
        resolveAllTriggers();

        harness.assertLife(player1, 22);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("An upkeep trigger still deals damage after Ancient Runes is destroyed in response")
    void triggerResolvesAfterRunesLeavesBattlefield() {
        Permanent runes = harness.addToBattlefieldAndReturn(player1, new AncientRunes());
        harness.addToBattlefield(player2, new BottleGnomes());
        harness.addToBattlefield(player2, new BottleGnomes());

        advanceToUpkeep(player2);
        harness.setHand(player2, List.of(new Disenchant()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player2, 0, runes.getId());
        harness.assertInGraveyard(player1, "Ancient Runes");
        harness.assertLife(player2, 20);
        harness.passBothPriorities(); // resolve trigger

        harness.assertLife(player2, 18);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Each Ancient Runes deals damage independently during the same upkeep")
    void multipleRunesTriggerIndependently() {
        harness.addToBattlefield(player1, new AncientRunes());
        harness.addToBattlefield(player2, new AncientRunes());
        harness.addToBattlefield(player2, new BottleGnomes());
        harness.addToBattlefield(player2, new BottleGnomes());

        advanceToUpkeep(player2);
        resolveAllTriggers();

        harness.assertLife(player2, 16);
        harness.assertLife(player1, 20);
    }
}
