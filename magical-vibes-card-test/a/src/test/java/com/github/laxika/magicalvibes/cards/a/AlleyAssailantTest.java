package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.m.Murder;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AlleyAssailant.class, Murder.class, Shock.class})
class AlleyAssailantTest extends BaseCardTest {

    @Test
    @DisplayName("Disguise gives the face-down creature ward {2}")
    void disguiseGivesFaceDownCreatureWard() {
        harness.setHand(player1, List.of(new AlleyAssailant()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        resolveAllTriggers();

        Permanent assailant = findPermanent(player1, "Alley Assailant");
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, assailant.getId());
        resolveAllTriggers();

        assertThat(assailant.isFaceDown()).isTrue();
        harness.assertOnBattlefield(player1, "Alley Assailant");
        harness.assertNotInGraveyard(player1, "Alley Assailant");
        harness.assertInGraveyard(player2, "Shock");
    }

    @Test
    @DisplayName("Enters tapped when cast face up")
    void entersTappedWhenCastFaceUp() {
        harness.setHand(player1, List.of(new AlleyAssailant()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent assailant = findPermanent(player1, "Alley Assailant");
        assertThat(assailant.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Turning face up makes an opponent lose 3 life and its controller gain 3 life")
    void turningFaceUpDrainsTargetOpponent() {
        harness.setHand(player1, List.of(new AlleyAssailant()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        resolveAllTriggers();

        Permanent assailant = findPermanent(player1, "Alley Assailant");
        harness.setLife(player1, 10);
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(assailant));
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(assailant.isFaceDown()).isFalse();
        harness.assertLife(player1, 13);
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Disguise enters untapped without triggering the life drain")
    void disguiseEntersUntappedWithoutDrainingLife() {
        harness.setHand(player1, List.of(new AlleyAssailant()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        resolveAllTriggers();

        Permanent assailant = findPermanent(player1, "Alley Assailant");
        assertThat(assailant.isFaceDown()).isTrue();
        assertThat(assailant.isTapped()).isFalse();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("The face-up creature has no disguise ward")
    void faceUpCreatureDoesNotHaveWard() {
        harness.setHand(player1, List.of(new AlleyAssailant()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castCreature(player1, 0);
        resolveAllTriggers();

        Permanent assailant = findPermanent(player1, "Alley Assailant");
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, assailant.getId());
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Alley Assailant");
        assertThat(assailant.getMarkedDamage()).isEqualTo(2);
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Paying ward {2} lets a spell kill the face-down creature without draining life")
    void payingWardLetsSpellKillFaceDownCreature() {
        Permanent assailant = castFaceDown();
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 3);
        harness.castInstant(player2, 0, assailant.getId());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player2, true);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Alley Assailant");
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("The life drain still resolves when the creature is destroyed in response")
    void drainResolvesAfterCreatureIsDestroyed() {
        Permanent assailant = castFaceDown();
        turnFaceUpTargetingOpponent(assailant);
        harness.setHand(player2, List.of(new Murder()));
        harness.addMana(player2, ManaColor.BLACK, 3);
        harness.castInstant(player2, 0, assailant.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Alley Assailant");
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);

        resolveAllTriggers();

        harness.assertLife(player1, 23);
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Turning face up doesn't tap the creature")
    void turningFaceUpDoesNotTap() {
        Permanent assailant = castFaceDown();
        turnFaceUpTargetingOpponent(assailant);
        resolveAllTriggers();

        assertThat(assailant.isFaceDown()).isFalse();
        assertThat(assailant.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Can't be turned face up with only one black mana for its disguise cost")
    void cannotTurnFaceUpWithoutBothBlackMana() {
        Permanent assailant = castFaceDown();
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        int index = gd.playerBattlefields.get(player1.getId()).indexOf(assailant);

        assertThatThrownBy(() -> harness.turnFaceUp(player1, index))
                .isInstanceOf(IllegalStateException.class);

        assertThat(assailant.isFaceDown()).isTrue();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    private Permanent castFaceDown() {
        harness.setHand(player1, List.of(new AlleyAssailant()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        resolveAllTriggers();
        return findPermanent(player1, "Alley Assailant");
    }

    private void turnFaceUpTargetingOpponent(Permanent assailant) {
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(assailant));
        harness.handlePermanentChosen(player1, player2.getId());
    }
}
