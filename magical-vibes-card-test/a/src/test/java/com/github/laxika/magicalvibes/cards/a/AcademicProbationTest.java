package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.SpellsWithChosenNameCantBeCastEffect;
import com.github.laxika.magicalvibes.cards.f.FlamescrollCelebrant;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.l.LetterOfAcceptance;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.TurnEvent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AcademicProbation.class, Forest.class, GrizzlyBears.class, LlanowarElves.class,
        Shock.class, LetterOfAcceptance.class, FlamescrollCelebrant.class})
class AcademicProbationTest extends BaseCardTest {

    @Test
    @DisplayName("Name mode prevents opponents from casting the chosen spell")
    void nameModePreventsOpponentsFromCastingChosenSpell() {
        harness.setHand(player1, List.of(new AcademicProbation()));
        harness.setHand(player2, List.of(new Shock()));
        addManaForSpell();

        harness.castModalSorcery(player1, 0, 0, List.of());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Shock");

        assertThat(lockedNames(player2))
                .contains("Shock");

        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castInstant(player2, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Name mode does not allow choosing a land name")
    void nameModeDoesNotAllowChoosingLandName() {
        harness.setHand(player1, List.of(new AcademicProbation()));
        harness.setHand(player2, List.of(new Forest(), new Shock()));
        addManaForSpell();

        harness.castModalSorcery(player1, 0, 0, List.of());
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handleListChoice(player1, "Forest"))
                .isInstanceOf(IllegalArgumentException.class);
        harness.handleListChoice(player1, "Shock");
    }

    @Test
    @DisplayName("Permanent mode locks attacking and activated abilities until the caster's next turn")
    void permanentModeLocksTargetUntilNextTurn() {
        Permanent target = addCreatureReady(player2, new LlanowarElves());
        harness.setHand(player1, List.of(new AcademicProbation()));
        addManaForSpell();

        harness.castModalSorcery(player1, 0, 1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.tapPermanent(player2, indexOf(player2, target)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be activated");
        assertThatThrownBy(() -> declareAttack(target))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid attacker index");

        gd.rulesEvents.occur(new TurnEvent.Began(player1.getId()));

        assertThatCode(() -> declareAttack(target)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Permanent mode prevents the target from blocking")
    void permanentModePreventsBlocking() {
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AcademicProbation()));
        addManaForSpell();

        harness.castModalSorcery(player1, 0, 1, List.of(blocker.getId()));
        harness.passBothPriorities();

        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        attacker.setAttacking(true);
        prepareDeclareBlockers(player1);

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(indexOf(player2, blocker), indexOf(player1, attacker)))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't block");
    }

    @Test
    @DisplayName("Permanent mode cannot target a land")
    void permanentModeCannotTargetLand() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setHand(player1, List.of(new AcademicProbation()));
        addManaForSpell();

        assertThatThrownBy(() -> harness.castModalSorcery(player1, 0, 1, List.of(land.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Name mode allows a nonland card name absent from the game")
    void nameModeAllowsNameAbsentFromGame() {
        harness.setLibrary(player1, List.of());
        harness.setLibrary(player2, List.of());
        harness.setHand(player2, List.of());
        harness.setHand(player1, List.of(new AcademicProbation()));
        addManaForSpell();

        harness.castModalSorcery(player1, 0, 0, List.of());
        harness.passBothPriorities();

        assertThatCode(() -> harness.handleListChoice(player1, "Shock"))
                .doesNotThrowAnyException();

        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        assertThatThrownBy(() -> harness.castInstant(player2, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The caster may cast the chosen name and the opponent may cast it next turn")
    void nameModeDoesNotRestrictCasterAndExpiresNextTurn() {
        harness.setHand(player1, List.of(new AcademicProbation(), new Shock()));
        harness.setHand(player2, List.of(new Shock()));
        addManaForSpell();
        harness.castModalSorcery(player1, 0, 0, List.of());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Shock");

        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.assertLife(player2, 18);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.RED, 1);
        assertThatThrownBy(() -> harness.castInstant(player2, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.passUntil(player1, TurnStep.UPKEEP);
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, player1.getId());
        harness.passBothPriorities();
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Permanent mode locks a noncreature artifact, including its mana ability")
    void permanentModeLocksNoncreatureArtifactAbilities() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new LetterOfAcceptance());
        harness.setHand(player1, List.of(new AcademicProbation()));
        addManaForSpell();
        harness.castModalSorcery(player1, 0, 1, List.of(artifact.getId()));
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        assertThatThrownBy(() -> harness.activateAbility(player1, indexOf(player1, artifact), 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be activated");
        assertThatThrownBy(() -> harness.activateAbility(player1, indexOf(player1, artifact), 1, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can't be activated");
        assertThat(artifact.isTapped()).isFalse();
        harness.assertOnBattlefield(player1, "Letter of Acceptance");

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.UPKEEP);
        harness.setLibrary(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, indexOf(player1, artifact), 1, null, null);
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Letter of Acceptance");
        assertThat(gd.playerHands.get(player1.getId())).anyMatch(card -> card instanceof Shock);
    }

    @Test
    @DisplayName("A noncreature target that later becomes a creature still can't attack or block")
    void permanentModeLocksTargetThatLaterBecomesCreature() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new LetterOfAcceptance());
        harness.setHand(player1, List.of(new AcademicProbation()));
        addManaForSpell();
        harness.castModalSorcery(player1, 0, 1, List.of(artifact.getId()));
        harness.passBothPriorities();

        animateUntilEndOfTurn(artifact);
        assertThat(gqs.isCreature(gd, artifact)).isTrue();

        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        attacker.setAttacking(true);
        prepareDeclareBlockers(player1);
        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(indexOf(player2, artifact), indexOf(player1, attacker)))))
                .isInstanceOf(IllegalStateException.class);
        attacker.setAttacking(false);

        assertThatThrownBy(() -> declareAttack(artifact))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid attacker index");
    }

    @Test
    @CardUsed({AcademicProbation.class, FlamescrollCelebrant.class})
    @DisplayName("Naming one face of a modal double-faced card leaves its other face castable")
    void nameModeRestrictsOnlyTheNamedFace() {
        harness.setHand(player1, List.of(new AcademicProbation()));
        harness.setHand(player2, List.of(new FlamescrollCelebrant()));
        addManaForSpell();
        harness.castModalSorcery(player1, 0, 0, List.of());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Flamescroll Celebrant");

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.RED, 2);
        assertThatThrownBy(() -> harness.castCreature(player2, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player2, "Flamescroll Celebrant");

        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.castModalInstant(player2, 0, 1, List.of());
        harness.passBothPriorities();
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(card -> card instanceof FlamescrollCelebrant);
    }

    private void addManaForSpell() {
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
    }

    private int indexOf(com.github.laxika.magicalvibes.model.Player player, Permanent permanent) {
        return gd.playerBattlefields.get(player.getId()).indexOf(permanent);
    }

    private void declareAttack(Permanent creature) {
        creature.setSummoningSick(false);
        declareAttackers(player2, List.of(indexOf(player2, creature)));
    }

    private List<String> lockedNames(com.github.laxika.magicalvibes.model.Player opponent) {
        return gd.floatingEffectsOfTypes(SpellsWithChosenNameCantBeCastEffect.class).stream()
                .filter(fe -> !opponent.getId().equals(fe.you()))
                .map(fe -> ((SpellsWithChosenNameCantBeCastEffect) fe.effect()).name())
                .toList();
    }
}
