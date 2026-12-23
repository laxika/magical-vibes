package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Spellbook;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BartolomDelPresidio.class, Forest.class, GrizzlyBears.class, Spellbook.class})
class BartolomDelPresidioTest extends BaseCardTest {

    @Test
    @DisplayName("Sacrificing another creature puts a +1/+1 counter on Bartolomé del Presidio")
    void sacrificingAnotherCreaturePutsCounter() {
        Permanent bartolom = addCreatureReady(player1, new BartolomDelPresidio());
        harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(bartolom.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, bartolom)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, bartolom)).isEqualTo(2);
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Sacrificing another artifact puts a +1/+1 counter on Bartolomé del Presidio")
    void sacrificingAnotherArtifactPutsCounter() {
        Permanent bartolom = addCreatureReady(player1, new BartolomDelPresidio());
        harness.addToBattlefieldAndReturn(player1, new Spellbook());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(bartolom.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, bartolom)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, bartolom)).isEqualTo(2);
        harness.assertInGraveyard(player1, "Spellbook");
    }

    @Test
    @DisplayName("The activated ability cannot sacrifice Bartolomé del Presidio itself")
    void activatedAbilityRequiresAnotherPermanent() {
        addCreatureReady(player1, new BartolomDelPresidio());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The controller chooses which permanent to sacrifice and can activate again in response")
    void choosesSacrificeAndActivatesAgainInResponse() {
        Permanent bartolom = addCreatureReady(player1, new BartolomDelPresidio());
        harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent spellbook = harness.addToBattlefieldAndReturn(player1, new Spellbook());

        harness.activateAbility(player1, 0, null, null);
        harness.handlePermanentChosen(player1, spellbook.getId());

        harness.assertInGraveyard(player1, "Spellbook");
        harness.assertOnBattlefield(player1, "Grizzly Bears");

        harness.activateAbility(player1, 0, null, null);

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.stack).hasSize(2);

        harness.passBothPriorities();
        assertThat(bartolom.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);

        harness.passBothPriorities();
        assertThat(bartolom.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("A land that is neither a creature nor an artifact can't be sacrificed")
    void cannotSacrificeLand() {
        addCreatureReady(player1, new BartolomDelPresidio());
        harness.addToBattlefieldAndReturn(player1, new Forest());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Forest");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The sacrifice is paid on activation, before the counter ability resolves")
    void sacrificeIsPaidBeforeCounterResolves() {
        Permanent bartolom = addCreatureReady(player1, new BartolomDelPresidio());
        harness.addToBattlefieldAndReturn(player1, new Spellbook());

        harness.activateAbility(player1, 0, null, null);

        harness.assertInGraveyard(player1, "Spellbook");
        harness.assertNotOnBattlefield(player1, "Spellbook");
        assertThat(bartolom.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(bartolom.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The ability can be activated while Bartolomé del Presidio is summoning sick and tapped")
    void canActivateWhileSummoningSickAndTapped() {
        Permanent bartolom = harness.addToBattlefieldAndReturn(player1, new BartolomDelPresidio());
        bartolom.setSummoningSick(true);
        bartolom.tap();
        harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(bartolom.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("An opponent's creature can't be sacrificed to pay the cost")
    void cannotSacrificeOpponentsPermanent() {
        Permanent bartolom = addCreatureReady(player1, new BartolomDelPresidio());
        harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(bartolom.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
    }
}
