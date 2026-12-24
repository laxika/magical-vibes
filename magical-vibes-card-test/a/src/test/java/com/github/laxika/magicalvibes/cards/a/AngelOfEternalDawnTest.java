package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.b.BloodstokeHowler;
import com.github.laxika.magicalvibes.cards.e.EgonGodOfDeath;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.t.ThroneOfDeath;
import com.github.laxika.magicalvibes.model.DayNight;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LastTurnFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AngelOfEternalDawn.class, GrizzlyBears.class, Blaze.class, BloodstokeHowler.class,
        EgonGodOfDeath.class, ThroneOfDeath.class})
class AngelOfEternalDawnTest extends BaseCardTest {

    @Test
    @DisplayName("It becomes day when the Angel enters while it is night")
    void becomesDayWhenItEntersEvenIfItWasNight() {
        gd.dayNight = DayNight.NIGHT;
        castAngel();

        assertThat(gd.dayNight).isEqualTo(DayNight.DAY);
    }

    @Test
    @DisplayName("An opponent can't cast a spell with mana value greater than the number of turns they have begun")
    void opponentsCannotCastSpellsAboveTheirTurnsTaken() {
        prepareOpponentTurn(1);

        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.addMana(player2, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.castCreature(player2, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
    }

    @Test
    @DisplayName("An opponent may cast a spell with mana value equal to the number of turns they have begun")
    void opponentsMayCastSpellsWithinTheirTurnsTaken() {
        prepareOpponentTurn(2);

        harness.castFromHand(player2, new GrizzlyBears(), "{1}{G}");

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("It becomes day when the Angel enters while it is neither day nor night")
    void becomesDayWhenNoDesignationHasBeenEstablished() {
        gd.dayNight = DayNight.NEITHER;

        castAngel();

        assertThat(gd.dayNight).isEqualTo(DayNight.DAY);
    }

    @Test
    @DisplayName("It stays day on the controller's turn after a turn without spells")
    void cannotBecomeNightOnControllersTurnAfterNoSpellsWereCast() {
        harness.addToBattlefield(player1, new AngelOfEternalDawn());
        gd.dayNight = DayNight.DAY;
        LastTurnFixtures.spellsCast(gd, player1.getId(), 0);

        harness.performUntapStep(player1);

        assertThat(gd.dayNight).isEqualTo(DayNight.DAY);
    }

    @Test
    @DisplayName("It stays day on an opponent's turn after a turn without spells")
    void cannotBecomeNightOnOpponentsTurnAfterNoSpellsWereCast() {
        harness.addToBattlefield(player1, new AngelOfEternalDawn());
        gd.dayNight = DayNight.DAY;
        LastTurnFixtures.spellsCast(gd, player2.getId(), 0);

        harness.performUntapStep(player2);

        assertThat(gd.dayNight).isEqualTo(DayNight.DAY);
    }

    @Test
    @DisplayName("It can become night again once the Angel has left the battlefield")
    void canBecomeNightAfterAngelLeaves() {
        Permanent angel = harness.addToBattlefieldAndReturn(player1, new AngelOfEternalDawn());
        gd.dayNight = DayNight.DAY;
        LastTurnFixtures.noSpellsCast(gd);
        harness.performUntapStep(player2);
        assertThat(gd.dayNight).isEqualTo(DayNight.DAY);

        gd.playerBattlefields.get(player1.getId()).remove(angel);
        harness.performUntapStep(player2);

        assertThat(gd.dayNight).isEqualTo(DayNight.NIGHT);
    }

    @Test
    @DisplayName("The Angel's controller may cast spells with mana value greater than the turns they have begun")
    void controllerMayCastSpellsAboveTheirTurnsBegun() {
        gd.turnsTakenByPlayer.put(player1.getId(), 1);
        harness.addToBattlefield(player1, new AngelOfEternalDawn());

        harness.castFromHand(player1, new AngelOfEternalDawn(), "{2}{W}");

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("The limit counts the casting opponent's turns, not those of the Angel's controller")
    void restrictionUsesOpponentsTurnsRatherThanAngelsControllersTurns() {
        gd.turnsTakenByPlayer.put(player1.getId(), 1);
        prepareOpponentTurn(3);

        harness.castFromHand(player2, new AngelOfEternalDawn(), "{2}{W}");

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("An opponent can't choose an X that makes the spell's mana value greater than their turns begun")
    void opponentCannotChooseTooLargeX() {
        prepareOpponentTurn(2);
        harness.setHand(player2, List.of(new Blaze()));
        harness.addMana(player2, ManaColor.RED, 3);

        assertThatThrownBy(() -> harness.castSorcery(player2, 0, 2, player1.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An opponent may choose an X that keeps the spell's mana value within their turns begun")
    void opponentMayChooseSmallEnoughX() {
        prepareOpponentTurn(2);
        harness.setHand(player2, List.of(new Blaze()));
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castSorcery(player2, 0, 1, player1.getId());

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("An opponent may cast a modal double-faced card's cheaper back face when only the front is too expensive")
    void modalDoubleFacedCardIsJudgedByTheFaceCast() {
        prepareOpponentTurn(1);
        harness.setHand(player2, List.of(new EgonGodOfDeath()));
        harness.addMana(player2, ManaColor.BLACK, 1);

        harness.castCreature(player2, 0, 1);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("An opponent may cast an expensive creature face down because a face-down spell has mana value 0")
    void opponentMayCastExpensiveCreatureFaceDown() {
        prepareOpponentTurn(1);
        harness.setHand(player2, List.of(new BloodstokeHowler()));
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        // Only the face-down characteristics are judged by a prohibition on casting (CR 708.4).
        harness.castCreatureWithMorph(player2, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().isCastFaceDown()).isTrue();
    }

    private void prepareOpponentTurn(int turnsBegun) {
        gd.turnsTakenByPlayer.put(player2.getId(), turnsBegun);
        harness.addToBattlefield(player1, new AngelOfEternalDawn());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private void castAngel() {
        harness.castFromHand(player1, new AngelOfEternalDawn(), "{2}{W}");
        resolveAllTriggers();
    }
}
