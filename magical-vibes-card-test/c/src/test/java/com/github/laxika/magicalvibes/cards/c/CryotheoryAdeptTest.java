package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.k.KrotiqNestguard;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.model.CounterType;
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

@CardUsed({CryotheoryAdept.class, KrotiqNestguard.class, Mountain.class})
class CryotheoryAdeptTest extends BaseCardTest {

    private void prepareMainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
    }

    @Test
    @DisplayName("Graveyard ability taps and stuns target opponent's creature and exiles the card")
    void tapsAndStunsOpponentCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new KrotiqNestguard());
        harness.setGraveyard(player1, List.of(new CryotheoryAdept()));
        prepareMainPhase();

        harness.activateGraveyardAbility(player1, 0, target.getId());
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(1);
        harness.passBothPriorities();

        assertThat(target.isTapped()).isTrue();
        assertThat(target.getCounterCount(CounterType.STUN)).isEqualTo(1);
        harness.assertNotInGraveyard(player1, "Cryotheory Adept");
    }

    @Test
    @DisplayName("Can target a creature its controller controls")
    void canTargetOwnCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new KrotiqNestguard());
        harness.setGraveyard(player1, List.of(new CryotheoryAdept()));
        prepareMainPhase();

        harness.activateGraveyardAbility(player1, 0, target.getId());
        harness.passBothPriorities();

        assertThat(target.isTapped()).isTrue();
        assertThat(target.getCounterCount(CounterType.STUN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void rejectsNoncreatureTarget() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Mountain());
        harness.setGraveyard(player1, List.of(new CryotheoryAdept()));
        prepareMainPhase();

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0, land.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Cryotheory Adept");
    }

    @Test
    @DisplayName("Can only be activated as a sorcery")
    void sorcerySpeedOnly() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new KrotiqNestguard());
        harness.setGraveyard(player1, List.of(new CryotheoryAdept()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Cryotheory Adept");
    }

    @Test
    @DisplayName("Stun counter prevents the next untap")
    void stunPreventsNextUntap() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new KrotiqNestguard());
        harness.setGraveyard(player1, List.of(new CryotheoryAdept()));
        prepareMainPhase();

        harness.activateGraveyardAbility(player1, 0, target.getId());
        harness.passBothPriorities();

        harness.performUntapStep(player2);
        assertThat(target.isTapped()).isTrue();
        assertThat(target.getCounterCount(CounterType.STUN)).isZero();
        harness.performUntapStep(player2);
        assertThat(target.isTapped()).isFalse();
    }
}
