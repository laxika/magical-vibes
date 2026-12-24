package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HexgoldSlash;
import com.github.laxika.magicalvibes.cards.r.RagingGoblin;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.Keyword;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SkrelvDefectorMite.class, GrizzlyBears.class, RagingGoblin.class, HexgoldSlash.class})
class SkrelvDefectorMiteTest extends BaseCardTest {

    @Test
    @DisplayName("Skrelv deals a poison counter when it deals combat damage")
    void dealsToxicCombatDamage() {
        Permanent skrelv = addCreatureReady(player1, new SkrelvDefectorMite());
        skrelv.setAttacking(true);

        resolveCombat(player1);
        harness.passBothPriorities();

        assertThat(gd.playerPoisonCounters.getOrDefault(player2.getId(), 0)).isEqualTo(1);
    }

    @Test
    @DisplayName("Skrelv can't block")
    void cannotBlock() {
        Permanent skrelv = addCreatureReady(player1, new SkrelvDefectorMite());
        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        attacker.setAttacking(true);

        prepareDeclareBlockers(player2);

        int blockerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(skrelv);
        int attackerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(attacker);

        assertThatThrownBy(() -> gs.declareBlockers(gd, player1,
                List.of(new BlockerAssignment(blockerIndex, attackerIndex))))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Skrelv grants toxic and chosen-color evasion to another creature")
    void grantsToxicAndChosenColorEvasion() {
        addCreatureReady(player1, new SkrelvDefectorMite());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "RED");

        assertThat(gqs.hasKeyword(gd, target, Keyword.TOXIC)).isTrue();
        assertThat(harness.opponentsInstantCanTarget(target, CardColor.RED)).isFalse();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);

        Permanent blocker = addCreatureReady(player2, new RagingGoblin());
        target.setAttacking(true);
        prepareDeclareBlockers(player1);

        int blockerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(blocker);
        int attackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(target);

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(blockerIndex, attackerIndex))))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Skrelv's ability can resolve after Skrelv leaves the battlefield")
    void abilityResolvesAfterSourceLeavesBattlefield() {
        Permanent skrelv = addCreatureReady(player1, new SkrelvDefectorMite());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.handleXValueChosen(player1, 0);
        gd.playerBattlefields.get(player1.getId()).remove(skrelv);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "BLUE");

        assertThat(gqs.hasKeyword(gd, target, Keyword.TOXIC)).isTrue();
        assertThat(harness.opponentsInstantCanTarget(target, CardColor.BLUE)).isFalse();
    }

    @Test
    void printedToxicAppliesWithCombatDamageWithoutUsingTheStack() {
        Permanent skrelv = addCreatureReady(player1, new SkrelvDefectorMite());
        skrelv.setAttacking(true);
        harness.forceActivePlayer(player1);

        harness.resolveCombatDamage();

        harness.assertLife(player2, 19);
        assertThat(gd.playerPoisonCounters.getOrDefault(player2.getId(), 0)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void grantedToxicAppliesWithCombatDamageWithoutUsingTheStack() {
        addCreatureReady(player1, new SkrelvDefectorMite());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.activateAbility(player1, 0, null, target.getId());
        harness.handleXValueChosen(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "GREEN");
        harness.assertLife(player1, 20);
        target.setAttacking(true);
        harness.forceActivePlayer(player1);

        harness.resolveCombatDamage();

        harness.assertLife(player2, 18);
        assertThat(gd.playerPoisonCounters.getOrDefault(player2.getId(), 0)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void cannotTargetItself() {
        Permanent skrelv = addCreatureReady(player1, new SkrelvDefectorMite());
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, skrelv.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void cannotTargetOpponentsCreature() {
        addCreatureReady(player1, new SkrelvDefectorMite());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void activationTapsSkrelvAndCannotBeRepeatedWhileTapped() {
        Permanent skrelv = addCreatureReady(player1, new SkrelvDefectorMite());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.activateAbility(player1, 0, null, target.getId());
        harness.handleXValueChosen(player1, 0);

        assertThat(skrelv.isTapped()).isTrue();
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.passBothPriorities();
        harness.handleListChoice(player1, "WHITE");
    }

    @Test
    void abilityDoesNotChooseAColorWhenItsTargetLeavesBattlefield() {
        addCreatureReady(player1, new SkrelvDefectorMite());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.activateAbility(player1, 0, null, target.getId());
        harness.handleXValueChosen(player1, 0);
        gd.playerBattlefields.get(player1.getId()).remove(target);

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    void grantedAbilitiesExpireAtEndOfTurn() {
        addCreatureReady(player1, new SkrelvDefectorMite());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.activateAbility(player1, 0, null, target.getId());
        harness.handleXValueChosen(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "RED");

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.TOXIC)).isFalse();
        assertThat(harness.opponentsInstantCanTarget(target, CardColor.RED)).isTrue();
        target.setAttacking(true);
        harness.forceActivePlayer(player1);
        harness.resolveCombatDamage();
        assertThat(gd.playerPoisonCounters.getOrDefault(player2.getId(), 0)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void chosenColorHexproofRejectsOpponentsSpell() {
        addCreatureReady(player1, new SkrelvDefectorMite());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.activateAbility(player1, 0, null, target.getId());
        harness.handleXValueChosen(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "RED");
        harness.setHand(player2, List.of(new HexgoldSlash()));
        harness.addMana(player2, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void chosenColorHexproofAllowsControllersSpellAndDoesNotPreventDamage() {
        addCreatureReady(player1, new SkrelvDefectorMite());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.activateAbility(player1, 0, null, target.getId());
        harness.handleXValueChosen(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "RED");
        harness.setHand(player1, List.of(new HexgoldSlash()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, target.getId());

        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    void creatureOfAnotherColorCanStillBlock() {
        addCreatureReady(player1, new SkrelvDefectorMite());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.activateAbility(player1, 0, null, target.getId());
        harness.handleXValueChosen(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "RED");
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        target.setAttacking(true);
        prepareDeclareBlockers(player1);

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(player2.getId()).indexOf(blocker),
                gd.playerBattlefields.get(player1.getId()).indexOf(target)))));

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("The color choice offers exactly the five colors")
    void colorChoiceOffersTheFiveColors() {
        addCreatureReady(player1, new SkrelvDefectorMite());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.activateAbility(player1, 0, null, target.getId());
        harness.handleXValueChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactlyInAnyOrder("WHITE", "BLUE", "BLACK", "RED", "GREEN");
        harness.handleListChoice(player1, "BLACK");

        assertThat(harness.opponentsInstantCanTarget(target, CardColor.BLACK)).isFalse();
        assertThat(gd.chosenSpellColor).isNull();
    }
}
