package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import com.github.laxika.magicalvibes.networking.message.ValidTargetsResponse;
import com.github.laxika.magicalvibes.cards.a.ArgothianSwine;
import com.github.laxika.magicalvibes.cards.a.ArcLightning;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SerrasHymn.class, ArgothianSwine.class, ArcLightning.class})
class SerrasHymnTest extends BaseCardTest {

    @Test
    void upkeepTriggerMayAddVerseCounter() {
        Permanent hymn = addReadyHymn(player1);

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(hymn.getCounterCount(CounterType.VERSE)).isEqualTo(1);
    }

    @Test
    void upkeepTriggerCanBeDeclined() {
        Permanent hymn = addReadyHymn(player1);

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(hymn.getCounterCount(CounterType.VERSE)).isZero();
    }

    @Test
    void upkeepTriggerDoesNotHappenOnOpponentsUpkeep() {
        Permanent hymn = addReadyHymn(player1);

        advanceToUpkeep(player2);

        assertThat(hymn.getCounterCount(CounterType.VERSE)).isZero();
    }

    @Test
    void sacrificePreventsDamageDividedAmongTargets() {
        Permanent hymn = addReadyHymn(player1);
        hymn.setCounterCount(CounterType.VERSE, 3);
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new ArgothianSwine());

        harness.activateAbilityWithDamageAssignments(player1, 0, 0, null,
                Map.of(creature.getId(), 2, player2.getId(), 1));

        assertThat(harness.getGameData().playerBattlefields.get(player1.getId())).doesNotContain(hymn);
        harness.passBothPriorities();

        assertThat(gd.permanentDamagePreventionShield(creature.getId())).isEqualTo(2);
        assertThat(harness.getGameData().playerDamagePreventionShields().getOrDefault(player2.getId(), 0))
                .isEqualTo(1);
    }

    @Test
    void preventionShieldsPreventAssignedDamage() {
        Permanent hymn = addReadyHymn(player1);
        hymn.setCounterCount(CounterType.VERSE, 3);
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new ArgothianSwine());

        harness.activateAbilityWithDamageAssignments(player1, 0, 0, null,
                Map.of(creature.getId(), 2, player2.getId(), 1));
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new ArcLightning()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castSorcery(player1, 0, Map.of(creature.getId(), 2, player2.getId(), 1));
        harness.passBothPriorities();

        assertThat(harness.getGameData().playerBattlefields.get(player2.getId())).contains(creature);
        harness.assertLife(player2, 20);
    }

    @Test
    void sacrificeWithNoVerseCountersCanChooseNoTargets() {
        Permanent hymn = addReadyHymn(player1);

        harness.activateAbilityWithDamageAssignments(player1, 0, 0, null, Map.of());

        assertThat(harness.getGameData().playerBattlefields.get(player1.getId())).doesNotContain(hymn);
        harness.passBothPriorities();

        assertThat(harness.getGameData().playerDamagePreventionShields()).doesNotContainKey(player2.getId());
    }

    @Test
    @DisplayName("Can be sacrificed with verse counters choosing no targets, preventing nothing (CR 107.1c, 115.6)")
    void sacrificeWithVerseCountersCanChooseNoTargets() {
        Permanent hymn = addReadyHymn(player1);
        hymn.setCounterCount(CounterType.VERSE, 3);

        harness.activateAbilityWithDamageAssignments(player1, 0, 0, null, Map.of());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(hymn);
        assertThat(gd.playerDamagePreventionShields()).isEmpty();
    }

    @Test
    void preventionAssignmentsMustMatchVerseCounters() {
        Permanent hymn = addReadyHymn(player1);
        hymn.setCounterCount(CounterType.VERSE, 3);

        assertThatThrownBy(() -> harness.activateAbilityWithDamageAssignments(player1, 0, 0, null,
                Map.of(player2.getId(), 2)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void damageBeyondAssignedPreventionStillGetsThrough() {
        Permanent hymn = addReadyHymn(player1);
        hymn.setCounterCount(CounterType.VERSE, 1);

        harness.activateAbilityWithDamageAssignments(player1, 0, 0, null,
                Map.of(player2.getId(), 1));
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new ArcLightning()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castSorcery(player1, 0, Map.of(player2.getId(), 3));
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        assertThat(gd.playerDamagePreventionShields().getOrDefault(player2.getId(), 0)).isZero();
    }

    @Test
    void unusedPreventionExpiresAtEndOfTurn() {
        Permanent hymn = addReadyHymn(player1);
        hymn.setCounterCount(CounterType.VERSE, 3);
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new ArgothianSwine());

        harness.activateAbilityWithDamageAssignments(player1, 0, 0, null,
                Map.of(creature.getId(), 2, player2.getId(), 1));
        harness.passBothPriorities();
        assertThat(gd.permanentDamagePreventionShield(creature.getId())).isEqualTo(2);
        assertThat(gd.playerDamagePreventionShields().getOrDefault(player2.getId(), 0)).isEqualTo(1);

        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(gd.permanentDamagePreventionShield(creature.getId())).isZero();
        assertThat(gd.playerDamagePreventionShields().getOrDefault(player2.getId(), 0)).isZero();
    }

    @Test
    void eachChosenTargetMustReceivePositivePrevention() {
        Permanent hymn = addReadyHymn(player1);
        hymn.setCounterCount(CounterType.VERSE, 3);

        assertThatThrownBy(() -> harness.activateAbilityWithDamageAssignments(player1, 0, 0, null,
                Map.of(player1.getId(), 0, player2.getId(), 3)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(hymn);
    }

    @Test
    void cannotTargetAnOrdinaryEnchantment() {
        Permanent hymn = addReadyHymn(player1);
        hymn.setCounterCount(CounterType.VERSE, 1);
        Permanent otherHymn = addReadyHymn(player2);

        assertThatThrownBy(() -> harness.activateAbilityWithDamageAssignments(player1, 0, 0, null,
                Map.of(otherHymn.getId(), 1)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(hymn);
    }

    private Permanent addReadyHymn(Player owner) {
        Permanent hymn = harness.addToBattlefieldAndReturn(owner, new SerrasHymn());
        hymn.setSummoningSick(false);
        return hymn;
    }

    @Test
    @DisplayName("Activated with targets alone, it asks how much damage to prevent for each")
    void asksForThePreventionDivision() {
        Permanent hymn = addReadyHymn(player1);
        hymn.setCounterCount(CounterType.VERSE, 3);
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new ArgothianSwine());

        harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of(creature.getId(), player2.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(hymn);
        harness.handleListChoice(player1, "2");
        harness.handleListChoice(player1, "1");
        harness.passBothPriorities();

        assertThat(gd.permanentDamagePreventionShield(creature.getId())).isEqualTo(2);
        assertThat(gd.playerDamagePreventionShields().getOrDefault(player2.getId(), 0)).isEqualTo(1);
    }

    @Test
    @DisplayName("Can be activated with no target")
    void canBeActivatedWithNoTarget() {
        Permanent hymn = addReadyHymn(player1);
        hymn.setCounterCount(CounterType.VERSE, 3);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(hymn);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Offers no more targets than there are, or than its verse counters")
    void offersUpToItsVerseCountersTargets() {
        Permanent hymn = addReadyHymn(player1);
        hymn.setCounterCount(CounterType.VERSE, 3);
        ValidTargetService targets = GameTestEngineContext.get().getBean(ValidTargetService.class);

        ValidTargetsResponse offered = targets.computeValidTargetsForAbility(gd, hymn.getCard(),
                gs.getEffectiveActivatedAbilities(gd, hymn).getFirst(), player1.getId(), 0, List.of(player1.getId()), null);

        assertThat(offered.minTargets()).isZero();
        assertThat(offered.maxTargets()).isEqualTo(2);
        assertThat(offered.validPlayerIds()).containsExactly(player2.getId());

        hymn.setCounterCount(CounterType.VERSE, 1);
        assertThat(targets.computeValidTargetsForAbility(gd, hymn.getCard(),
                gs.getEffectiveActivatedAbilities(gd, hymn).getFirst(), player1.getId(), 0, List.of(), null)
                .maxTargets()).isEqualTo(1);
    }
}
