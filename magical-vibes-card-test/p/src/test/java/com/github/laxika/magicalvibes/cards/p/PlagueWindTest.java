package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HowlingMine;
import com.github.laxika.magicalvibes.cards.t.TrollAscetic;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({PlagueWind.class, GrizzlyBears.class, HowlingMine.class, TrollAscetic.class, PaladinEnVec.class})
class PlagueWindTest extends BaseCardTest {

    @Test
    @DisplayName("Casting Plague Wind puts it on the stack as a sorcery")
    void castingPutsItOnStack() {
        PlagueWind plagueWind = new PlagueWind();
        harness.castFromHand(player1, plagueWind, "{7}{B}{B}");

        GameData gd = harness.getGameData();
        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.SORCERY_SPELL);
        assertThat(entry.getCard()).isInstanceOf(PlagueWind.class);
    }

    @Test
    @DisplayName("Plague Wind destroys only creatures you do not control")
    void destroysOnlyOpponentsCreatures() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.castFromHand(player1, new PlagueWind(), "{7}{B}{B}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Plague Wind does not destroy noncreature permanents you do not control")
    void doesNotDestroyOpponentsNonCreatures() {
        harness.addToBattlefield(player2, new HowlingMine());
        harness.castFromHand(player1, new PlagueWind(), "{7}{B}{B}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Howling Mine");
    }

    @Test
    @DisplayName("Plague Wind resolves when no creatures are on the battlefield")
    void resolvesWithoutCreatures() {
        harness.castFromHand(player1, new PlagueWind(), "{7}{B}{B}");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Plague Wind");
    }

    @Test
    @DisplayName("Creatures destroyed by Plague Wind cannot be regenerated")
    void ignoresRegenerationShields() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        Permanent opposingBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        WaitingEffects.addRegenerationShields(gd, opposingBears.getId(), 2);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromHand(player1, new PlagueWind(), "{7}{B}{B}");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Indestructible creatures you do not control survive Plague Wind")
    void indestructibleOpponentCreaturesSurvive() {
        Permanent opposingBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        PermanentGrants.keywordUntilEndOfTurn(gd, opposingBears, Keyword.INDESTRUCTIBLE);

        harness.castFromHand(player1, new PlagueWind(), "{7}{B}{B}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Plague Wind destroys a hexproof creature despite regeneration activated in response")
    void destroysHexproofCreatureDespiteRegenerationResponse() {
        Permanent troll = harness.addToBattlefieldAndReturn(player2, new TrollAscetic());
        harness.castFromHand(player1, new PlagueWind(), "{7}{B}{B}");

        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.passPriority(player1);
        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(troll.getId())).isPositive();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Troll Ascetic");
        harness.assertInGraveyard(player2, "Troll Ascetic");
        harness.assertInGraveyard(player1, "Plague Wind");
    }

    @Test
    @DisplayName("Plague Wind destroys all opposing creatures including creatures with protection from black")
    void destroysMultipleCreaturesIncludingProtectionFromBlack() {
        harness.addToBattlefield(player1, new PaladinEnVec());
        harness.addToBattlefield(player2, new PaladinEnVec());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new HowlingMine());

        harness.castFromHand(player1, new PlagueWind(), "{7}{B}{B}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Paladin en-Vec");
        harness.assertNotOnBattlefield(player2, "Paladin en-Vec");
        harness.assertInGraveyard(player2, "Paladin en-Vec");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Howling Mine");
    }
}
