package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.MustBeBlockedByAllCreaturesEffect;

import com.github.laxika.magicalvibes.cards.g.GruulCluestone;
import com.github.laxika.magicalvibes.cards.k.KraulWarrior;
import com.github.laxika.magicalvibes.cards.p.PaladinEnVec;
import com.github.laxika.magicalvibes.cards.w.WindDrake;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArmedDangerous.class, GruulCluestone.class, KraulWarrior.class, PaladinEnVec.class, WindDrake.class})
class ArmedDangerousTest extends BaseCardTest {

    private static final int ARMED = 0;
    private static final int DANGEROUS = 1;
    private static final int FUSE = 2;

    @Test
    @DisplayName("Armed boosts the target and grants double strike")
    void armedBoostsAndGrantsDoubleStrike() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new KraulWarrior());

        harness.setHand(player1, List.of(new ArmedDangerous()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveSorcery(player1, 0, ARMED, bears.getId());

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.DOUBLE_STRIKE)).isTrue();
    }

    @Test
    @DisplayName("Dangerous makes the target require all able blockers")
    void dangerousMakesTargetRequireAllBlockers() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new KraulWarrior());

        harness.setHand(player1, List.of(new ArmedDangerous()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveSorcery(player1, 0, DANGEROUS, bears.getId());

        assertThat(gd.hasFloatingEffectOnPermanent(bears.getId(), MustBeBlockedByAllCreaturesEffect.class)).isTrue();
    }

    @Test
    @DisplayName("Fuse resolves Armed and Dangerous on independent targets")
    void fuseUsesIndependentTargets() {
        Permanent armedTarget = harness.addToBattlefieldAndReturn(player1, new KraulWarrior());
        Permanent dangerousTarget = harness.addToBattlefieldAndReturn(player2, new KraulWarrior());

        harness.setHand(player1, List.of(new ArmedDangerous()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castModalSorcery(player1, 0, FUSE, List.of(armedTarget.getId(), dangerousTarget.getId()));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, armedTarget)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, armedTarget)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, armedTarget, Keyword.DOUBLE_STRIKE)).isTrue();
        assertThat(gd.hasFloatingEffectOnPermanent(armedTarget.getId(), MustBeBlockedByAllCreaturesEffect.class)).isFalse();
        assertThat(gd.hasFloatingEffectOnPermanent(dangerousTarget.getId(), MustBeBlockedByAllCreaturesEffect.class)).isTrue();
    }

    @Test
    @DisplayName("Fuse allows both halves to target the same creature")
    void fuseAllowsSharedTarget() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new KraulWarrior());

        harness.setHand(player1, List.of(new ArmedDangerous()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castModalSorcery(player1, 0, FUSE, List.of(bears.getId(), bears.getId()));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.DOUBLE_STRIKE)).isTrue();
        assertThat(gd.hasFloatingEffectOnPermanent(bears.getId(), MustBeBlockedByAllCreaturesEffect.class)).isTrue();
    }

    @Test
    @DisplayName("Fuse requires the combined cost")
    void fuseRequiresCombinedCost() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new KraulWarrior());

        harness.setHand(player1, List.of(new ArmedDangerous()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castModalSorcery(player1, 0, FUSE,
                List.of(bears.getId(), bears.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The effects of both halves end at end of turn")
    void fusedEffectsExpireAtEndOfTurn() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new KraulWarrior());
        harness.setHand(player1, List.of(new ArmedDangerous()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castModalSorcery(player1, 0, FUSE, List.of(target.getId(), target.getId()));
        harness.passBothPriorities();
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, target, Keyword.DOUBLE_STRIKE)).isFalse();
        assertThat(gd.hasFloatingEffectOnPermanent(target.getId(), MustBeBlockedByAllCreaturesEffect.class)).isFalse();
    }

    @Test
    @DisplayName("Dangerous makes every untapped creature able to block the target do so")
    void dangerousRequiresEveryAbleBlockerButNotTappedCreatures() {
        Permanent attacker = addCreatureReady(player1, new KraulWarrior());
        Permanent firstBlocker = addCreatureReady(player2, new KraulWarrior());
        Permanent secondBlocker = addCreatureReady(player2, new KraulWarrior());
        Permanent tappedBlocker = addCreatureReady(player2, new KraulWarrior());
        tappedBlocker.tap();
        harness.setHand(player1, List.of(new ArmedDangerous()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castAndResolveSorcery(player1, 0, DANGEROUS, attacker.getId());

        attacker.setAttacking(true);
        prepareDeclareBlockers();
        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class);
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0), new BlockerAssignment(1, 0)));

        assertThat(firstBlocker.getBlockingTargetIds()).containsExactly(attacker.getId());
        assertThat(secondBlocker.getBlockingTargetIds()).containsExactly(attacker.getId());
        assertThat(tappedBlocker.isBlocking()).isFalse();
    }

    @Test
    @DisplayName("A fused spell still applies Dangerous when Armed's target has left the battlefield")
    void fuseStillResolvesDangerousWhenArmedTargetLeavesBattlefield() {
        Permanent armedTarget = harness.addToBattlefieldAndReturn(player1, new KraulWarrior());
        Permanent dangerousTarget = harness.addToBattlefieldAndReturn(player2, new KraulWarrior());
        harness.setHand(player1, List.of(new ArmedDangerous()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castModalSorcery(player1, 0, FUSE, List.of(armedTarget.getId(), dangerousTarget.getId()));

        gd.playerBattlefields.get(player1.getId()).remove(armedTarget);
        gd.playerGraveyards.get(player1.getId()).add(armedTarget.getCard());
        harness.passBothPriorities();

        assertThat(gd.hasFloatingEffectOnPermanent(dangerousTarget.getId(), MustBeBlockedByAllCreaturesEffect.class)).isTrue();
        assertThat(gqs.getEffectivePower(gd, dangerousTarget)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, dangerousTarget, Keyword.DOUBLE_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("A fused spell still applies Armed when Dangerous's target has left the battlefield")
    void fuseStillResolvesArmedWhenDangerousTargetLeavesBattlefield() {
        Permanent armedTarget = harness.addToBattlefieldAndReturn(player1, new KraulWarrior());
        Permanent dangerousTarget = harness.addToBattlefieldAndReturn(player2, new KraulWarrior());
        harness.setHand(player1, List.of(new ArmedDangerous()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castModalSorcery(player1, 0, FUSE, List.of(armedTarget.getId(), dangerousTarget.getId()));

        gd.playerBattlefields.get(player2.getId()).remove(dangerousTarget);
        gd.playerGraveyards.get(player2.getId()).add(dangerousTarget.getCard());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, armedTarget)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, armedTarget)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, armedTarget, Keyword.DOUBLE_STRIKE)).isTrue();
        assertThat(gd.hasFloatingEffectOnPermanent(armedTarget.getId(), MustBeBlockedByAllCreaturesEffect.class)).isFalse();
    }

    @Test
    @DisplayName("Armed can't target a creature with protection from red")
    void armedCannotTargetCreatureWithProtectionFromRed() {
        harness.addToBattlefield(player2, new KraulWarrior());
        Permanent paladin = harness.addToBattlefieldAndReturn(player2, new PaladinEnVec());
        harness.setHand(player1, List.of(new ArmedDangerous()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, ARMED, paladin.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The fused spell is red and green, so neither half can target a creature with protection from red")
    void fuseCannotTargetCreatureWithProtectionFromRed() {
        Permanent warrior = harness.addToBattlefieldAndReturn(player1, new KraulWarrior());
        Permanent paladin = harness.addToBattlefieldAndReturn(player2, new PaladinEnVec());
        harness.setHand(player1, List.of(new ArmedDangerous()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.castModalSorcery(player1, 0, FUSE,
                List.of(warrior.getId(), paladin.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.castModalSorcery(player1, 0, FUSE,
                List.of(paladin.getId(), warrior.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Neither half can target a noncreature permanent")
    void halvesCannotTargetNoncreaturePermanent() {
        harness.addToBattlefield(player1, new KraulWarrior());
        Permanent cluestone = harness.addToBattlefieldAndReturn(player1, new GruulCluestone());
        harness.setHand(player1, List.of(new ArmedDangerous()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, ARMED, cluestone.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.castSorcery(player1, 0, DANGEROUS, cluestone.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Dangerous doesn't let or make a creature without flying or reach block a flying attacker")
    void dangerousDoesNotGrantAbilityToBlock() {
        Permanent attacker = addCreatureReady(player1, new WindDrake());
        addCreatureReady(player2, new WindDrake());
        addCreatureReady(player2, new KraulWarrior());
        harness.setHand(player1, List.of(new ArmedDangerous()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castAndResolveSorcery(player1, 0, DANGEROUS, attacker.getId());

        attacker.setAttacking(true);
        prepareDeclareBlockers();
        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0), new BlockerAssignment(1, 0))))
                .isInstanceOf(IllegalStateException.class);
        assertThatCode(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Dangerous alone is only green, so it can target a creature with protection from red")
    void dangerousCanTargetCreatureWithProtectionFromRed() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new PaladinEnVec());
        harness.setHand(player1, List.of(new ArmedDangerous()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveSorcery(player1, 0, DANGEROUS, target.getId());

        assertThat(gd.hasFloatingEffectOnPermanent(target.getId(), MustBeBlockedByAllCreaturesEffect.class)).isTrue();
    }
}
