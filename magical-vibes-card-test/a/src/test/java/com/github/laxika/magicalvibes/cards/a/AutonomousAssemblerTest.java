package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FirdochCore;
import com.github.laxika.magicalvibes.cards.m.MachineOverMatter;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AutonomousAssembler.class, AeronautCavalry.class, FirdochCore.class, MachineOverMatter.class})
class AutonomousAssemblerTest extends BaseCardTest {

    @Test
    @DisplayName("Can put a +1/+1 counter on a noncreature Assembly-Worker")
    void putsCounterOnNoncreatureAssemblyWorker() {
        addCreatureReady(player1, new AutonomousAssembler());
        Permanent core = harness.addToBattlefieldAndReturn(player1, new FirdochCore());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, core.getId());
        harness.passBothPriorities();

        assertThat(core.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Can't activate the ability while summoning sick")
    void activatedAbilityCannotBeUsedWhileSummoningSick() {
        harness.castFromHand(player1, new AutonomousAssembler(), "{5}");
        harness.passBothPriorities();
        Permanent assembler = findPermanent(player1, "Autonomous Assembler");
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, assembler.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(assembler.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The counter is still put on the target after the source leaves the battlefield")
    void abilityResolvesAfterSourceLeaves() {
        Permanent source = addCreatureReady(player1, new AutonomousAssembler());
        Permanent target = addCreatureReady(player1, new AutonomousAssembler());
        harness.setHand(player1, List.of(new MachineOverMatter()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, 0, null, target.getId());
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player1, 0, source.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(target);
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("A prototyped permanent resumes its normal characteristics in its owner's hand")
    void prototypedPermanentResumesNormalCharacteristicsInHand() {
        harness.setHand(player1, List.of(new AutonomousAssembler(), new MachineOverMatter()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreatureWithAlternateCost(player1, 0, List.of());
        harness.passBothPriorities();
        Permanent assembler = findPermanent(player1, "Autonomous Assembler");
        assertThat(assembler.getCard().getManaValue()).isEqualTo(2);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player1, 0, assembler.getId());

        Card returned = gd.playerHands.get(player1.getId()).getFirst();
        assertThat(returned.getName()).isEqualTo("Autonomous Assembler");
        assertThat(returned.getManaValue()).isEqualTo(5);
        assertThat(returned.getPower()).isEqualTo(4);
        assertThat(returned.getToughness()).isEqualTo(5);
        assertThat(returned.getColors()).isEmpty();
    }

    @Test
    @DisplayName("Cast normally, it is a colorless 4/5")
    void normalCastUsesPrintedSizeAndColor() {
        harness.castFromHand(player1, new AutonomousAssembler(), "{5}");
        harness.passBothPriorities();

        Permanent assembler = findPermanent(player1, "Autonomous Assembler");
        assertThat(gqs.getEffectivePower(gd, assembler)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, assembler)).isEqualTo(5);
        assertThat(gqs.getEffectiveColors(gd, assembler)).isEmpty();
    }

    @Test
    @DisplayName("Cast prototyped, it is a white 2/2")
    void prototypeCastUsesAlternateSizeAndColor() {
        harness.setHand(player1, List.of(new AutonomousAssembler()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreatureWithAlternateCost(player1, 0, List.of());
        harness.passBothPriorities();

        Permanent assembler = findPermanent(player1, "Autonomous Assembler");
        assertThat(gqs.getEffectivePower(gd, assembler)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, assembler)).isEqualTo(2);
        assertThat(gqs.getEffectiveColors(gd, assembler)).containsExactly(CardColor.WHITE);
    }

    @Test
    @DisplayName("Can tap to put a +1/+1 counter on itself")
    void activatedAbilityPutsCounterOnControlledAssemblyWorker() {
        Permanent assembler = addCreatureReady(player1, new AutonomousAssembler());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, assembler.getId());
        harness.passBothPriorities();

        assertThat(assembler.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(1);
        assertThat(assembler.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Can't target an opponent's Assembly-Worker")
    void activatedAbilityCannotTargetOpponentAssemblyWorker() {
        Permanent assembler = addCreatureReady(player1, new AutonomousAssembler());
        Permanent opponentAssembler = addCreatureReady(player2, new AutonomousAssembler());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, opponentAssembler.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(assembler.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Can put the counter on another Assembly-Worker you control")
    void activatedAbilityCanTargetAnotherControlledAssemblyWorker() {
        Permanent assembler = addCreatureReady(player1, new AutonomousAssembler());
        Permanent target = addCreatureReady(player1, new AutonomousAssembler());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(assembler.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(target.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Can't target a creature that isn't an Assembly-Worker")
    void activatedAbilityCannotTargetCreatureWithoutAssemblyWorkerSubtype() {
        Permanent assembler = addCreatureReady(player1, new AutonomousAssembler());
        Permanent target = addCreatureReady(player1, new AeronautCavalry());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(assembler.isTapped()).isFalse();
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Can't activate the ability without paying {1}")
    void activatedAbilityRequiresMana() {
        Permanent assembler = addCreatureReady(player1, new AutonomousAssembler());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, assembler.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(assembler.isTapped()).isFalse();
        assertThat(assembler.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Cast prototyped, it keeps its activated ability")
    void prototypeKeepsActivatedAbility() {
        harness.setHand(player1, List.of(new AutonomousAssembler()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreatureWithAlternateCost(player1, 0, List.of());
        harness.passBothPriorities();
        Permanent assembler = findPermanent(player1, "Autonomous Assembler");
        assembler.setSummoningSick(false);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, assembler.getId());
        harness.passBothPriorities();

        assertThat(assembler.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, assembler)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, assembler)).isEqualTo(3);
    }

    @Test
    @DisplayName("Attacking doesn't cause it to tap")
    void vigilanceAllowsAttackingWithoutTapping() {
        Permanent assembler = addCreatureReady(player1, new AutonomousAssembler());

        declareAttackersAndPrepareBlockers(player1, List.of(0));

        assertThat(assembler.isTapped()).isFalse();
        assertThat(assembler.isAttacking()).isTrue();
    }
}
