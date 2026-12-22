package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BlackManaBattery;
import com.github.laxika.magicalvibes.cards.b.Boomerang;
import com.github.laxika.magicalvibes.cards.c.CarrionAnts;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AyeshaTanaka.class, ArenaOfTheAncients.class, BlackManaBattery.class, Boomerang.class, CarrionAnts.class})
class AyeshaTanakaTest extends BaseCardTest {

    @Test
    @DisplayName("Counters an artifact's activated ability when its controller cannot pay {W}")
    void countersArtifactAbilityWhenControllerCannotPay() {
        Permanent ayesha = addReadyAyesha();
        Permanent battery = addReadyBattery();
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.forceActivePlayer(player2);
        harness.activateAbility(player2, 0, 0, null, null);
        harness.passPriority(player2);

        harness.activateAbility(player1, 0, null, battery.getCard().getId());
        harness.passBothPriorities();

        // Black Mana Battery is a mana source, so its controller is asked; they decline.
        harness.handleMayAbilityChosen(player2, false);
        assertThat(battery.getCounterCount(CounterType.CHARGE)).isZero();
        assertThat(gd.stack).isEmpty();
        assertThat(ayesha.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The artifact ability resolves when its controller pays {W}")
    void artifactAbilityResolvesWhenControllerPaysWhite() {
        addReadyAyesha();
        Permanent battery = addReadyBattery();
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.addMana(player2, ManaColor.WHITE, 1);

        harness.forceActivePlayer(player2);
        harness.activateAbility(player2, 0, 0, null, null);
        harness.passPriority(player2);
        harness.activateAbility(player1, 0, null, battery.getCard().getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.WHITE)).isZero();
        harness.passBothPriorities();
        assertThat(battery.getCounterCount(CounterType.CHARGE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot target an activated ability from a nonartifact source")
    void cannotTargetNonartifactAbility() {
        Permanent ayesha = addReadyAyesha();
        Permanent carrionAnts = addCreatureReady(player2, new CarrionAnts());
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.forceActivePlayer(player2);
        harness.activateAbility(player2, 0, null, null);
        harness.passPriority(player2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, carrionAnts.getCard().getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(ayesha.isTapped()).isFalse();
        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot target an artifact mana ability")
    void cannotTargetArtifactManaAbility() {
        Permanent ayesha = addReadyAyesha();
        Permanent battery = addReadyBattery();

        harness.forceActivePlayer(player2);
        harness.activateAbility(player2, 0, 1, null, null);
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
        harness.passPriority(player2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, battery.getCard().getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(ayesha.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Mana of another color can't pay {W}, so the ability is countered")
    void otherColorsCannotPayWhite() {
        addReadyAyesha();
        Permanent battery = addReadyBattery();
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.forceActivePlayer(player2);
        harness.activateAbility(player2, 0, 0, null, null);
        harness.passPriority(player2);
        harness.activateAbility(player1, 0, null, battery.getCard().getId());
        harness.passBothPriorities();
        // Black Mana Battery is a mana source, so its controller is asked even though they have no white mana.
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.stack).isEmpty();
        assertThat(battery.getCounterCount(CounterType.CHARGE)).isZero();
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Can target its controller's own artifact ability, and that player is asked to pay {W}")
    void canCounterOwnArtifactAbility() {
        addReadyAyesha();
        Permanent battery = addCreatureReady(player1, new BlackManaBattery());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.forceActivePlayer(player1);
        harness.activateAbility(player1, 1, 0, null, null);
        harness.activateAbility(player1, 0, null, battery.getCard().getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.stack).isEmpty();
        assertThat(battery.getCounterCount(CounterType.CHARGE)).isZero();
        assertThat(battery.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot target a triggered ability from an artifact source")
    void cannotTargetArtifactTriggeredAbility() {
        Permanent ayesha = addReadyAyesha();
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new ArenaOfTheAncients()));
        harness.addMana(player2, ManaColor.COLORLESS, 3);
        harness.castArtifact(player2, 0);
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(1);
        UUID abilityId = gd.stack.getFirst().getTargetableId();
        harness.passPriority(player2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, abilityId))
                .isInstanceOf(IllegalStateException.class);
        assertThat(ayesha.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Still counters the ability when its artifact source leaves the battlefield in response")
    void countersAbilityAfterSourceLeaves() {
        addReadyAyesha();
        Permanent battery = addReadyBattery();
        harness.setHand(player2, List.of(new Boomerang()));
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.forceActivePlayer(player2);
        harness.activateAbility(player2, 0, 0, null, null);
        UUID abilityId = gd.stack.getFirst().getTargetableId();
        harness.passPriority(player2);
        harness.activateAbility(player1, 0, null, abilityId);
        harness.passPriority(player1);
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player2, 0, battery.getId());
        harness.assertInHand(player2, "Black Mana Battery");
        assertThat(gd.stack).hasSize(2);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player2, "Black Mana Battery");
    }

    @Test
    @DisplayName("Declining to pay {W} counters the ability without spending mana or refunding its costs")
    void countersArtifactAbilityWhenControllerDeclinesPayment() {
        addReadyAyesha();
        Permanent battery = addReadyBattery();
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.addMana(player2, ManaColor.WHITE, 1);

        harness.forceActivePlayer(player2);
        harness.activateAbility(player2, 0, 0, null, null);
        harness.passPriority(player2);
        harness.activateAbility(player1, 0, null, battery.getCard().getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        assertThat(battery.getCounterCount(CounterType.CHARGE)).isZero();
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.WHITE)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(battery);
        assertThat(battery.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Blocking one member of Ayesha's band blocks the entire band")
    void blockingOneMemberBlocksAyeshasEntireBand() {
        Permanent ayesha = addReadyAyesha();
        Permanent ants = addCreatureReady(player1, new CarrionAnts());
        Permanent blocker = addCreatureReady(player2, new CarrionAnts());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        harness.inMutationScope(() -> harness.getCombatAttackService()
                .declareAttackers(gd, player1, List.of(0, 1), null, List.of(List.of(0, 1))));

        assertThat(ayesha.getBandId()).isNotNull().isEqualTo(ants.getBandId());
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1)));

        assertThat(blocker.getBlockingTargetIds()).contains(ayesha.getId(), ants.getId());
    }

    private Permanent addReadyAyesha() {
        return addCreatureReady(player1, new AyeshaTanaka());
    }

    private Permanent addReadyBattery() {
        return addCreatureReady(player2, new BlackManaBattery());
    }
}
