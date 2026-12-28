package com.github.laxika.magicalvibes.service.combat.block;

import com.github.laxika.magicalvibes.model.effect.CantBeBlockedEffect;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;

import com.github.laxika.magicalvibes.cards.a.AwesomePresence;
import com.github.laxika.magicalvibes.cards.d.DreamProwler;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.h.Hipparion;
import com.github.laxika.magicalvibes.cards.j.JackalFamiliar;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.p.PalaceGuard;
import com.github.laxika.magicalvibes.cards.s.ScatheZombies;
import com.github.laxika.magicalvibes.cards.s.ScrapdiverSerpent;
import com.github.laxika.magicalvibes.cards.o.Okk;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedIfAbleEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachCombatEffect;
import com.github.laxika.magicalvibes.model.effect.RequirePaymentToBlockEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.combat.CombatResult;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Spec for {@link CombatBlockService}, the declare-blockers step itself: which creatures and
 * attackers the defender is offered, what the step returns when no block is possible, and the
 * declaration-time validation that no single card's legality can express — index bounds, how many
 * times one blocker may be used, and the summed additional cost of a whole declaration.
 *
 * <p>Per-pair evasion legality is not retested here; that is {@link BlockLegalityContextTest}'s
 * spec. Cards appear only as the cheapest way to reach a rule.
 */
class CombatBlockServiceTest extends BaseCardTest {

    @Test
    @com.github.laxika.magicalvibes.testutil.CardUsed({
            com.github.laxika.magicalvibes.cards.j.JabarisBanner.class, GrizzlyBears.class, HillGiant.class})
    @DisplayName("Two separately granted flanking instances each give the blocker -1/-1")
    void separateFlankingGrantsEachReduceTheBlocker() {
        harness.addToBattlefield(player1, new com.github.laxika.magicalvibes.cards.j.JabarisBanner());
        harness.addToBattlefield(player1, new com.github.laxika.magicalvibes.cards.j.JabarisBanner());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent blocker = addCreatureReady(player2, new HillGiant());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, 0, null, attacker.getId());
        harness.passBothPriorities();
        harness.activateAbility(player1, 1, 0, null, attacker.getId());
        harness.passBothPriorities();
        attacker.setAttacking(true);
        enterDeclareBlockers();

        gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(defenderIndex(blocker), attackerIndex(attacker))));
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, blocker)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, blocker)).isEqualTo(1);
    }

    @Test
    @CardUsed({GrizzlyBears.class, Okk.class})
    void greaterPowerRestrictionEndsWithPrintedAbilities() {
        Permanent attacker = attacking(player1, new GrizzlyBears());
        Permanent okk = addCreatureReady(player2, new Okk());
        PermanentGrants.loseAllAbilitiesUntilEndOfTurn(gd, okk);
        enterDeclareBlockers();

        gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(defenderIndex(okk), attackerIndex(attacker))));

        assertThat(okk.getBlockingTargetIds()).containsExactly(attacker.getId());
    }

    private CombatBlockService service() {
        return GameTestEngineContext.get().getBean(CombatBlockService.class);
    }

    private Permanent attacking(Player player, Card card) {
        Permanent perm = addCreatureReady(player, card);
        perm.setAttacking(true);
        return perm;
    }

    /** Puts the game in the state {@code declareBlockers} expects: player1 attacking, player2 to block. */
    private void enterDeclareBlockers() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();
    }

    private int defenderIndex(Permanent permanent) {
        return gd.playerBattlefields.get(player2.getId()).indexOf(permanent);
    }

    private int attackerIndex(Permanent permanent) {
        return gd.playerBattlefields.get(player1.getId()).indexOf(permanent);
    }

    @Nested
    @DisplayName("Blockers offered to the defender")
    class BlockableCreatures {

        @Test
        @DisplayName("Only untapped creatures are offered")
        void onlyUntappedCreaturesAreOffered() {
            Permanent ready = addCreatureReady(player2, new GrizzlyBears());
            Permanent tapped = addCreatureReady(player2, new ScatheZombies());
            tapped.tap();
            harness.addToBattlefield(player2, new Forest());

            assertThat(service().getBlockableCreatureIndices(gd, player2.getId()))
                    .containsExactly(defenderIndex(ready));
        }

        @Test
        @DisplayName("CR 509.1a: a lone \"can't block alone\" creature leaves no legal blockers")
        void loneCantBlockAloneCreatureIsNotOffered() {
            Permanent familiar = addCreatureReady(player2, new JackalFamiliar());

            assertThat(service().getBlockableCreatureIndices(gd, player2.getId())).isEmpty();

            Permanent ally = addCreatureReady(player2, new GrizzlyBears());
            assertThat(service().getBlockableCreatureIndices(gd, player2.getId()))
                    .containsExactly(defenderIndex(familiar), defenderIndex(ally));
        }
    }

    @Nested
    @DisplayName("Attackers the defender may be asked to block")
    class BlockableAttackers {

        @Test
        @DisplayName("Non-attacking creatures and unblockable attackers are filtered out")
        void unblockableAttackersAreFilteredOut() {
            Permanent blockable = attacking(player1, new GrizzlyBears());
            Permanent unblockable = attacking(player1, new ScatheZombies());
            gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                    new CantBeBlockedEffect(), unblockable.getId(), Duration.UNTIL_END_OF_TURN));
            addCreatureReady(player1, new HillGiant());
            addCreatureReady(player2, new GrizzlyBears());

            assertThat(service().getBlockableAttackerIndices(gd, player1.getId(), player2.getId()))
                    .containsExactly(attackerIndex(blockable));
        }

        @Test
        @DisplayName("An attacker unblockable because of the defender's board is filtered out")
        void defenderConditionUnblockableAttackerIsFilteredOut() {
            Permanent serpent = attacking(player1, new ScrapdiverSerpent());
            addCreatureReady(player2, new GrizzlyBears());

            assertThat(service().getBlockableAttackerIndices(gd, player1.getId(), player2.getId()))
                    .containsExactly(attackerIndex(serpent));

            // Scrapdiver Serpent can't be blocked while the defending player controls an artifact.
            addCreatureReady(player2, new Ornithopter());
            assertThat(service().getBlockableAttackerIndices(gd, player1.getId(), player2.getId()))
                    .isEmpty();
        }

        @Test
        @CardUsed({DreamProwler.class, GrizzlyBears.class})
        @DisplayName("An attacker unblockable while attacking alone becomes blockable once joined")
        void attackingAloneUnblockableAttackerBecomesBlockableWhenJoined() {
            Permanent prowler = attacking(player1, new DreamProwler());
            addCreatureReady(player2, new GrizzlyBears());

            assertThat(service().getBlockableAttackerIndices(gd, player1.getId(), player2.getId()))
                    .isEmpty();

            Permanent friend = attacking(player1, new GrizzlyBears());
            assertThat(service().getBlockableAttackerIndices(gd, player1.getId(), player2.getId()))
                    .containsExactly(attackerIndex(prowler), attackerIndex(friend));
        }
    }

    @Nested
    @DisplayName("Declare-blockers step")
    class DeclareBlockersStep {

        @Test
        void noLegalPairSkipsBlockerInputEvenWhenBothSidesHaveCreatures() {
            attacking(player1, new Ornithopter());
            addCreatureReady(player2, new GrizzlyBears());
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.DECLARE_BLOCKERS);

            assertThat(handleStep()).isEqualTo(CombatResult.AUTO_PASS_ONLY);
            assertThat(gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class)).isNull();
        }

        private CombatResult handleStep() {
            CombatResult[] result = new CombatResult[1];
            harness.inMutationScope(() -> result[0] = service().handleDeclareBlockersStep(gd));
            return result[0];
        }

        @Test
        @DisplayName("With no possible block the step auto-passes without asking the defender")
        void noPossibleBlockAutoPasses() {
            attacking(player1, new GrizzlyBears());
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.DECLARE_BLOCKERS);

            assertThat(handleStep()).isEqualTo(CombatResult.AUTO_PASS_ONLY);
            assertThat(gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class)).isNull();
        }

        @Test
        @DisplayName("With a possible block the defender is asked, and the legal pairs are captured")
        void possibleBlockOpensTheDeclarationWithLegalPairs() {
            Permanent attacker = attacking(player1, new GrizzlyBears());
            Permanent unblockable = attacking(player1, new ScatheZombies());
            gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                    new CantBeBlockedEffect(), unblockable.getId(), Duration.UNTIL_END_OF_TURN));
            Permanent blocker = addCreatureReady(player2, new HillGiant());
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.DECLARE_BLOCKERS);

            assertThat(handleStep()).isEqualTo(CombatResult.DONE);

            PendingInteraction.BlockerDeclaration declaration =
                    gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class);
            assertThat(declaration).isNotNull();
            assertThat(declaration.defenderId()).isEqualTo(player2.getId());
            assertThat(declaration.blockerIndices()).containsExactly(defenderIndex(blocker));
            assertThat(declaration.attackerIndices()).containsExactly(attackerIndex(attacker));
            assertThat(declaration.legalBlockPairs())
                    .containsOnlyKeys(defenderIndex(blocker));
            assertThat(declaration.legalBlockPairs().get(defenderIndex(blocker)))
                    .containsExactly(attackerIndex(attacker));
        }
    }

    @Nested
    @DisplayName("Declaration validation")
    class DeclarationValidation {

        @Test
        @DisplayName("Declaring outside the blocker-declaration interaction is rejected")
        void declaringWithoutAPendingDeclarationIsRejected() {
            attacking(player1, new GrizzlyBears());
            addCreatureReady(player2, new GrizzlyBears());
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.DECLARE_BLOCKERS);
            harness.clearPriorityPassed();

            assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not awaiting blocker declaration");
        }

        @Test
        @DisplayName("Only the defending player may declare blockers")
        void attackingPlayerMayNotDeclareBlockers() {
            attacking(player1, new GrizzlyBears());
            addCreatureReady(player2, new GrizzlyBears());
            enterDeclareBlockers();

            assertThatThrownBy(() -> gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0))))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not your turn to choose");
        }

        @Test
        @DisplayName("A creature that can't block at all is rejected as a blocker index")
        void ineligibleBlockerIndexIsRejected() {
            Permanent attacker = attacking(player1, new GrizzlyBears());
            Permanent tapped = addCreatureReady(player2, new GrizzlyBears());
            tapped.tap();
            enterDeclareBlockers();

            assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                    List.of(new BlockerAssignment(defenderIndex(tapped), attackerIndex(attacker)))))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Invalid blocker index");
        }

        @Test
        @DisplayName("An out-of-range or non-attacking attacker index is rejected")
        void invalidAttackerIndexIsRejected() {
            attacking(player1, new GrizzlyBears());
            Permanent idle = addCreatureReady(player1, new HillGiant());
            Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
            enterDeclareBlockers();

            int blockerIdx = defenderIndex(blocker);
            assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                    List.of(new BlockerAssignment(blockerIdx, 99))))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Invalid attacker index");

            harness.beginBlockerDeclarationInput();
            assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                    List.of(new BlockerAssignment(blockerIdx, attackerIndex(idle)))))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Invalid attacker index");
        }

        @Test
        @DisplayName("The same blocker-attacker pair may not be declared twice")
        void duplicatePairIsRejected() {
            Permanent attacker = attacking(player1, new GrizzlyBears());
            // Palace Guard may block any number of creatures, so only the duplicate-pair rule
            // can reject this declaration.
            Permanent guard = addCreatureReady(player2, new PalaceGuard());
            enterDeclareBlockers();

            int blockerIdx = defenderIndex(guard);
            int attackerIdx = attackerIndex(attacker);
            assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(
                    new BlockerAssignment(blockerIdx, attackerIdx),
                    new BlockerAssignment(blockerIdx, attackerIdx))))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Duplicate blocker-attacker pair");
        }

        @Test
        @DisplayName("CR 509.1a: one blocker blocks one attacker unless something says otherwise")
        void blockerMayNotBeAssignedMoreOftenThanItsBlockLimit() {
            Permanent first = attacking(player1, new GrizzlyBears());
            Permanent second = attacking(player1, new ScatheZombies());
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            enterDeclareBlockers();

            int bearsIdx = defenderIndex(bears);
            assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(
                    new BlockerAssignment(bearsIdx, attackerIndex(first)),
                    new BlockerAssignment(bearsIdx, attackerIndex(second)))))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("assigned too many times");
        }

        @Test
        @DisplayName("\"Can block any number of creatures\" lifts the block limit")
        void canBlockAnyNumberLiftsTheBlockLimit() {
            Permanent first = attacking(player1, new GrizzlyBears());
            Permanent second = attacking(player1, new ScatheZombies());
            Permanent third = attacking(player1, new HillGiant());
            Permanent guard = addCreatureReady(player2, new PalaceGuard());
            enterDeclareBlockers();

            int guardIdx = defenderIndex(guard);
            gs.declareBlockers(gd, player2, List.of(
                    new BlockerAssignment(guardIdx, attackerIndex(first)),
                    new BlockerAssignment(guardIdx, attackerIndex(second)),
                    new BlockerAssignment(guardIdx, attackerIndex(third))));

            assertThat(guard.getBlockingTargetIds())
                    .containsExactlyInAnyOrder(first.getId(), second.getId(), third.getId());
        }
    }

    @Nested
    @DisplayName("Additional block costs")
    class BlockTax {

        @Test
        @DisplayName("The cost of every declared block is summed and must be payable as one total")
        void blockCostsAreSummedAcrossTheWholeDeclaration() {
            // Hipparion: "can't block creatures with power 3 or greater unless you pay {1}".
            Permanent firstGiant = attacking(player1, new HillGiant());
            Permanent secondGiant = attacking(player1, new HillGiant());
            Permanent firstHipparion = addCreatureReady(player2, new Hipparion());
            Permanent secondHipparion = addCreatureReady(player2, new Hipparion());
            enterDeclareBlockers();

            List<BlockerAssignment> bothBlock = List.of(
                    new BlockerAssignment(defenderIndex(firstHipparion), attackerIndex(firstGiant)),
                    new BlockerAssignment(defenderIndex(secondHipparion), attackerIndex(secondGiant)));

            // Enough for one block but not for both.
            harness.addMana(player2, ManaColor.WHITE, 1);
            assertThatThrownBy(() -> gs.declareBlockers(gd, player2, bothBlock))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough mana to pay block cost (2 required)");

            harness.addMana(player2, ManaColor.WHITE, 1);
            harness.beginBlockerDeclarationInput();
            assertThatCode(() -> gs.declareBlockers(gd, player2, bothBlock)).doesNotThrowAnyException();

            assertThat(firstHipparion.isBlocking()).isTrue();
            assertThat(secondHipparion.isBlocking()).isTrue();
            assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
        }

        @Test
        @DisplayName("An attacker-side per-blocker tax stacks with the blocker's own block cost")
        void attackerSideTaxStacksWithBlockerCost() {
            // Awesome Presence on the attacker ({3} per blocker) + Hipparion blocking power 3+ ({1}).
            Permanent giant = attacking(player1, new HillGiant());
            Permanent presence = new Permanent(new AwesomePresence());
            presence.setAttachedTo(giant.getId());
            gd.playerBattlefields.get(player1.getId()).add(presence);
            Permanent hipparion = addCreatureReady(player2, new Hipparion());
            enterDeclareBlockers();

            List<BlockerAssignment> block = List.of(
                    new BlockerAssignment(defenderIndex(hipparion), attackerIndex(giant)));

            harness.addMana(player2, ManaColor.WHITE, 3);
            assertThatThrownBy(() -> gs.declareBlockers(gd, player2, block))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough mana to pay block cost (4 required)");

            harness.addMana(player2, ManaColor.WHITE, 1);
            harness.beginBlockerDeclarationInput();
            assertThatCode(() -> gs.declareBlockers(gd, player2, block)).doesNotThrowAnyException();

            assertThat(hipparion.isBlocking()).isTrue();
            assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
        }

        @Test
        @DisplayName("A block below the cost threshold is free and spends nothing")
        void untaxedBlockSpendsNoMana() {
            // Grizzly Bears is power 2, under Hipparion's "power 3 or greater" threshold.
            Permanent bears = attacking(player1, new GrizzlyBears());
            Permanent hipparion = addCreatureReady(player2, new Hipparion());
            harness.addMana(player2, ManaColor.WHITE, 1);
            enterDeclareBlockers();

            gs.declareBlockers(gd, player2, List.of(
                    new BlockerAssignment(defenderIndex(hipparion), attackerIndex(bears))));

            assertThat(hipparion.isBlocking()).isTrue();
            assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isEqualTo(1);
        }

        @Test
        @DisplayName("A block tax floated on a player is charged once per unique blocker")
        void floatingGlobalBlockTaxChargesOncePerUniqueBlocker() {
            Permanent firstAttacker = attacking(player1, new GrizzlyBears());
            Permanent secondAttacker = attacking(player1, new GrizzlyBears());
            Permanent blocker = addCreatureReady(player2, new PalaceGuard());
            gd.addFloatingEffect(new FloatingContinuousEffect(
                    UUID.randomUUID(), "Test block tax", null, player1.getId(),
                    new RequirePaymentToBlockEffect(2), null, player1.getId(), null, Duration.UNTIL_END_OF_TURN, 0));
            enterDeclareBlockers();

            harness.addMana(player2, ManaColor.WHITE, 2);
            gs.declareBlockers(gd, player2, List.of(
                    new BlockerAssignment(defenderIndex(blocker), attackerIndex(firstAttacker)),
                    new BlockerAssignment(defenderIndex(blocker), attackerIndex(secondAttacker))));

            assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
        }

        @Test
        @DisplayName("CR 509.1e: the defender may tap lands for the cost while blockers are declared")
        void defenderMayFloatManaDuringTheDeclaration() {
            Permanent giant = attacking(player1, new HillGiant());
            Permanent hipparion = addCreatureReady(player2, new Hipparion());
            Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
            enterDeclareBlockers();

            // Nobody holds priority during the declaration; the mana window is open anyway.
            gs.tapPermanent(gd, player2, defenderIndex(forest), null);

            assertThatCode(() -> gs.declareBlockers(gd, player2, List.of(
                    new BlockerAssignment(defenderIndex(hipparion), attackerIndex(giant)))))
                    .doesNotThrowAnyException();
            assertThat(hipparion.isBlocking()).isTrue();
            assertThat(forest.isTapped()).isTrue();
            assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
        }

        @Test
        @DisplayName("CR 509.1e: the mana window belongs to the defender, not the attacking player")
        void attackingPlayerCannotFloatManaDuringTheDeclaration() {
            attacking(player1, new HillGiant());
            addCreatureReady(player2, new Hipparion());
            Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
            enterDeclareBlockers();

            assertThatThrownBy(() -> gs.tapPermanent(gd, player1, attackerIndex(forest), null))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(forest.isTapped()).isFalse();
        }
    }

    @Test
    @DisplayName("An accepted declaration records the blocks, clears the prompt and logs once")
    void acceptedDeclarationRecordsTheBlocks() {
        Permanent attacker = attacking(player1, new GrizzlyBears());
        Permanent blocker = addCreatureReady(player2, new HillGiant());
        Permanent bystander = addCreatureReady(player2, new ScatheZombies());
        enterDeclareBlockers();

        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(defenderIndex(blocker), attackerIndex(attacker))));

        assertThat(blocker.isBlocking()).isTrue();
        assertThat(blocker.isAttackedOrBlockedSinceLastUpkeep()).isTrue();
        assertThat(blocker.getBlockingTargetIds()).containsExactly(attacker.getId());
        assertThat(attacker.isAttackedOrBlockedSinceLastUpkeep()).isTrue();
        assertThat(bystander.isBlocking()).isFalse();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class)).isNull();
        assertThat(gameLogContains("declares 1 blocker.")).isTrue();
    }

    @Test
    @DisplayName("An empty declaration is accepted and blocks nothing")
    void emptyDeclarationIsAccepted() {
        attacking(player1, new GrizzlyBears());
        Permanent blocker = addCreatureReady(player2, new HillGiant());
        enterDeclareBlockers();

        gs.declareBlockers(gd, player2, List.of());

        assertThat(blocker.isBlocking()).isFalse();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class)).isNull();
    }

    @Nested
    @DisplayName("Judging a declaration without making it")
    class ObeysRestrictionsAndRequirements {

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.b.BoggartBrute.class, GrizzlyBears.class})
        @DisplayName("CR 509.1b: one creature blocking a menace attacker breaks a restriction, two don't")
        void menaceNeedsTwoBlockers() {
            Permanent brute = attacking(player1, new com.github.laxika.magicalvibes.cards.b.BoggartBrute());
            Permanent first = addCreatureReady(player2, new GrizzlyBears());
            Permanent second = addCreatureReady(player2, new GrizzlyBears());
            enterDeclareBlockers();

            assertThat(service().obeysRestrictionsAndRequirements(gd,
                    List.of(new BlockerAssignment(defenderIndex(first), attackerIndex(brute))))).isFalse();
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of(
                    new BlockerAssignment(defenderIndex(first), attackerIndex(brute)),
                    new BlockerAssignment(defenderIndex(second), attackerIndex(brute))))).isTrue();
            assertThat(first.isBlocking()).isFalse();
            assertThat(gd.interaction.activeInteraction(PendingInteraction.BlockerDeclaration.class)).isNotNull();
        }

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.g.GaeasProtector.class, GrizzlyBears.class})
        @DisplayName("CR 509.1c: no block of an attacker that must be blocked if able breaks a requirement")
        void mustBeBlockedAttackerNeedsABlock() {
            Permanent protector = attacking(player1, new com.github.laxika.magicalvibes.cards.g.GaeasProtector());
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            enterDeclareBlockers();

            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of())).isFalse();
            assertThat(service().obeysRestrictionsAndRequirements(gd,
                    List.of(new BlockerAssignment(defenderIndex(bears), attackerIndex(protector))))).isTrue();
        }

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.g.GaeasProtector.class, GrizzlyBears.class})
        @DisplayName("CR 509.1c: a refused empty declaration is repaired to one blocking the must-be-blocked attacker")
        void refusedDeclarationIsRepairedToAnAcceptedOne() {
            Permanent protector = attacking(player1, new com.github.laxika.magicalvibes.cards.g.GaeasProtector());
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            enterDeclareBlockers();

            assertThat(service().requirementObeyingDeclaration(gd, List.of()))
                    .containsExactly(new BlockerAssignment(defenderIndex(bears), attackerIndex(protector)));
            assertThat(bears.isBlocking()).isFalse();
        }

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.g.GaeasProtector.class, GrizzlyBears.class,
                PalaceGuard.class})
        @DisplayName("CR 509.1c: a creature that can block any number of creatures still must block among 31 attackers")
        void anyNumberBlockerFacingManyAttackersMustObeyTheRequirement() {
            Permanent protector = attacking(player1, new com.github.laxika.magicalvibes.cards.g.GaeasProtector());
            for (int i = 0; i < 30; i++) {
                attacking(player1, new GrizzlyBears());
            }
            Permanent guard = addCreatureReady(player2, new PalaceGuard());
            enterDeclareBlockers();

            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of())).isFalse();
            assertThat(service().obeysRestrictionsAndRequirements(gd,
                    List.of(new BlockerAssignment(defenderIndex(guard), attackerIndex(protector))))).isTrue();
        }

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.g.GaeasProtector.class,
                com.github.laxika.magicalvibes.cards.w.WindDrake.class, GrizzlyBears.class,
                com.github.laxika.magicalvibes.cards.c.CloudSprite.class})
        @DisplayName("CR 509.1c: a repaired declaration leaves out a creature whose block obeys no requirement")
        void repairLeavesOutBlocksThatObeyNoRequirement() {
            Permanent protector = attacking(player1, new com.github.laxika.magicalvibes.cards.g.GaeasProtector());
            attacking(player1, new com.github.laxika.magicalvibes.cards.w.WindDrake());
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            addCreatureReady(player2, new com.github.laxika.magicalvibes.cards.c.CloudSprite());
            enterDeclareBlockers();

            assertThat(service().requirementObeyingDeclaration(gd, List.of()))
                    .containsExactly(new BlockerAssignment(defenderIndex(bears), attackerIndex(protector)));
        }

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.g.GaeasProtector.class, GrizzlyBears.class})
        @DisplayName("CR 509.1c: thirty must-be-blocked attackers facing thirty creatures are each blocked in the repair")
        void repairBlocksEveryMustBeBlockedAttackerOnALargeBoard() {
            List<Permanent> protectors = new java.util.ArrayList<>();
            for (int i = 0; i < 30; i++) {
                protectors.add(attacking(player1, new com.github.laxika.magicalvibes.cards.g.GaeasProtector()));
            }
            for (int i = 0; i < 30; i++) {
                addCreatureReady(player2, new GrizzlyBears());
            }
            enterDeclareBlockers();

            List<BlockerAssignment> repaired = service().requirementObeyingDeclaration(gd, List.of());

            assertThat(repaired).extracting(BlockerAssignment::attackerIndex)
                    .containsExactlyInAnyOrderElementsOf(protectors.stream().map(protector -> attackerIndex(protector)).toList());
            assertThat(service().obeysRestrictionsAndRequirements(gd, repaired)).isTrue();
            assertThat(service().obeysRestrictionsAndRequirements(gd, repaired.subList(1, repaired.size()))).isFalse();
        }

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.b.BoggartBrute.class,
                com.github.laxika.magicalvibes.cards.w.Watchdog.class, GrizzlyBears.class})
        @DisplayName("CR 509.1c: a creature that blocks if able and one with no abilities must both block a menace attacker")
        void blocksIfAbleCreatureNeedsACompanionAgainstMenace() {
            Permanent brute = attacking(player1, new com.github.laxika.magicalvibes.cards.b.BoggartBrute());
            Permanent watchdog = addCreatureReady(player2, new com.github.laxika.magicalvibes.cards.w.Watchdog());
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            enterDeclareBlockers();

            BlockerAssignment watchdogBlocks = new BlockerAssignment(defenderIndex(watchdog), attackerIndex(brute));
            BlockerAssignment bearsBlocks = new BlockerAssignment(defenderIndex(bears), attackerIndex(brute));
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of())).isFalse();
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of(watchdogBlocks))).isFalse();
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of(watchdogBlocks, bearsBlocks))).isTrue();
            assertThat(service().requirementObeyingDeclaration(gd, List.of()))
                    .containsExactlyInAnyOrder(watchdogBlocks, bearsBlocks);
        }

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.t.TrollOfKhazadDum.class,
                com.github.laxika.magicalvibes.cards.w.Watchdog.class, GrizzlyBears.class})
        @DisplayName("CR 509.1c: two creatures that block if able bring a third to block an attacker that needs three")
        void blocksIfAbleCreaturesBringAThirdAgainstAThreeBlockerMinimum() {
            Permanent troll = attacking(player1, new com.github.laxika.magicalvibes.cards.t.TrollOfKhazadDum());
            Permanent first = addCreatureReady(player2, new com.github.laxika.magicalvibes.cards.w.Watchdog());
            Permanent second = addCreatureReady(player2, new com.github.laxika.magicalvibes.cards.w.Watchdog());
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            enterDeclareBlockers();

            BlockerAssignment firstBlocks = new BlockerAssignment(defenderIndex(first), attackerIndex(troll));
            BlockerAssignment secondBlocks = new BlockerAssignment(defenderIndex(second), attackerIndex(troll));
            BlockerAssignment bearsBlocks = new BlockerAssignment(defenderIndex(bears), attackerIndex(troll));
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of())).isFalse();
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of(firstBlocks, secondBlocks))).isFalse();
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of(firstBlocks, secondBlocks, bearsBlocks)))
                    .isTrue();
            assertThat(service().requirementObeyingDeclaration(gd, List.of()))
                    .containsExactlyInAnyOrder(firstBlocks, secondBlocks, bearsBlocks);
        }

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.t.TrollOfKhazadDum.class, HillGiant.class,
                com.github.laxika.magicalvibes.cards.w.Watchdog.class})
        @DisplayName("CR 509.1c: creatures that block if able block the attacker they can block legally, not the one needing three")
        void blocksIfAbleCreaturesLeaveAnUnmeetableMinimumUnblocked() {
            attacking(player1, new com.github.laxika.magicalvibes.cards.t.TrollOfKhazadDum());
            Permanent giant = attacking(player1, new HillGiant());
            Permanent first = addCreatureReady(player2, new com.github.laxika.magicalvibes.cards.w.Watchdog());
            Permanent second = addCreatureReady(player2, new com.github.laxika.magicalvibes.cards.w.Watchdog());
            enterDeclareBlockers();

            BlockerAssignment firstBlocks = new BlockerAssignment(defenderIndex(first), attackerIndex(giant));
            BlockerAssignment secondBlocks = new BlockerAssignment(defenderIndex(second), attackerIndex(giant));
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of())).isFalse();
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of(firstBlocks))).isFalse();
            assertThat(service().requirementObeyingDeclaration(gd, List.of()))
                    .containsExactlyInAnyOrder(firstBlocks, secondBlocks);
        }

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.b.BoggartBrute.class,
                com.github.laxika.magicalvibes.cards.w.Watchdog.class})
        @DisplayName("CR 509.1c: a lone creature that blocks if able may stay home against a menace attacker")
        void loneBlocksIfAbleCreatureMayNotBlockMenace() {
            attacking(player1, new com.github.laxika.magicalvibes.cards.b.BoggartBrute());
            addCreatureReady(player2, new com.github.laxika.magicalvibes.cards.w.Watchdog());
            enterDeclareBlockers();

            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of())).isTrue();
            assertThat(service().requirementObeyingDeclaration(gd, List.of())).isEmpty();
        }

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.b.BoggartBrute.class,
                com.github.laxika.magicalvibes.cards.w.Watchdog.class})
        @DisplayName("CR 509.1c: twelve creatures that block if able all block twelve menace attackers, two or more on each")
        void manyBlocksIfAbleCreaturesPairUpOnMenaceAttackers() {
            for (int i = 0; i < 12; i++) {
                attacking(player1, new com.github.laxika.magicalvibes.cards.b.BoggartBrute());
            }
            for (int i = 0; i < 12; i++) {
                addCreatureReady(player2, new com.github.laxika.magicalvibes.cards.w.Watchdog());
            }
            enterDeclareBlockers();

            List<BlockerAssignment> repaired = service().requirementObeyingDeclaration(gd, List.of());

            assertThat(repaired).extracting(BlockerAssignment::blockerIndex).doesNotHaveDuplicates().hasSize(12);
            assertThat(repaired.stream().collect(java.util.stream.Collectors.groupingBy(
                    BlockerAssignment::attackerIndex, java.util.stream.Collectors.counting())).values())
                    .allMatch(blockers -> blockers >= 2);
            assertThat(service().obeysRestrictionsAndRequirements(gd, repaired)).isTrue();
        }

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.g.GaeasProtector.class,
                com.github.laxika.magicalvibes.cards.w.WindDrake.class, JackalFamiliar.class,
                com.github.laxika.magicalvibes.cards.c.CloudSprite.class})
        @DisplayName("CR 509.1c: a creature that can't block alone brings a companion to block another attacker")
        void cantBlockAloneCreatureBringsACompanion() {
            Permanent protector = attacking(player1, new com.github.laxika.magicalvibes.cards.g.GaeasProtector());
            Permanent drake = attacking(player1, new com.github.laxika.magicalvibes.cards.w.WindDrake());
            Permanent jackal = addCreatureReady(player2, new JackalFamiliar());
            Permanent sprite = addCreatureReady(player2, new com.github.laxika.magicalvibes.cards.c.CloudSprite());
            enterDeclareBlockers();

            BlockerAssignment jackalBlocks = new BlockerAssignment(defenderIndex(jackal), attackerIndex(protector));
            BlockerAssignment spriteBlocks = new BlockerAssignment(defenderIndex(sprite), attackerIndex(drake));
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of())).isFalse();
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of(jackalBlocks))).isFalse();
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of(jackalBlocks, spriteBlocks))).isTrue();
            assertThat(service().requirementObeyingDeclaration(gd, List.of()))
                    .containsExactlyInAnyOrder(jackalBlocks, spriteBlocks);
        }

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.g.GaeasProtector.class,
                com.github.laxika.magicalvibes.cards.w.WindDrake.class,
                com.github.laxika.magicalvibes.cards.o.OrcishConscripts.class,
                com.github.laxika.magicalvibes.cards.c.CloudSprite.class})
        @DisplayName("CR 509.1c: a creature that needs two other blockers blocks when two can, and stays home when one can")
        void twoOtherBlockersRestrictionDecidesWhetherTheRequirementCanBeObeyed() {
            Permanent protector = attacking(player1, new com.github.laxika.magicalvibes.cards.g.GaeasProtector());
            Permanent drake = attacking(player1, new com.github.laxika.magicalvibes.cards.w.WindDrake());
            Permanent conscripts = addCreatureReady(player2, new com.github.laxika.magicalvibes.cards.o.OrcishConscripts());
            Permanent first = addCreatureReady(player2, new com.github.laxika.magicalvibes.cards.c.CloudSprite());
            enterDeclareBlockers();

            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of())).isTrue();
            assertThat(service().requirementObeyingDeclaration(gd, List.of())).isEmpty();

            Permanent second = addCreatureReady(player2, new com.github.laxika.magicalvibes.cards.c.CloudSprite());
            BlockerAssignment conscriptsBlocks = new BlockerAssignment(defenderIndex(conscripts), attackerIndex(protector));
            BlockerAssignment firstBlocks = new BlockerAssignment(defenderIndex(first), attackerIndex(drake));
            BlockerAssignment secondBlocks = new BlockerAssignment(defenderIndex(second), attackerIndex(drake));
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of())).isFalse();
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of(conscriptsBlocks, firstBlocks))).isFalse();
            assertThat(service().requirementObeyingDeclaration(gd, List.of()))
                    .containsExactlyInAnyOrder(conscriptsBlocks, firstBlocks, secondBlocks);
        }

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.g.GaeasProtector.class,
                com.github.laxika.magicalvibes.cards.w.WindDrake.class, Okk.class,
                com.github.laxika.magicalvibes.cards.c.CloudSprite.class})
        @DisplayName("CR 509.1c: a creature that needs a greater-power blocker beside it may stay home when only a smaller one can block")
        void greaterPowerRestrictionWithOnlySmallerCompanionsLeavesTheRequirementUnobeyable() {
            attacking(player1, new com.github.laxika.magicalvibes.cards.g.GaeasProtector());
            Permanent drake = attacking(player1, new com.github.laxika.magicalvibes.cards.w.WindDrake());
            addCreatureReady(player2, new Okk());
            Permanent sprite = addCreatureReady(player2, new com.github.laxika.magicalvibes.cards.c.CloudSprite());
            enterDeclareBlockers();

            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of())).isTrue();
            assertThat(service().obeysRestrictionsAndRequirements(gd,
                    List.of(new BlockerAssignment(defenderIndex(sprite), attackerIndex(drake))))).isTrue();
            assertThat(service().requirementObeyingDeclaration(gd, List.of())).isEmpty();
        }

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.t.Tromokratis.class,
                com.github.laxika.magicalvibes.cards.w.Watchdog.class, GrizzlyBears.class})
        @DisplayName("CR 509.1c: a creature that blocks if able brings every other creature to block an attacker all must block")
        void blocksIfAbleCreatureBringsEveryCreatureAgainstAnAllMustBlockAttacker() {
            Permanent tromokratis = attacking(player1, new com.github.laxika.magicalvibes.cards.t.Tromokratis());
            Permanent watchdog = addCreatureReady(player2, new com.github.laxika.magicalvibes.cards.w.Watchdog());
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            enterDeclareBlockers();

            BlockerAssignment watchdogBlocks = new BlockerAssignment(defenderIndex(watchdog), attackerIndex(tromokratis));
            BlockerAssignment bearsBlocks = new BlockerAssignment(defenderIndex(bears), attackerIndex(tromokratis));
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of())).isFalse();
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of(watchdogBlocks))).isFalse();
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of(watchdogBlocks, bearsBlocks))).isTrue();
            assertThat(service().requirementObeyingDeclaration(gd, List.of()))
                    .containsExactlyInAnyOrder(watchdogBlocks, bearsBlocks);
        }

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.t.Tromokratis.class,
                com.github.laxika.magicalvibes.cards.w.Watchdog.class, GrizzlyBears.class})
        @DisplayName("CR 509.1c: a creature that blocks if able may stay home when a tapped creature keeps an attacker all must block unblockable")
        void tappedCreatureLeavesAnAllMustBlockAttackerUnblocked() {
            attacking(player1, new com.github.laxika.magicalvibes.cards.t.Tromokratis());
            addCreatureReady(player2, new com.github.laxika.magicalvibes.cards.w.Watchdog());
            addCreatureReady(player2, new GrizzlyBears()).tap();
            enterDeclareBlockers();

            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of())).isTrue();
            assertThat(service().requirementObeyingDeclaration(gd, List.of())).isEmpty();
        }

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.t.Tromokratis.class, HillGiant.class,
                com.github.laxika.magicalvibes.cards.w.Watchdog.class,
                com.github.laxika.magicalvibes.cards.c.CloudSprite.class})
        @DisplayName("CR 509.1c: creatures that block if able block another attacker when one creature can't block the attacker all must block")
        void blocksIfAbleCreaturesTurnToAnotherAttackerWhenOneCreatureCantBlockTheAllMustBlockAttacker() {
            attacking(player1, new com.github.laxika.magicalvibes.cards.t.Tromokratis());
            Permanent giant = attacking(player1, new HillGiant());
            Permanent first = addCreatureReady(player2, new com.github.laxika.magicalvibes.cards.w.Watchdog());
            Permanent second = addCreatureReady(player2, new com.github.laxika.magicalvibes.cards.w.Watchdog());
            addCreatureReady(player2, new com.github.laxika.magicalvibes.cards.c.CloudSprite());
            enterDeclareBlockers();

            BlockerAssignment firstBlocks = new BlockerAssignment(defenderIndex(first), attackerIndex(giant));
            BlockerAssignment secondBlocks = new BlockerAssignment(defenderIndex(second), attackerIndex(giant));
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of(firstBlocks))).isFalse();
            assertThat(service().requirementObeyingDeclaration(gd, List.of()))
                    .containsExactlyInAnyOrder(firstBlocks, secondBlocks);
        }

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.s.SilentArbiter.class,
                com.github.laxika.magicalvibes.cards.g.GaeasProtector.class, PalaceGuard.class, GrizzlyBears.class})
        @DisplayName("CR 509.1c: when only one creature may block, the one that can block any number blocks both attackers that must be blocked")
        void blockerCapLeavesTheBlockToACreatureThatCanBlockAnyNumber() {
            harness.addToBattlefield(player1, new com.github.laxika.magicalvibes.cards.s.SilentArbiter());
            Permanent first = attacking(player1, new com.github.laxika.magicalvibes.cards.g.GaeasProtector());
            Permanent second = attacking(player1, new com.github.laxika.magicalvibes.cards.g.GaeasProtector());
            Permanent guard = addCreatureReady(player2, new PalaceGuard());
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            enterDeclareBlockers();

            BlockerAssignment guardBlocksFirst = new BlockerAssignment(defenderIndex(guard), attackerIndex(first));
            BlockerAssignment guardBlocksSecond = new BlockerAssignment(defenderIndex(guard), attackerIndex(second));
            assertThat(service().obeysRestrictionsAndRequirements(gd,
                    List.of(new BlockerAssignment(defenderIndex(bears), attackerIndex(first))))).isFalse();
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of(guardBlocksFirst, guardBlocksSecond)))
                    .isTrue();
            assertThat(service().requirementObeyingDeclaration(gd, List.of()))
                    .containsExactlyInAnyOrder(guardBlocksFirst, guardBlocksSecond);
        }

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.s.SilentArbiter.class,
                com.github.laxika.magicalvibes.cards.g.GaeasProtector.class, PalaceGuard.class})
        @DisplayName("CR 509.1c: when only one creature may block, one of two creatures that can block any number blocks every attacker that must be blocked")
        void blockerCapPicksOneOfTwoCreaturesThatCanBlockAnyNumber() {
            harness.addToBattlefield(player1, new com.github.laxika.magicalvibes.cards.s.SilentArbiter());
            List<Permanent> protectors = new java.util.ArrayList<>();
            for (int i = 0; i < 3; i++) {
                protectors.add(attacking(player1, new com.github.laxika.magicalvibes.cards.g.GaeasProtector()));
            }
            addCreatureReady(player2, new PalaceGuard());
            addCreatureReady(player2, new PalaceGuard());
            enterDeclareBlockers();

            List<BlockerAssignment> repaired = service().requirementObeyingDeclaration(gd, List.of());

            assertThat(repaired).extracting(BlockerAssignment::blockerIndex).containsOnly(repaired.getFirst().blockerIndex());
            assertThat(repaired).extracting(BlockerAssignment::attackerIndex)
                    .containsExactlyInAnyOrderElementsOf(protectors.stream().map(protector -> attackerIndex(protector)).toList());
            assertThat(service().obeysRestrictionsAndRequirements(gd, repaired.subList(1, repaired.size()))).isFalse();
        }

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.n.NacatlWarPride.class,
                com.github.laxika.magicalvibes.cards.w.Watchdog.class})
        @DisplayName("CR 509.1c: of two creatures that block if able, only one blocks an attacker exactly one creature may block")
        void exactlyOneBlockerCapLeavesTheSecondBlocksIfAbleCreatureHome() {
            Permanent warPride = attacking(player1, new com.github.laxika.magicalvibes.cards.n.NacatlWarPride());
            Permanent first = addCreatureReady(player2, new com.github.laxika.magicalvibes.cards.w.Watchdog());
            Permanent second = addCreatureReady(player2, new com.github.laxika.magicalvibes.cards.w.Watchdog());
            enterDeclareBlockers();

            BlockerAssignment firstBlocks = new BlockerAssignment(defenderIndex(first), attackerIndex(warPride));
            BlockerAssignment secondBlocks = new BlockerAssignment(defenderIndex(second), attackerIndex(warPride));
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of())).isFalse();
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of(firstBlocks, secondBlocks))).isFalse();
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of(secondBlocks))).isTrue();
            assertThat(service().requirementObeyingDeclaration(gd, List.of())).hasSize(1);
        }

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.n.NacatlWarPride.class,
                com.github.laxika.magicalvibes.cards.w.Watchdog.class})
        @DisplayName("CR 509.1c: two creatures that block if able both block an attacker exactly one creature may block once it has menace")
        void menaceLiftsTheExactlyOneBlockerCap() {
            Permanent warPride = attacking(player1, new com.github.laxika.magicalvibes.cards.n.NacatlWarPride());
            PermanentGrants.keyword(gd, warPride, com.github.laxika.magicalvibes.model.Keyword.MENACE);
            Permanent first = addCreatureReady(player2, new com.github.laxika.magicalvibes.cards.w.Watchdog());
            Permanent second = addCreatureReady(player2, new com.github.laxika.magicalvibes.cards.w.Watchdog());
            enterDeclareBlockers();

            BlockerAssignment firstBlocks = new BlockerAssignment(defenderIndex(first), attackerIndex(warPride));
            BlockerAssignment secondBlocks = new BlockerAssignment(defenderIndex(second), attackerIndex(warPride));
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of())).isFalse();
            assertThat(service().requirementObeyingDeclaration(gd, List.of()))
                    .containsExactlyInAnyOrder(firstBlocks, secondBlocks);
        }

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.g.GaeasProtector.class, GrizzlyBears.class})
        @DisplayName("CR 509.1c: a creature meeting two \"must be blocked by a green creature\" requirements blocks that attacker, not one that must be blocked")
        void blockerMeetingTwoMatchingRequirementsOutweighsAMustBeBlockedAttacker() {
            Permanent protector = attacking(player1, new com.github.laxika.magicalvibes.cards.g.GaeasProtector());
            Permanent bearsAttacker = attacking(player1, new GrizzlyBears());
            for (int i = 0; i < 2; i++) {
                gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                        new com.github.laxika.magicalvibes.model.effect.MustBeBlockedIfAbleEffect(
                                new com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate(
                                        java.util.Set.of(com.github.laxika.magicalvibes.model.CardColor.GREEN))),
                        bearsAttacker.getId(), Duration.UNTIL_END_OF_TURN));
            }
            Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
            enterDeclareBlockers();

            BlockerAssignment blocksBears = new BlockerAssignment(defenderIndex(blocker), attackerIndex(bearsAttacker));
            assertThat(service().obeysRestrictionsAndRequirements(gd,
                    List.of(new BlockerAssignment(defenderIndex(blocker), attackerIndex(protector))))).isFalse();
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of(blocksBears))).isTrue();
            assertThat(service().requirementObeyingDeclaration(gd, List.of())).containsExactly(blocksBears);
        }

        @Test
        @CardUsed({GrizzlyBears.class, HillGiant.class})
        @DisplayName("An accepted declaration is returned unchanged")
        void acceptedDeclarationIsKept() {
            attacking(player1, new GrizzlyBears());
            addCreatureReady(player2, new HillGiant());
            enterDeclareBlockers();

            assertThat(service().requirementObeyingDeclaration(gd, List.of())).isEmpty();
        }

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.s.SlayersCleaver.class, GrizzlyBears.class,
                com.github.laxika.magicalvibes.cards.e.EldraziDevastator.class})
        @DisplayName("CR 509.1c: the only Eldrazi blocks the attacker with two Slayer's Cleavers, not the one with one")
        void onlyEldraziBlocksTheAttackerWithMoreCleavers() {
            Permanent twice = attacking(player1, new GrizzlyBears());
            Permanent once = attacking(player1, new GrizzlyBears());
            for (Permanent equipped : List.of(twice, twice, once)) {
                harness.addToBattlefieldAndReturn(player1, new com.github.laxika.magicalvibes.cards.s.SlayersCleaver())
                        .setAttachedTo(equipped.getId());
            }
            Permanent eldrazi = addCreatureReady(player2,
                    new com.github.laxika.magicalvibes.cards.e.EldraziDevastator());
            enterDeclareBlockers();

            BlockerAssignment blocksTwice = new BlockerAssignment(defenderIndex(eldrazi), attackerIndex(twice));
            assertThat(service().obeysRestrictionsAndRequirements(gd,
                    List.of(new BlockerAssignment(defenderIndex(eldrazi), attackerIndex(once))))).isFalse();
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of(blocksTwice))).isTrue();
        }

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.g.GaeasProtector.class, GrizzlyBears.class})
        @DisplayName("CR 509.1c: the only blocker blocks the attacker two effects say must be blocked, not the one a single effect does")
        void attackerWithTwoMustBeBlockedRequirementsOutweighsOneWithOne() {
            Permanent once = attacking(player1, new com.github.laxika.magicalvibes.cards.g.GaeasProtector());
            Permanent twice = attacking(player1, new com.github.laxika.magicalvibes.cards.g.GaeasProtector());
            require(twice, new com.github.laxika.magicalvibes.model.effect.MustBeBlockedIfAbleEffect());
            Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
            enterDeclareBlockers();

            assertThat(service().obeysRestrictionsAndRequirements(gd,
                    List.of(new BlockerAssignment(defenderIndex(blocker), attackerIndex(once))))).isFalse();
            assertThat(service().obeysRestrictionsAndRequirements(gd,
                    List.of(new BlockerAssignment(defenderIndex(blocker), attackerIndex(twice))))).isTrue();
        }

        @Test
        @CardUsed({com.github.laxika.magicalvibes.cards.s.SilentArbiter.class,
                com.github.laxika.magicalvibes.cards.g.GrandMelee.class,
                com.github.laxika.magicalvibes.cards.w.Watchdog.class, GrizzlyBears.class})
        @DisplayName("CR 509.1c: when only one creature may block, the one two effects say blocks if able does")
        void creatureWithTwoBlocksIfAbleRequirementsOutweighsOneWithOne() {
            harness.addToBattlefield(player1, new com.github.laxika.magicalvibes.cards.s.SilentArbiter());
            harness.addToBattlefield(player1, new com.github.laxika.magicalvibes.cards.g.GrandMelee());
            Permanent attacker = attacking(player1, new GrizzlyBears());
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            Permanent watchdog = addCreatureReady(player2, new com.github.laxika.magicalvibes.cards.w.Watchdog());
            enterDeclareBlockers();

            assertThat(service().obeysRestrictionsAndRequirements(gd,
                    List.of(new BlockerAssignment(defenderIndex(bears), attackerIndex(attacker))))).isFalse();
            assertThat(service().obeysRestrictionsAndRequirements(gd,
                    List.of(new BlockerAssignment(defenderIndex(watchdog), attackerIndex(attacker))))).isTrue();
        }

        /** This thread's own processor time, so a busy machine doesn't slow the measured judgement. */
        private long cpuMillis() {
            return java.lang.management.ManagementFactory.getThreadMXBean().getCurrentThreadCpuTime() / 1_000_000;
        }

        /**
         * Asserts that {@code judgement} takes less than a second of processor time. It is repeated a few times while
         * it takes longer, so code the JVM hasn't compiled yet on a slow machine doesn't count as a slow judgement.
         */
        private void assertJudgedWithinASecond(Runnable judgement) {
            long fastest = Long.MAX_VALUE;
            for (int attempt = 0; attempt < 5 && fastest >= 1000; attempt++) {
                long start = cpuMillis();
                judgement.run();
                fastest = Math.min(fastest, cpuMillis() - start);
            }
            assertThat(fastest).isLessThan(1000);
        }

        private void require(Permanent creature, com.github.laxika.magicalvibes.model.effect.CardEffect requirement) {
            gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null, requirement,
                    creature.getId(), Duration.UNTIL_END_OF_TURN));
        }

        @Test
        @CardUsed({GrizzlyBears.class, com.github.laxika.magicalvibes.cards.b.BoggartBrute.class,
                com.github.laxika.magicalvibes.cards.o.OrcishConscripts.class, PalaceGuard.class,
                com.github.laxika.magicalvibes.cards.s.SilentArbiter.class})
        @DisplayName("CR 509.1b, 509.1c: on random small boards exactly the declarations obeying the most requirements within the restrictions are accepted")
        void acceptsExactlyTheDeclarationsObeyingTheMostRequirements() {
            RandomBlockBoard.assertJudgedAsCounted(service(), harness, gd, player1, player2, 150);
        }

        @Test
        @CardUsed({GrizzlyBears.class, com.github.laxika.magicalvibes.cards.b.BoggartBrute.class,
                com.github.laxika.magicalvibes.cards.w.Watchdog.class, PalaceGuard.class,
                com.github.laxika.magicalvibes.cards.o.OrcishConscripts.class})
        @DisplayName("Twenty-four attackers and twenty-four blockers under every kind of requirement are judged well within a second")
        void largeBoardIsJudgedQuickly() {
            for (int i = 0; i < 24; i++) {
                Permanent attacker = attacking(player1, i % 2 == 0
                        ? new com.github.laxika.magicalvibes.cards.b.BoggartBrute() : new GrizzlyBears());
                if (i % 3 != 2) {
                    require(attacker, new com.github.laxika.magicalvibes.model.effect.MustBeBlockedIfAbleEffect(i % 3 == 0
                            ? null : new com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate(
                                    java.util.Set.of(com.github.laxika.magicalvibes.model.CardColor.WHITE))));
                }
                if (i % 8 == 0) {
                    require(attacker, new com.github.laxika.magicalvibes.model.effect.MustBeBlockedByAllCreaturesEffect());
                }
            }
            for (int i = 0; i < 24; i++) {
                Permanent blocker = addCreatureReady(player2, switch (i % 4) {
                    case 0 -> new com.github.laxika.magicalvibes.cards.w.Watchdog();
                    case 1 -> i == 1 ? new PalaceGuard() : new GrizzlyBears();
                    case 2 -> new com.github.laxika.magicalvibes.cards.o.OrcishConscripts();
                    default -> new GrizzlyBears();
                });
                if (i % 5 == 0) {
                    require(blocker, new com.github.laxika.magicalvibes.model.effect.MustBlockSourceEffect(
                            gd.playerBattlefields.get(player1.getId()).get(i).getId()));
                }
            }
            enterDeclareBlockers();
            service().obeysRestrictionsAndRequirements(gd, List.of());

            assertJudgedWithinASecond(() -> {
                assertThat(service().obeysRestrictionsAndRequirements(gd, List.of())).isFalse();
                List<BlockerAssignment> repaired = service().requirementObeyingDeclaration(gd, List.of());
                assertThat(service().obeysRestrictionsAndRequirements(gd, repaired)).isTrue();
            });
        }

        @Test
        @CardUsed({GrizzlyBears.class, com.github.laxika.magicalvibes.cards.b.BoggartBrute.class})
        @DisplayName("When the search gives up, a declaration obeying the most requirements is still accepted, and one is always found to replace a refused one")
        void searchThatGivesUpRefusesNoLegalDeclaration() {
            for (int i = 0; i < 20; i++) {
                require(attacking(player1, new com.github.laxika.magicalvibes.cards.b.BoggartBrute()),
                        new com.github.laxika.magicalvibes.model.effect.MustBeBlockedIfAbleEffect(
                                new com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate(
                                        java.util.Set.of(com.github.laxika.magicalvibes.model.CardColor.GREEN))));
            }
            List<BlockerAssignment> pairs = new java.util.ArrayList<>();
            for (int i = 0; i < 20; i++) {
                addCreatureReady(player2, new GrizzlyBears());
                pairs.add(new BlockerAssignment(i, i / 2));
            }
            enterDeclareBlockers();
            service().obeysRestrictionsAndRequirements(gd, List.of());

            assertJudgedWithinASecond(
                    () -> assertThat(service().obeysRestrictionsAndRequirements(gd, pairs)).isTrue());
            assertThat(service().obeysRestrictionsAndRequirements(gd, List.of())).isFalse();
            assertThat(service().obeysRestrictionsAndRequirements(gd,
                    service().requirementObeyingDeclaration(gd, List.of()))).isTrue();
        }
    }

    @Nested
    @DisplayName("What a refused declaration is told")
    class RequirementNamedInTheRefusal {

        @Test
        @CardUsed({GrizzlyBears.class, HillGiant.class, com.github.laxika.magicalvibes.cards.g.GaeasProtector.class})
        @DisplayName("CR 509.1c: each kind of unmet requirement is named with the creatures it is about")
        void namesTheUnmetRequirement() {
            Permanent giant = attacking(player1, new HillGiant());
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            enterDeclareBlockers();

            assertRefused(bears, new com.github.laxika.magicalvibes.model.effect.MustBlockSourceEffect(giant.getId()),
                    "Grizzly Bears must block Hill Giant if able");
            assertRefused(bears, new com.github.laxika.magicalvibes.model.effect.MustBlockEachAttackingCreatureEffect(),
                    "Grizzly Bears must block Hill Giant if able");
            assertRefused(giant, new com.github.laxika.magicalvibes.model.effect.MustBeBlockedByAllCreaturesEffect(),
                    "Grizzly Bears must block Hill Giant if able");
            assertRefused(giant, new com.github.laxika.magicalvibes.model.effect.MustBeBlockedIfAbleEffect(),
                    "Hill Giant must be blocked if able");
            assertRefused(giant, new com.github.laxika.magicalvibes.model.effect.MustBeBlockedIfAbleEffect(
                            new com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate(
                                    java.util.Set.of(com.github.laxika.magicalvibes.model.CardColor.GREEN))),
                    "Hill Giant must be blocked by a matching creature if able");
            assertRefused(bears, new com.github.laxika.magicalvibes.model.effect.MustBlockEachCombatEffect(),
                    "Grizzly Bears must block this turn if able");
        }

        @Test
        @CardUsed({GrizzlyBears.class, HillGiant.class, com.github.laxika.magicalvibes.cards.g.GaeasProtector.class})
        @DisplayName("CR 509.1c: the refusal names the requirement left unmet, not one the declaration obeys")
        void namesOnlyAnUnmetRequirement() {
            Permanent protector = attacking(player1, new com.github.laxika.magicalvibes.cards.g.GaeasProtector());
            Permanent giant = attacking(player1, new HillGiant());
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            addCreatureReady(player2, new GrizzlyBears());
            gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                    new com.github.laxika.magicalvibes.model.effect.MustBlockSourceEffect(giant.getId()), bears.getId(),
                    Duration.UNTIL_END_OF_TURN));
            enterDeclareBlockers();

            assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                    List.of(new BlockerAssignment(defenderIndex(bears), attackerIndex(giant)))))
                    .hasMessage("Gaea's Protector must be blocked if able");
            assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                    List.of(new BlockerAssignment(defenderIndex(bears), attackerIndex(protector)))))
                    .hasMessage("Grizzly Bears must block Hill Giant if able");
        }

        private void assertRefused(Permanent creature, com.github.laxika.magicalvibes.model.effect.CardEffect requirement,
                                   String message) {
            gd.floatingEffects.clear();
            gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null, requirement,
                    creature.getId(), Duration.UNTIL_END_OF_TURN));
            assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of())).hasMessage(message);
        }
    }

    @Test
    @CardUsed({GrizzlyBears.class, HillGiant.class})
    @DisplayName("CR 509.1c: a blocking requirement on the creature, one on a set naming it and a granted one count once each")
    void blockingRequirementsOfEachFloatShapeCountOnce() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        assertThat(gqs.mustBlockRequirementCount(gd, bears)).isZero();

        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, player1.getId(),
                new MustBlockEachCombatEffect(), bears.getId(), Duration.UNTIL_END_OF_TURN));
        assertThat(gqs.mustBlockRequirementCount(gd, bears)).isEqualTo(1);

        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("test", null, player1.getId(),
                new MustBlockEachCombatEffect(Subjects.creaturesYourOpponentsControl()), player1.getId(),
                Duration.UNTIL_END_OF_TURN));
        assertThat(gqs.mustBlockRequirementCount(gd, bears)).isEqualTo(2);
        assertThat(gqs.mustBlockRequirementCount(gd, addCreatureReady(player1, new HillGiant()))).isZero();

        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, player1.getId(),
                new GrantEffectEffect(new MustBlockEachCombatEffect(), Subjects.target()), bears.getId(),
                Duration.UNTIL_END_OF_TURN));
        assertThat(gqs.mustBlockRequirementCount(gd, bears)).isEqualTo(3);
    }

    @Test
    @CardUsed({GrizzlyBears.class, HillGiant.class})
    @DisplayName("CR 509.1c: \"must be blocked\" on the attacker and on its controller's creatures are one requirement each")
    void mustBeBlockedRequirementsOfEachFloatShapeCountOnce() {
        Permanent giant = addCreatureReady(player1, new HillGiant());
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, player1.getId(),
                new MustBeBlockedIfAbleEffect(), giant.getId(), Duration.UNTIL_END_OF_TURN));
        assertThat(gqs.mustBeBlockedRequirements(gd, giant)).hasSize(1);

        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("test", null, player1.getId(),
                new MustBeBlockedIfAbleEffect(Subjects.creaturesYouControl()), player1.getId(),
                Duration.UNTIL_END_OF_TURN));
        assertThat(gqs.mustBeBlockedRequirements(gd, giant)).hasSize(2);
        assertThat(gqs.mustBeBlockedRequirements(gd, addCreatureReady(player1, new GrizzlyBears()))).hasSize(1);
        assertThat(gqs.mustBeBlockedRequirements(gd, addCreatureReady(player2, new GrizzlyBears()))).isEmpty();
    }
}
