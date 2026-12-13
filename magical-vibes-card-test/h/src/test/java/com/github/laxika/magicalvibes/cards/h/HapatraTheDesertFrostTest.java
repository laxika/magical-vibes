package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.a.ArmoredTransport;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({HapatraTheDesertFrost.class, ArmoredTransport.class})
class HapatraTheDesertFrostTest extends BaseCardTest {

    @Test
    @DisplayName("Taps the targeted opponent creature and puts a stun counter on it")
    void tapsAndStunsTarget() {
        Permanent target = addCreatureReady(player2, new ArmoredTransport());
        Permanent other = addCreatureReady(player2, new ArmoredTransport());

        castHapatra(List.of(target.getId()));

        assertThat(target.isTapped()).isTrue();
        assertThat(target.getCounterCount(CounterType.STUN)).isEqualTo(1);
        assertThat(other.isTapped()).isFalse();
        assertThat(other.getCounterCount(CounterType.STUN)).isZero();
    }

    @Test
    @DisplayName("Up to one target — enters with no target chosen")
    void canChooseNoTargets() {
        addCreatureReady(player2, new ArmoredTransport());

        castHapatra(List.of());

        harness.assertOnBattlefield(player1, "Hapatra, the Desert Frost");
    }

    @Test
    @DisplayName("Cannot target two creatures controlled by the same opponent")
    void cannotTargetTwoOfSameOpponent() {
        Permanent first = addCreatureReady(player2, new ArmoredTransport());
        Permanent second = addCreatureReady(player2, new ArmoredTransport());
        prepareCast();

        assertThatThrownBy(() -> harness.castCreature(player1, 0, List.of(first.getId(), second.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a creature you control")
    void cannotTargetOwnCreature() {
        Permanent own = addCreatureReady(player1, new ArmoredTransport());
        prepareCast();

        assertThatThrownBy(() -> harness.castCreature(player1, 0, List.of(own.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Activated ability untaps target creature")
    void untapsTargetCreature() {
        Permanent hapatra = addCreatureReady(player1, new HapatraTheDesertFrost());
        Permanent creature = addCreatureReady(player1, new ArmoredTransport());
        creature.tap();
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(hapatra), null,
                creature.getId());
        harness.passBothPriorities();

        assertThat(creature.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Untapping a stunned creature removes a stun counter instead")
    void untapOnStunnedCreatureRemovesCounter() {
        Permanent target = addCreatureReady(player2, new ArmoredTransport());
        castHapatra(List.of(target.getId()));
        Permanent hapatra = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard() instanceof HapatraTheDesertFrost).findFirst().orElseThrow();
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(hapatra), null,
                target.getId());
        harness.passBothPriorities();

        assertThat(target.isTapped()).isTrue();
        assertThat(target.getCounterCount(CounterType.STUN)).isZero();
    }

    private void castHapatra(List<UUID> targetIds) {
        prepareCast();
        harness.castCreature(player1, 0, targetIds);
        resolveAllTriggers();
    }

    private void prepareCast() {
        harness.setHand(player1, List.of(new HapatraTheDesertFrost()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
    }
}
