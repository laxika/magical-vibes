package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.c.CemeteryGate;
import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MesaFalcon;
import com.github.laxika.magicalvibes.cards.s.SpectralBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ApocalypseChime.class, AetherStorm.class, AnHavvaTownship.class, CemeteryGate.class, Clone.class, Forest.class,
        GrizzlyBears.class, MesaFalcon.class, SpectralBears.class})
class ApocalypseChimeTest extends BaseCardTest {

    /** Chime on player1's battlefield with two mana available in their main phase. */
    private void chimeReady() {
        prepareChime(player1, TurnStep.PRECOMBAT_MAIN, 2);
    }

    private void prepareChime(Player activePlayer, TurnStep step, int mana) {
        harness.addToBattlefield(player1, new ApocalypseChime());
        harness.addMana(player1, ManaColor.COLORLESS, mana);
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(step);
        harness.clearPriorityPassed();
    }

    private void ringChime() {
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Destroys Homelands permanents on both battlefields and spares everything else")
    void destroysOnlyHomelandsNames() {
        chimeReady();
        harness.addToBattlefield(player1, new SpectralBears());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new MesaFalcon());
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new AetherStorm());

        ringChime();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard().getName())
                .containsExactly("Grizzly Bears");
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .extracting(permanent -> permanent.getCard().getName())
                .containsExactly("Forest");
        harness.assertInGraveyard(player1, "Spectral Bears");
        harness.assertInGraveyard(player2, "Mesa Falcon");
        harness.assertInGraveyard(player2, "Aether Storm");
    }

    @Test
    @DisplayName("The ability can be activated outside the main phase")
    void canActivateOutsideMainPhase() {
        prepareChime(player1, TurnStep.END_STEP, 2);
        harness.addToBattlefield(player2, new SpectralBears());

        ringChime();

        harness.assertInGraveyard(player2, "Spectral Bears");
    }

    @Test
    @DisplayName("The ability cannot be activated without its two-mana cost")
    void cannotActivateWithoutEnoughMana() {
        prepareChime(player1, TurnStep.PRECOMBAT_MAIN, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Apocalypse Chime");
        harness.assertNotInGraveyard(player1, "Apocalypse Chime");
    }

    @Test
    @DisplayName("The Chime itself is sacrificed as a cost, so it is gone even before resolution")
    void chimeIsSacrificedAsACost() {
        chimeReady();

        harness.activateAbility(player1, 0, null, null);

        harness.assertInGraveyard(player1, "Apocalypse Chime");
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A regeneration shield does not save a destroyed Homelands permanent")
    void regenerationCannotSaveThem() {
        chimeReady();
        Permanent gate = harness.addToBattlefieldAndReturn(player2, new CemeteryGate());
        WaitingEffects.addRegenerationShields(gd, gate.getId(), 1);

        ringChime();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        harness.assertInGraveyard(player2, "Cemetery Gate");
    }

    @Test
    @DisplayName("A token with a Homelands name survives")
    void tokenWithHomelandsNameSurvives() {
        chimeReady();
        Card token = new SpectralBears();
        token.setToken(true);
        harness.addToBattlefield(player2, token);

        ringChime();

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .extracting(permanent -> permanent.getCard().getName())
                .containsExactly("Spectral Bears");
    }

    @Test
    @DisplayName("A permanent with an HML spell name is also destroyed")
    void destroysPermanentWithHomelandsSpellName() {
        chimeReady();
        Card renamedPermanent = new GrizzlyBears();
        renamedPermanent.setName("An-Havva Inn");
        harness.addToBattlefield(player2, renamedPermanent);

        ringChime();

        harness.assertInGraveyard(player2, "An-Havva Inn");
    }

    @Test
    @DisplayName("A tapped Chime cannot pay its activation cost")
    void cannotActivateWhileTapped() {
        chimeReady();
        gd.playerBattlefields.get(player1.getId()).getFirst().tap();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Apocalypse Chime");
        harness.assertNotInGraveyard(player1, "Apocalypse Chime");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The Chime can be activated during the opponent's turn")
    void canActivateDuringOpponentsTurn() {
        prepareChime(player2, TurnStep.PRECOMBAT_MAIN, 2);
        harness.addToBattlefield(player2, new SpectralBears());

        ringChime();

        harness.assertInGraveyard(player1, "Apocalypse Chime");
        harness.assertInGraveyard(player2, "Spectral Bears");
    }

    @Test
    @DisplayName("Matching permanents entering before resolution are destroyed too")
    void checksBattlefieldAtResolution() {
        chimeReady();
        harness.activateAbility(player1, 0, null, null);
        harness.addToBattlefield(player2, new MesaFalcon());

        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Mesa Falcon");
        harness.assertInGraveyard(player2, "Mesa Falcon");
    }

    @Test
    @DisplayName("Indestructible prevents destruction even though regeneration is forbidden")
    void indestructiblePermanentSurvives() {
        chimeReady();
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new SpectralBears());
        PermanentGrants.keyword(gd, bears, Keyword.INDESTRUCTIBLE);
        harness.addToBattlefield(player2, new MesaFalcon());

        ringChime();

        harness.assertOnBattlefield(player2, "Spectral Bears");
        harness.assertNotInGraveyard(player2, "Spectral Bears");
        harness.assertInGraveyard(player2, "Mesa Falcon");
    }

    @Test
    @DisplayName("A face-down Homelands creature has no name and survives")
    void faceDownPermanentSurvives() {
        chimeReady();
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new SpectralBears());
        bears.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        harness.addToBattlefield(player2, new MesaFalcon());

        ringChime();

        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(bears);
        harness.assertInGraveyard(player2, "Mesa Falcon");
    }

    @Test
    @DisplayName("A Clone that copied a Homelands creature has its name and is destroyed")
    void destroysCopyOfHomelandsCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new SpectralBears());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());
        harness.assertOnBattlefield(player1, "Spectral Bears");
        chimeReady();

        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Clone");
        harness.assertInGraveyard(player2, "Spectral Bears");
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Matching lands and other artifacts are destroyed")
    void destroysMatchingLandsAndArtifacts() {
        chimeReady();
        harness.addToBattlefield(player2, new AnHavvaTownship());
        harness.addToBattlefield(player2, new ApocalypseChime());

        ringChime();

        harness.assertInGraveyard(player2, "An-Havva Township");
        harness.assertInGraveyard(player2, "Apocalypse Chime");
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
    }
}
