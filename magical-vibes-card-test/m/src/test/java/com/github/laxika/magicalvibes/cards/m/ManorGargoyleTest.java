package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.b.BlasphemousAct;
import com.github.laxika.magicalvibes.cards.g.GuardDuty;
import com.github.laxika.magicalvibes.cards.w.WrathOfGod;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.TurnEvent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ManorGargoyle.class, WrathOfGod.class, BlasphemousAct.class, GuardDuty.class})
class ManorGargoyleTest extends BaseCardTest {

    @Test
    @DisplayName("Manor Gargoyle has indestructible while it has defender")
    void hasIndestructibleWithDefender() {
        Permanent gargoyle = addGargoyleReady(player1);

        assertThat(gqs.hasKeyword(gd, gargoyle, Keyword.DEFENDER)).isTrue();
        assertThat(gqs.hasKeyword(gd, gargoyle, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("Manor Gargoyle loses indestructible when it loses defender via activated ability")
    void losesIndestructibleWhenDefenderRemoved() {
        Permanent gargoyle = addGargoyleReady(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, gargoyle, Keyword.DEFENDER)).isFalse();
        assertThat(gqs.hasKeyword(gd, gargoyle, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, gargoyle, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("Manor Gargoyle regains indestructible at end of turn when defender returns")
    void regainsIndestructibleAtEndOfTurn() {
        Permanent gargoyle = addGargoyleReady(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, gargoyle, Keyword.INDESTRUCTIBLE)).isFalse();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, gargoyle, Keyword.DEFENDER)).isTrue();
        assertThat(gqs.hasKeyword(gd, gargoyle, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, gargoyle, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("Indestructible Manor Gargoyle survives Wrath of God")
    void indestructibleSurvivesWrathOfGod() {
        addGargoyleReady(player1);
        harness.addToBattlefield(player2, new ManorGargoyle());

        // Cast Wrath of God
        harness.setHand(player2, List.of(new WrathOfGod()));
        harness.addMana(player2, ManaColor.WHITE, 4);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castAndResolveSorcery(player2, 0, 0);

        // Both gargoyles should survive (both have defender → indestructible)
        harness.assertOnBattlefield(player1, "Manor Gargoyle");
        harness.assertOnBattlefield(player2, "Manor Gargoyle");
    }

    @Test
    @DisplayName("Manor Gargoyle without defender does not survive Wrath of God")
    void vulnerableWithoutDefender() {
        Permanent gargoyle = addGargoyleReady(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        // Activate ability to lose defender
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, gargoyle, Keyword.INDESTRUCTIBLE)).isFalse();

        // Cast Wrath of God
        harness.setHand(player2, List.of(new WrathOfGod()));
        harness.addMana(player2, ManaColor.WHITE, 4);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castAndResolveSorcery(player2, 0, 0);

        // Gargoyle should be destroyed
        harness.assertNotOnBattlefield(player1, "Manor Gargoyle");
        harness.assertInGraveyard(player1, "Manor Gargoyle");
    }

    @Test
    @DisplayName("Activating ability puts it on the stack")
    void activatingAbilityPutsOnStack() {
        addGargoyleReady(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.ACTIVATED_ABILITY);
        assertThat(entry.getCard().getName()).isEqualTo("Manor Gargoyle");
    }

    @Test
    @DisplayName("Resolving ability removes defender and grants flying until end of turn")
    void resolvingAbilityRemovesDefenderAndGrantsFlying() {
        Permanent gargoyle = addGargoyleReady(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gqs.hasKeyword(gd, gargoyle, Keyword.DEFENDER)).isFalse();
        assertThat(gqs.hasKeyword(gd, gargoyle, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Defender and flying reset at end of turn")
    void defenderAndFlyingResetAtEndOfTurn() {
        Permanent gargoyle = addGargoyleReady(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, gargoyle, Keyword.DEFENDER)).isTrue();
        assertThat(gqs.hasKeyword(gd, gargoyle, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("Cannot attack without activating ability (has defender)")
    void cannotAttackWithDefender() {
        addGargoyleReady(player1);
        harness.addToBattlefield(player2, new ManorGargoyle());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(0), null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid attacker index");
    }

    @Test
    @DisplayName("Can attack after activating ability (defender removed)")
    void canAttackAfterActivatingAbility() {
        Permanent gargoyle = addGargoyleReady(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addToBattlefield(player2, new ManorGargoyle());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> gs.declareAttackers(gd, player1, List.of(0), null, null));

        assertThat(gargoyle.isAttacking()).isTrue();
    }

    @Test
    @DisplayName("Activating ability does NOT tap Manor Gargoyle")
    void activatingAbilityDoesNotTap() {
        Permanent gargoyle = addGargoyleReady(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gargoyle.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Cannot activate ability without enough mana")
    void cannotActivateWithoutEnoughMana() {
        addGargoyleReady(player1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Static indestructible survives end-of-turn modifier reset")
    void staticIndestructibleSurvivesEndOfTurnReset() {
        Permanent gargoyle = addGargoyleReady(player1);

        assertThat(gqs.hasKeyword(gd, gargoyle, Keyword.INDESTRUCTIBLE)).isTrue();

        // Simulate end-of-turn cleanup
        gd.rulesEvents.occur(new TurnEvent.Cleanup(gd.activePlayerId));

        // Static keyword should still be computed
        assertThat(gqs.hasKeyword(gd, gargoyle, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    private Permanent addGargoyleReady(Player player) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new ManorGargoyle());
        perm.setSummoningSick(false);
        return perm;
    }

    @Test
    @DisplayName("A later defender grant restores conditional indestructible")
    void regainsIndestructibleWhenGuardDutyGrantsDefender() {
        Permanent gargoyle = addGargoyleReady(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new GuardDuty()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castEnchantment(player1, 0, gargoyle.getId());
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, gargoyle, Keyword.DEFENDER)).isTrue();
        assertThat(gqs.hasKeyword(gd, gargoyle, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, gargoyle, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("Lethal marked damage destroys Gargoyle when its ability removes indestructible")
    void diesWhenActivatedAfterSurvivingLethalDamage() {
        addGargoyleReady(player1);
        harness.setHand(player1, List.of(new BlasphemousAct()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 7);
        harness.castAndResolveSorcery(player1, 0, 0);
        harness.assertOnBattlefield(player1, "Manor Gargoyle");

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Manor Gargoyle");
        harness.assertInGraveyard(player1, "Manor Gargoyle");
    }

    @Test
    @DisplayName("The ability can be activated while tapped and summoning sick")
    void canActivateWhileTappedAndSummoningSick() {
        Permanent gargoyle = harness.addToBattlefieldAndReturn(player1, new ManorGargoyle());
        gargoyle.setSummoningSick(true);
        gargoyle.tap();
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gargoyle.isTapped()).isTrue();
        assertThat(gqs.hasKeyword(gd, gargoyle, Keyword.DEFENDER)).isFalse();
        assertThat(gqs.hasKeyword(gd, gargoyle, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, gargoyle, Keyword.INDESTRUCTIBLE)).isFalse();
    }
}
