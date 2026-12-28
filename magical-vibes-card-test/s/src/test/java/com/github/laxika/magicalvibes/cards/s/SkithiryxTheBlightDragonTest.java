package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SkithiryxTheBlightDragon.class, SteelHellkite.class})
class SkithiryxTheBlightDragonTest extends BaseCardTest {

    @Test
    @DisplayName("Casting Skithiryx puts it on the stack")
    void castingPutsItOnStack() {
        harness.setHand(player1, List.of(new SkithiryxTheBlightDragon()));
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
        assertThat(gd.stack.getFirst().getCard()).isInstanceOf(SkithiryxTheBlightDragon.class);
    }

    @Test
    @DisplayName("Resolving Skithiryx puts it on the battlefield")
    void resolvingPutsItOnBattlefield() {
        harness.setHand(player1, List.of(new SkithiryxTheBlightDragon()));
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Skithiryx, the Blight Dragon");
    }

    @Test
    @DisplayName("Activating haste ability puts it on the stack")
    void hasteAbilityPutsOnStack() {
        harness.addToBattlefield(player1, new SkithiryxTheBlightDragon());
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.ACTIVATED_ABILITY);
    }

    @Test
    @DisplayName("Resolving haste ability grants haste until end of turn")
    void hasteAbilityGrantsHaste() {
        harness.addToBattlefield(player1, new SkithiryxTheBlightDragon());
        harness.addMana(player1, ManaColor.BLACK, 1);

        Permanent skithiryx = findPermanent(player1, "Skithiryx, the Blight Dragon");

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, skithiryx, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Haste ability can be activated with summoning sickness (no tap cost)")
    void hasteAbilityWorksWithSummoningSickness() {
        harness.addToBattlefield(player1, new SkithiryxTheBlightDragon());
        harness.addMana(player1, ManaColor.BLACK, 1);

        Permanent skithiryx = findPermanent(player1, "Skithiryx, the Blight Dragon");
        assertThat(skithiryx.isSummoningSick()).isTrue();

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, skithiryx, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Cannot activate haste ability without enough mana")
    void cannotActivateHasteWithoutMana() {
        harness.addToBattlefield(player1, new SkithiryxTheBlightDragon());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Haste ability consumes {B} mana")
    void hasteAbilityConsumesMana() {
        harness.addToBattlefield(player1, new SkithiryxTheBlightDragon());
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
    }

    @Test
    @DisplayName("Activating regenerate ability puts it on the stack")
    void regenerateAbilityPutsOnStack() {
        harness.addToBattlefield(player1, new SkithiryxTheBlightDragon());
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.ACTIVATED_ABILITY);
    }

    @Test
    @DisplayName("Resolving regenerate ability grants a regeneration shield")
    void regenerateAbilityGrantsShield() {
        harness.addToBattlefield(player1, new SkithiryxTheBlightDragon());
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        Permanent skithiryx = findPermanent(player1, "Skithiryx, the Blight Dragon");
        assertThat(gd.regenerationShieldCount(skithiryx.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Regenerate ability can be activated with summoning sickness (no tap cost)")
    void regenerateAbilityWorksWithSummoningSickness() {
        harness.addToBattlefield(player1, new SkithiryxTheBlightDragon());
        harness.addMana(player1, ManaColor.BLACK, 2);

        Permanent skithiryx = findPermanent(player1, "Skithiryx, the Blight Dragon");
        assertThat(skithiryx.isSummoningSick()).isTrue();

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(skithiryx.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot activate regenerate ability without enough mana")
    void cannotActivateRegenerateWithoutMana() {
        harness.addToBattlefield(player1, new SkithiryxTheBlightDragon());
        harness.addMana(player1, ManaColor.BLACK, 1); // Need {B}{B}, only have {B}

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Regenerate ability consumes {B}{B} mana")
    void regenerateAbilityConsumesMana() {
        harness.addToBattlefield(player1, new SkithiryxTheBlightDragon());
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
    }

    @Test
    @DisplayName("Regeneration shield saves Skithiryx from lethal regular combat damage")
    void regenerationSavesFromLethalCombatDamage() {
        Permanent skithiryx = addCreatureReady(player1, new SkithiryxTheBlightDragon());
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        skithiryx.setBlocking(true);

        // Use a non-infect creature so damage is regular (not -1/-1 counters)
        Permanent attacker = addCreatureReady(player2, new SteelHellkite());
        attacker.setAttacking(true);
        blockAttackerAt(skithiryx, 0);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();

        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Skithiryx, the Blight Dragon");
        assertThat(gd.regenerationShieldCount(skithiryx.getId())).isZero();
        assertThat(skithiryx.isTapped()).isTrue();
        assertThat(skithiryx.isBlocking()).isFalse();
        assertThat(skithiryx.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Skithiryx dies to infect damage even with regeneration shield (0 toughness from counters)")
    void diesFromInfectDespiteRegenerationShield() {
        // Infect deals -1/-1 counters which persist after regeneration
        Permanent skithiryx = addCreatureReady(player1, new SkithiryxTheBlightDragon());
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        skithiryx.setBlocking(true);

        // Another infect creature with 4+ power
        Permanent attacker = addCreatureReady(player2, new SkithiryxTheBlightDragon());
        attacker.setAttacking(true);
        blockAttackerAt(skithiryx, 0);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();

        harness.passBothPriorities();

        // Skithiryx should die because -1/-1 counters make it 0/0 and regeneration
        // can't save from 0 toughness (counters persist after regeneration)
        harness.assertNotOnBattlefield(player1, "Skithiryx, the Blight Dragon");
    }

    @Test
    @DisplayName("Skithiryx deals poison counters to defending player when unblocked")
    void dealsPoison() {
        Permanent skithiryx = addCreatureReady(player1, new SkithiryxTheBlightDragon());
        skithiryx.setAttacking(true);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();

        harness.passBothPriorities();

        assertThat(gd.playerPoisonCounters.get(player2.getId())).isEqualTo(4);
        // Infect does not deal regular damage to players
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Skithiryx deals -1/-1 counters to blocking creature")
    void dealsMinusCountersToBlocker() {
        Permanent skithiryx = addCreatureReady(player1, new SkithiryxTheBlightDragon());
        skithiryx.setAttacking(true);

        // Block with a 5/5 so it survives
        Permanent blocker = addCreatureReady(player2, new SteelHellkite());
        blocker.setBlocking(true);
        blockAttackerAt(blocker, 0);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();

        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Steel Hellkite");
        assertThat(blocker.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(4);
        assertThat(blocker.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Resolved haste lets a summoning-sick Skithiryx attack")
    void hasteAllowsAttackingImmediately() {
        Permanent skithiryx = harness.addToBattlefieldAndReturn(player1, new SkithiryxTheBlightDragon());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.beginAttackerDeclarationInput();
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> gs.declareAttackers(gd, player1, List.of(0), null, null));

        assertThat(skithiryx.isAttacking()).isTrue();
        assertThat(skithiryx.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Haste and unused regeneration shields expire at cleanup")
    void temporaryAbilitiesExpireAtCleanup() {
        Permanent skithiryx = harness.addToBattlefieldAndReturn(player1, new SkithiryxTheBlightDragon());
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, skithiryx, Keyword.HASTE)).isTrue();
        assertThat(gd.regenerationShieldCount(skithiryx.getId())).isEqualTo(1);
        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(gqs.hasKeyword(gd, skithiryx, Keyword.HASTE)).isFalse();
        assertThat(gd.regenerationShieldCount(skithiryx.getId())).isZero();
    }

}
