package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AvishkarRaceway.class, Forest.class})
class AvishkarRacewayTest extends BaseCardTest {

    @Test
    @DisplayName("Taps for one colorless mana without max speed")
    void tapsForColorlessMana() {
        addRaceway(player1);
        forceSorcerySpeed(player1);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("At max speed, discards a card to draw a card")
    void maxSpeedAbilityDiscardsAndDraws() {
        addRaceway(player1);
        harness.setHand(player1, List.of(new Forest()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        gd.playerSpeeds.put(player1.getId(), 4);
        forceSorcerySpeed(player1);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        harness.assertInGraveyard(player1, "Forest");
    }

    @Test
    @DisplayName("The draw ability can't be activated at speed 3")
    void cannotActivateBelowMaxSpeed() {
        Permanent raceway = addRaceway(player1);
        harness.setHand(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        gd.playerSpeeds.put(player1.getId(), 3);
        forceSorcerySpeed(player1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("max speed");
        assertThat(raceway).isIn(gd.playerBattlefields.get(player1.getId()));
    }

    @Test
    @DisplayName("Playing Raceway starts only its controller's engines")
    void playingRacewayStartsOnlyItsControllersEngines() {
        harness.setHand(player1, List.of(new AvishkarRaceway()));
        forceSorcerySpeed(player1);

        harness.playLand(player1, 0);

        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(1);
        assertThat(gd.playerSpeeds.getOrDefault(player2.getId(), 0)).isZero();
    }

    @Test
    @DisplayName("Playing Raceway does not reset existing speed")
    void enteringRacewayDoesNotResetExistingSpeed() {
        gd.playerSpeeds.put(player1.getId(), 3);
        harness.setHand(player1, List.of(new AvishkarRaceway()));
        forceSorcerySpeed(player1);

        harness.playLand(player1, 0);

        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(3);
    }

    @Test
    @DisplayName("Speed increases only once a turn, and only when an opponent loses life")
    void speedIncreasesOnlyOnceWhenOpponentLosesLifeOnControllersTurn() {
        addRaceway(player1);
        forceSorcerySpeed(player1);
        harness.runStateBasedActions();

        harness.inMutationScope(() -> harness.getLifeSupport()
                .applyLifeLoss(gd, player1.getId(), 1, "Life loss"));
        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(1);

        harness.inMutationScope(() -> harness.getLifeSupport()
                .applyLifeLoss(gd, player2.getId(), 1, "Life loss"));
        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(1);
        harness.passBothPriorities();
        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(2);

        harness.inMutationScope(() -> harness.getLifeSupport()
                .applyLifeLoss(gd, player2.getId(), 1, "Life loss"));
        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("An opponent losing life on their own turn does not increase speed")
    void opponentsLifeLossOnTheirTurnDoesNotIncreaseSpeed() {
        addRaceway(player1);
        forceSorcerySpeed(player2);
        harness.runStateBasedActions();

        harness.inMutationScope(() -> harness.getLifeSupport()
                .applyLifeLoss(gd, player2.getId(), 1, "Life loss"));

        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("The draw ability is unavailable until the increase to speed 4 resolves")
    void cannotLootBeforeSpeedIncreaseTriggerResolves() {
        Permanent raceway = addRaceway(player1);
        harness.setHand(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        gd.playerSpeeds.put(player1.getId(), 3);
        forceSorcerySpeed(player1);

        harness.inMutationScope(() -> harness.getLifeSupport()
                .applyLifeLoss(gd, player2.getId(), 1, "Life loss"));

        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(3);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("max speed");
        assertThat(raceway.isTapped()).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Can be activated on an opponent's turn, and all costs are paid before the draw")
    void canLootOnOpponentsTurnAndPaysCostsBeforeDrawing() {
        Permanent raceway = addRaceway(player1);
        Forest discarded = new Forest();
        Forest drawn = new Forest();
        harness.setHand(player1, List.of(discarded));
        harness.setLibrary(player1, List.of(drawn));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        gd.playerSpeeds.put(player1.getId(), 4);
        forceSorcerySpeed(player2);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleCardChosen(player1, 0);

        assertThat(raceway.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
    }

    @Test
    @DisplayName("The draw ability can't be activated with an empty hand")
    void cannotLootWithoutACardToDiscard() {
        Permanent raceway = addRaceway(player1);
        harness.setHand(player1, List.of());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        gd.playerSpeeds.put(player1.getId(), 4);
        forceSorcerySpeed(player1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("discard");

        assertThat(raceway.isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(3);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The draw ability can't be activated while Raceway is tapped")
    void cannotLootWithTappedRaceway() {
        Permanent raceway = addRaceway(player1);
        raceway.tap();
        harness.setHand(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        gd.playerSpeeds.put(player1.getId(), 4);
        forceSorcerySpeed(player1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("tapped");

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An opponent's max speed does not enable the draw ability")
    void opponentsMaxSpeedDoesNotEnableAbility() {
        Permanent raceway = addRaceway(player1);
        harness.setHand(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        gd.playerSpeeds.put(player1.getId(), 1);
        gd.playerSpeeds.put(player2.getId(), 4);
        forceSorcerySpeed(player1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("max speed");
        assertThat(raceway.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Discards the chosen card and still draws if max speed is lost and Raceway is gone before resolution")
    void activatedAbilityResolvesWithoutMaxSpeedOrRaceway() {
        Permanent raceway = addRaceway(player1);
        Forest kept = new Forest();
        Forest discarded = new Forest();
        Forest drawn = new Forest();
        harness.setHand(player1, List.of(kept, discarded));
        harness.setLibrary(player1, List.of(drawn));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        gd.playerSpeeds.put(player1.getId(), 4);
        forceSorcerySpeed(player1);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.handleCardChosen(player1, 1);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);

        gd.playerSpeeds.put(player1.getId(), 3);
        gd.playerBattlefields.get(player1.getId()).remove(raceway);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(kept, drawn);
    }

    private Permanent addRaceway(Player player) {
        return harness.addToBattlefieldAndReturn(player, new AvishkarRaceway());
    }

    private void forceSorcerySpeed(Player player) {
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }
}
