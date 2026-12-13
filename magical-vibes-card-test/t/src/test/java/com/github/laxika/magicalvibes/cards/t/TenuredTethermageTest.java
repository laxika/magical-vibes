package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.a.Arachnoid;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TenuredTethermage.class, Forest.class, Arachnoid.class})
class TenuredTethermageTest extends BaseCardTest {

    @Test
    @DisplayName("Sacrificing a land on entry creates two tapped Heartwood tokens")
    void sacrificeLandCreatesTwoTappedHeartwoods() {
        harness.addToBattlefield(player1, new Forest());
        castTethermage();

        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Forest");
        List<Permanent> heartwoods = heartwoods();
        assertThat(heartwoods).hasSize(2);
        assertThat(heartwoods).allMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("Declining the sacrifice keeps the land and creates no tokens")
    void decliningCreatesNoTokens() {
        harness.addToBattlefield(player1, new Forest());
        castTethermage();

        harness.handleMayAbilityChosen(player1, false);

        harness.assertOnBattlefield(player1, "Forest");
        assertThat(heartwoods()).isEmpty();
    }

    @Test
    @DisplayName("With no land to sacrifice no tokens are created")
    void noLandCreatesNoTokens() {
        castTethermage();
        if (gd.interaction.isAwaitingInput()) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(heartwoods()).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Tapping two untapped artifacts puts two +1/+1 counters on it")
    void tapTwoArtifactsPutsTwoCounters() {
        Permanent mage = harness.addToBattlefieldAndReturn(player1, new TenuredTethermage());
        Permanent a1 = addCreatureReady(player1, new Arachnoid());
        Permanent a2 = addCreatureReady(player1, new Arachnoid());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(a1.isTapped()).isTrue();
        assertThat(a2.isTapped()).isTrue();
        assertThat(mage.isTapped()).isFalse();
        assertThat(mage.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Cannot activate with only one untapped artifact")
    void cannotActivateWithOneArtifact() {
        Permanent mage = harness.addToBattlefieldAndReturn(player1, new TenuredTethermage());
        addCreatureReady(player1, new Arachnoid());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(mage.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private void castTethermage() {
        harness.castFromHand(player1, new TenuredTethermage(), "{1}{R}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    private List<Permanent> heartwoods() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().getName().equals("Heartwood"))
                .toList();
    }
}
