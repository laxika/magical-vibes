package com.github.laxika.magicalvibes.service.combat.attack;

import com.github.laxika.magicalvibes.model.effect.CantAttackEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.service.effect.normalfx.GrantStaticEffectToPlayerEffectHandler;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.GoadTargetCreatureUntilNextTurnEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackPlayerEffect;

import com.github.laxika.magicalvibes.testutil.FloatingCombatRules;
import com.github.laxika.magicalvibes.cards.a.AcquiredMutation;
import com.github.laxika.magicalvibes.cards.a.AngelicArbiter;
import com.github.laxika.magicalvibes.cards.a.AnimateWall;
import com.github.laxika.magicalvibes.cards.b.BerserkersOfBloodRidge;
import com.github.laxika.magicalvibes.cards.c.ChandraNalaar;
import com.github.laxika.magicalvibes.cards.c.ChaosLord;
import com.github.laxika.magicalvibes.cards.c.CrawWurm;
import com.github.laxika.magicalvibes.cards.c.CurseOfTheNightlyHunt;
import com.github.laxika.magicalvibes.cards.e.EnsnaringBridge;
import com.github.laxika.magicalvibes.cards.e.EvilEyeOfOrmsByGore;
import com.github.laxika.magicalvibes.cards.f.ForcedWorship;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FormOfTheDragon;
import com.github.laxika.magicalvibes.cards.g.GoblinAssault;
import com.github.laxika.magicalvibes.cards.g.GoblinRabblemaster;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HedronFieldsOfAgadeem;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.InstillEnergy;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.l.LeoninScimitar;
import com.github.laxika.magicalvibes.cards.l.LightOfDay;
import com.github.laxika.magicalvibes.cards.o.Okk;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.q.QueenMotherRamonda;
import com.github.laxika.magicalvibes.cards.r.RollingStones;
import com.github.laxika.magicalvibes.cards.s.SandwurmConvergence;
import com.github.laxika.magicalvibes.cards.s.ScatheZombies;
import com.github.laxika.magicalvibes.cards.s.SeaSerpent;
import com.github.laxika.magicalvibes.cards.s.StormtideLeviathan;
import com.github.laxika.magicalvibes.cards.t.TrainingDrone;
import com.github.laxika.magicalvibes.cards.w.WallOfWood;
import com.github.laxika.magicalvibes.cards.w.WindDrake;
import com.github.laxika.magicalvibes.cards.w.WakestoneGargoyle;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.castEarlierThisTurn;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.enteredEarlierThisTurn;

/**
 * Spec for {@link AttackLegalityService}, the creature-level half of declare-attackers legality
 * (CR 508.1): may this permanent be declared as an attacker at all, may it be declared against a
 * given defender, and how many "attacks if able" requirements does it carry. The group-level half
 * — "can't attack alone", banding, satisfying as many requirements as possible — is enforced when
 * a declaration is submitted and belongs to {@code CombatAttackService}.
 *
 * <p>Each test pins one clause of the gate, so a clause that silently stops being consulted fails
 * here rather than only surfacing as a wrong list of offered attackers deep inside
 * {@code CombatAttackService.getAttackableCreatureIndices} or the AI's attack search.
 */
@CardUsed({
        AcquiredMutation.class,
        AngelicArbiter.class,
        AnimateWall.class,
        BerserkersOfBloodRidge.class,
        ChandraNalaar.class,
        ChaosLord.class,
        CrawWurm.class,
        CurseOfTheNightlyHunt.class,
        EnsnaringBridge.class,
        EvilEyeOfOrmsByGore.class,
        ForcedWorship.class,
        Forest.class,
        FormOfTheDragon.class,
        GoblinAssault.class,
        GoblinRabblemaster.class,
        GrizzlyBears.class,
        HedronFieldsOfAgadeem.class,
        HillGiant.class,
        InstillEnergy.class,
        Island.class,
        LeoninScimitar.class,
        LightOfDay.class,
        Okk.class,
        Pacifism.class,
        QueenMotherRamonda.class,
        RollingStones.class,
        SandwurmConvergence.class,
        ScatheZombies.class,
        SeaSerpent.class,
        StormtideLeviathan.class,
        TrainingDrone.class,
        WallOfWood.class,
        WindDrake.class,
        WakestoneGargoyle.class
})
class AttackLegalityServiceTest extends BaseCardTest {

    @Test
    @DisplayName("An untapped creature that has been under its controller's control can attack")
    void readyCreatureCanAttack() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        assertThat(als.canAttack(gd, bears, player1.getId())).isTrue();
    }

    @Test
    @DisplayName("A tapped creature can't attack")
    void tappedCreatureCannotAttack() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        bears.tap();

        assertThat(als.canAttack(gd, bears, player1.getId())).isFalse();
    }

    @Test
    @DisplayName("CR 302.6: a summoning-sick creature can't attack")
    void summoningSickCreatureCannotAttack() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        Permanent bears = findPermanent(player1, "Grizzly Bears");
        assertThat(bears.isSummoningSick()).isTrue();

        assertThat(als.canAttack(gd, bears, player1.getId())).isFalse();
    }

    @Test
    @DisplayName("An aura granting \"attacks as though it had haste\" lifts summoning sickness")
    void hasteAuraLetsASummoningSickCreatureAttack() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        Permanent bears = findPermanent(player1, "Grizzly Bears");
        Permanent instillEnergy = harness.addToBattlefieldAndReturn(player1, new InstillEnergy());

        assertThat(als.canAttack(gd, bears, player1.getId())).isFalse();

        instillEnergy.setAttachedTo(bears.getId());
        assertThat(als.canAttack(gd, bears, player1.getId())).isTrue();
    }

    @Test
    @DisplayName("A printed \"attacks as though it had haste unless it entered this turn\" permission lifts summoning sickness only after the turn it entered")
    void printedHastePermissionIsGatedOnTheTurnItEntered() {
        harness.addToBattlefield(player1, new ChaosLord());
        Permanent chaosLord = findPermanent(player1, "Chaos Lord");
        assertThat(chaosLord.isSummoningSick()).isTrue();

        assertThat(als.canAttack(gd, chaosLord, player1.getId())).isTrue();

        enteredEarlierThisTurn(gd, player1.getId(), chaosLord.getCard());
        assertThat(als.canAttack(gd, chaosLord, player1.getId())).isFalse();
    }

    @Test
    @DisplayName("A non-creature permanent can't attack")
    void nonCreaturePermanentCannotAttack() {
        harness.addToBattlefield(player1, new Forest());
        Permanent forest = findPermanent(player1, "Forest");

        assertThat(als.canAttack(gd, forest, player1.getId())).isFalse();
    }

    @Test
    @DisplayName("CR 702.3b: a creature with defender can't attack")
    void defenderStopsAttacking() {
        Permanent wall = addCreatureReady(player1, new WallOfWood());

        assertThat(als.canAttack(gd, wall, player1.getId())).isFalse();
    }

    @Test
    @DisplayName("An aura granting \"can attack as though it didn't have defender\" lifts defender")
    void anAuraCanLiftDefender() {
        // Animate Wall: the enchanted Wall can attack as though it didn't have defender.
        Permanent wall = addCreatureReady(player1, new WallOfWood());
        Permanent animateWall = harness.addToBattlefieldAndReturn(player1, new AnimateWall());

        assertThat(als.canAttack(gd, wall, player1.getId())).isFalse();

        animateWall.setAttachedTo(wall.getId());
        assertThat(als.canAttack(gd, wall, player1.getId())).isTrue();
    }

    @Test
    @DisplayName("A board-wide permission lifts defender for every creature it matches")
    void aBoardWidePermissionCanLiftDefender() {
        // Rolling Stones: "Wall creatures can attack as though they didn't have defender."
        Permanent wall = addCreatureReady(player1, new WallOfWood());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        assertThat(als.canAttack(gd, wall, player1.getId())).isFalse();

        harness.addToBattlefield(player1, new RollingStones());

        assertThat(als.canAttack(gd, wall, player1.getId())).isTrue();
        assertThat(als.canAttack(gd, bears, player1.getId())).isTrue();
    }

    @Test
    @DisplayName("A temporary static grant lifts defender for the controller's creatures")
    void temporaryStaticGrantCanLiftDefender() {
        Permanent gargoyle = addCreatureReady(player1, new WakestoneGargoyle());
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThat(als.canAttack(gd, gargoyle, player1.getId())).isFalse();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(als.canAttack(gd, gargoyle, player1.getId())).isTrue();
    }

    @Test
    @DisplayName("The \"can't attack this turn\" flag stops attacking")
    void cantAttackThisTurnFlagStopsAttacking() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                new CantAttackEffect(), bears.getId(), Duration.UNTIL_END_OF_TURN));

        assertThat(als.canAttack(gd, bears, player1.getId())).isFalse();
    }

    @Test
    @DisplayName("A resolved \"creatures can't attack this turn\" rule also stops a creature entering afterwards")
    void resolvedCantAttackRuleCoversLaterCreatures() {
        var effect = GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                new CantAttackEffect(Subjects.controlledBy(Subjects.eachPlayer(), new PermanentIsCreaturePredicate())));
        StackEntry entry = TestStackDoor.triggered(new GrizzlyBears(), player2.getId(), "Test", List.of(effect),
                null, (UUID) null);
        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(GrantStaticEffectToPlayerEffectHandler.class)
                .resolve(gd, entry, effect));

        Permanent later = addCreatureReady(player1, new GrizzlyBears());

        assertThat(als.canAttack(gd, later, player1.getId())).isFalse();
    }

    @Test
    @DisplayName("A resolved \"creatures can't attack this turn\" stops every player's creatures from attacking")
    void globalCantAttackThisTurnRestrictionStopsAttacking() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent giant = addCreatureReady(player2, new HillGiant());
        var effect = GrantStaticEffectToPlayerEffect.untilEndOfTurn(new CantAttackEffect(Subjects.allCreatures()));
        StackEntry entry = TestStackDoor.triggered(new GrizzlyBears(), player2.getId(), "Test", List.of(effect),
                null, (UUID) null);
        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(GrantStaticEffectToPlayerEffectHandler.class)
                .resolve(gd, entry, effect));

        assertThat(als.canAttack(gd, bears, player1.getId())).isFalse();
        assertThat(als.canAttack(gd, giant, player2.getId())).isFalse();
    }

    @Test
    @DisplayName("An aura granting \"can't attack or block\" stops the enchanted creature attacking")
    void auraCantAttackOrBlockStopsAttacking() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent pacifism = harness.addToBattlefieldAndReturn(player1, new Pacifism());

        assertThat(als.canAttack(gd, bears, player1.getId())).isTrue();

        pacifism.setAttachedTo(bears.getId());
        assertThat(als.canAttack(gd, bears, player1.getId())).isFalse();
    }

    @Test
    @DisplayName("An aura granting \"can't attack\" leaves the enchanted creature able to block")
    void auraCantAttackLeavesBlockingAlone() {
        // Forced Worship stops attacking only, where Pacifism stops both.
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent forcedWorship = harness.addToBattlefieldAndReturn(player1, new ForcedWorship());
        forcedWorship.setAttachedTo(bears.getId());

        assertThat(als.canAttack(gd, bears, player1.getId())).isFalse();
        assertThat(bls.canBlock(gd, bears)).isTrue();
    }

    @Test
    @DisplayName("\"Can't attack or block unless equipped\" is gated on an attached Equipment")
    void equipmentRequirementGatesAttacking() {
        Permanent drone = addCreatureReady(player1, new TrainingDrone());
        Permanent scimitar = addCreatureReady(player1, new LeoninScimitar());

        // On the battlefield but attached to nothing — the requirement is not met.
        assertThat(als.canAttack(gd, drone, player1.getId())).isFalse();

        scimitar.setAttachedTo(drone.getId());
        assertThat(als.canAttack(gd, drone, player1.getId())).isTrue();

        scimitar.setAttachedTo(null);
        assertThat(als.canAttack(gd, drone, player1.getId())).isFalse();
    }

    @Test
    @DisplayName("CR 508.1c: \"can't attack unless …\" is re-evaluated against the current board")
    void cantAttackUnlessConditionGatesAttacking() {
        // Sea Serpent: "can't attack unless defending player controls an Island".
        Permanent serpent = addCreatureReady(player1, new SeaSerpent());
        harness.addToBattlefield(player1, new Island());

        // An Island its own controller owns is not one the *defending* player controls.
        assertThat(als.canAttack(gd, serpent, player1.getId())).isFalse();

        harness.addToBattlefield(player2, new Island());
        assertThat(als.canAttack(gd, serpent, player1.getId())).isTrue();
    }

    @Test
    @DisplayName("A board-wide \"can't attack or block\" restriction applies to matching creatures only")
    void globalCantAttackOrBlockRestrictionStopsAttacking() {
        // Light of Day: "Black creatures can't attack or block."
        Permanent zombies = addCreatureReady(player1, new ScatheZombies());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        assertThat(als.canAttack(gd, zombies, player1.getId())).isTrue();

        harness.addToBattlefield(player2, new LightOfDay());

        assertThat(als.canAttack(gd, zombies, player1.getId())).isFalse();
        assertThat(als.canAttack(gd, bears, player1.getId())).isTrue();
    }

    @Test
    void faceUpPlanarGlobalCantAttackOrBlockRestrictionStopsAttacking() {
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player1.getId();
        gd.planechase.faceUp.add(new PlanarObject(new HedronFieldsOfAgadeem(), gd.nextTimestamp()));

        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        PermanentGrants.setPowerBoost(gd, attacker, 5);

        assertThat(als.canAttack(gd, attacker, player1.getId())).isFalse();
    }

    @Test
    void faceDownSourceDoesNotApplyGlobalAttackRestriction() {
        Permanent zombies = addCreatureReady(player1, new ScatheZombies());
        Permanent light = harness.addToBattlefieldAndReturn(player2, new LightOfDay());
        light.setFaceDown(2, 2, Set.of(CardType.CREATURE));

        assertThat(als.canAttack(gd, zombies, player1.getId())).isTrue();
    }

    @Test
    @DisplayName("A board-wide \"can't attack unless …\" restriction reaches both players' creatures")
    void globalCantAttackUnlessRestrictionReachesBothSides() {
        // Stormtide Leviathan: "Creatures without flying or islandwalk can't attack."
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent drake = addCreatureReady(player1, new WindDrake());
        Permanent opposingBears = addCreatureReady(player2, new GrizzlyBears());

        harness.addToBattlefield(player2, new StormtideLeviathan());

        assertThat(als.canAttack(gd, bears, player1.getId())).isFalse();
        assertThat(als.canAttack(gd, drake, player1.getId())).isTrue();
        // The restriction is not controller-scoped — it binds its own controller's creatures too.
        assertThat(als.canAttack(gd, opposingBears, player2.getId())).isFalse();
    }

    @Test
    @DisplayName("A controller-scoped restriction binds only its own controller's creatures")
    void controllerScopedRestrictionSparesTheOpponent() {
        // Evil Eye of Orms-by-Gore: "Creatures you control other than Eyes can't attack."
        Permanent eye = addCreatureReady(player1, new EvilEyeOfOrmsByGore());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent opposingBears = addCreatureReady(player2, new GrizzlyBears());

        assertThat(als.canAttack(gd, eye, player1.getId())).isTrue();
        assertThat(als.canAttack(gd, bears, player1.getId())).isFalse();
        assertThat(als.canAttack(gd, opposingBears, player2.getId())).isTrue();
    }

    @Test
    @DisplayName("A power-threshold restriction tracks the amount it is written against")
    void powerThresholdRestrictionTracksItsDynamicAmount() {
        // Ensnaring Bridge: "Creatures with power greater than the number of cards in your hand
        // can't attack" — the threshold is its controller's hand, re-counted at declaration time.
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent wurm = addCreatureReady(player1, new CrawWurm());
        harness.addToBattlefield(player2, new EnsnaringBridge());

        harness.setHand(player2, List.of());
        assertThat(als.canAttack(gd, bears, player1.getId())).isFalse();
        assertThat(als.canAttack(gd, wurm, player1.getId())).isFalse();

        // Craw Wurm is power 6, Grizzly Bears power 2 — a hand of three lets only the smaller through.
        harness.setHand(player2, List.of(new Forest(), new Forest(), new Forest()));
        assertThat(als.canAttack(gd, bears, player1.getId())).isTrue();
        assertThat(als.canAttack(gd, wurm, player1.getId())).isFalse();
    }

    @Test
    @DisplayName("\"Other creatures can't attack this turn\" spares only the creature the spell targeted")
    void otherCreaturesCantAttackLockSparesOnlyTheExemptCreature() {
        Permanent spared = addCreatureReady(player1, new GrizzlyBears());
        Permanent other = addCreatureReady(player1, new HillGiant());

        assertThat(als.canAttack(gd, other, player1.getId())).isTrue();

        var effect = GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                new CantAttackEffect(Subjects.except(Subjects.allCreatures(), Subjects.targetDeclaredElsewhere())));
        StackEntry entry = TestStackDoor.triggered(new GrizzlyBears(), player2.getId(), "Test", List.of(effect),
                spared.getId(), (UUID) null);
        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(GrantStaticEffectToPlayerEffectHandler.class)
                .resolve(gd, entry, effect));

        assertThat(als.canAttack(gd, spared, player1.getId())).isTrue();
        assertThat(als.canAttack(gd, other, player1.getId())).isFalse();
    }

    @Test
    @DisplayName("Angelic Arbiter stops a player who cast a spell this turn from attacking at all")
    void castingASpellCanLockThePlayerOutOfAttacking() {
        addCreatureReady(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new AngelicArbiter());

        assertThat(als.isPlayerPreventedFromAttacking(gd, player1.getId())).isFalse();

        castEarlierThisTurn(gd, player1.getId(), new GrizzlyBears());

        assertThat(als.isPlayerPreventedFromAttacking(gd, player1.getId())).isTrue();
        // The restriction is the attacking player's own; their opponent is unaffected.
        assertThat(als.isPlayerPreventedFromAttacking(gd, player2.getId())).isFalse();
    }

    @Test
    @DisplayName("A defender-scoped restriction only bars attackers that fail its exemption")
    void defenderScopedRestrictionBarsNonExemptAttackers() {
        // Form of the Dragon: "Creatures without flying can't attack you."
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent drake = addCreatureReady(player1, new WindDrake());

        assertThat(als.canAttackDefender(gd, bears, player2.getId())).isTrue();

        harness.addToBattlefield(player2, new FormOfTheDragon());

        assertThat(als.canAttackDefender(gd, bears, player2.getId())).isFalse();
        assertThat(als.canAttackDefender(gd, drake, player2.getId())).isTrue();
        // The restriction protects only its controller — attacking its owner's opponent is fine.
        assertThat(als.canAttackDefender(gd, bears, player1.getId())).isTrue();
    }

    @Test
    @DisplayName("A conditional defender restriction applies only while its controller is monarch")
    void conditionalDefenderRestrictionTracksMonarch() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new QueenMotherRamonda());

        gd.monarchPlayerId = player2.getId();
        assertThat(als.canAttackDefender(gd, bears, player2.getId())).isFalse();

        gd.monarchPlayerId = player1.getId();
        assertThat(als.canAttackDefender(gd, bears, player2.getId())).isTrue();
    }

    @Test
    @DisplayName("A restriction that also covers planeswalkers is the only one a planeswalker feels")
    void onlyPlaneswalkerProtectingRestrictionsCoverPlaneswalkers() {
        // Form of the Dragon protects its controller alone; Sandwurm Convergence names
        // "you or planeswalkers you control", so only the latter shields the planeswalker.
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent chandra = harness.addToBattlefieldAndReturn(player2, new ChandraNalaar());
        harness.addToBattlefield(player2, new FormOfTheDragon());

        assertThat(als.canAttackDefender(gd, bears, player2.getId())).isFalse();
        assertThat(als.canAttackDefender(gd, bears, chandra.getId())).isTrue();
    }

    @Test
    @DisplayName("Sandwurm Convergence shields its controller's planeswalkers as well as its controller")
    void planeswalkerProtectingRestrictionCoversBoth() {
        Permanent drake = addCreatureReady(player1, new WindDrake());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent chandra = harness.addToBattlefieldAndReturn(player2, new ChandraNalaar());
        harness.addToBattlefield(player2, new SandwurmConvergence());

        assertThat(als.canAttackDefender(gd, drake, player2.getId())).isFalse();
        assertThat(als.canAttackDefender(gd, drake, chandra.getId())).isFalse();
        // Creatures without flying are exempt and may attack either.
        assertThat(als.canAttackDefender(gd, bears, player2.getId())).isTrue();
        assertThat(als.canAttackDefender(gd, bears, chandra.getId())).isTrue();
    }

    @Test
    @DisplayName("Attack requirements are counted, not just detected")
    void mustAttackRequirementsAreCounted() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent berserkers = addCreatureReady(player1, new BerserkersOfBloodRidge());

        assertThat(als.attackRequirements(gd, bears).size()).isZero();
        assertThat(als.attackRequirements(gd, berserkers).size()).isEqualTo(1);

        // A transient "must attack this turn" stacks with the printed requirement rather than
        // replacing it — CR 508.1d compares totals, so two requirements must outrank one.
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                new MustAttackEffect(), berserkers.getId(), Duration.UNTIL_END_OF_TURN));
        assertThat(als.attackRequirements(gd, berserkers).size()).isEqualTo(2);
    }

    @Test
    @DisplayName("Each resolved \"attacks this turn if able\" effect is its own requirement")
    void eachResolvedMustAttackEffectCounts() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                new MustAttackEffect(), bears.getId(), Duration.UNTIL_END_OF_TURN));
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                new MustAttackEffect(), bears.getId(), Duration.UNTIL_END_OF_TURN));

        // CR 508.1d counts requirements, and each effect that says the creature attacks if able is one.
        assertThat(als.attackRequirements(gd, bears).size()).isEqualTo(2);
    }

    @Test
    @DisplayName("A combat-scoped must-attack flag is counted")
    void combatScopedMustAttackRequirementIsCounted() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                new MustAttackEffect(), bears.getId(), Duration.UNTIL_END_OF_COMBAT));

        assertThat(als.attackRequirements(gd, bears).size()).isEqualTo(1);
    }

    @Test
    @DisplayName("A must-attack flag naming a thing that is no longer attackable stops counting")
    void directedMustAttackRequirementLapsesWhenItsTargetIsGone() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        FloatingContinuousEffect requirement = gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test",
                null, null, MustAttackEffect.target(player2.getId()), bears.getId(), Duration.UNTIL_END_OF_TURN));
        assertThat(als.attackRequirements(gd, bears).size()).isEqualTo(1);

        // A permanent id no living permanent carries — e.g. the planeswalker that imposed the
        // requirement has since left the battlefield.
        gd.endFloatingEffect(requirement);
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                MustAttackEffect.target(UUID.randomUUID()), bears.getId(), Duration.UNTIL_END_OF_TURN));
        assertThat(als.attackRequirements(gd, bears).size()).isZero();
    }

    @Test
    @DisplayName("Requirements imposed from off the creature are counted alongside its printed ones")
    void requirementsFromElsewhereAreCountedToo() {
        // Okk is a Goblin, so Goblin Assault's board-wide requirement finds it.
        Permanent okk = addCreatureReady(player1, new Okk());

        assertThat(als.attackRequirements(gd, okk).size()).isZero();

        harness.addToBattlefield(player2, new GoblinAssault());
        assertThat(als.attackRequirements(gd, okk).size()).isEqualTo(1);

        // A taunt adds a second requirement, but only while the taunter is attackable.
        FloatingCombatRules.taunt(gd, player2.getId(), player1.getId(), player2.getId());
        assertThat(als.attackRequirements(gd, okk).size()).isEqualTo(2);
    }

    @Test
    @DisplayName("A ban on one creature bound to its vow counter keeps it from attacking that player while it has one")
    void creatureBanBoundToACounterLastsWhileItHasOne() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        Permanent other = addCreatureReady(player2, new GrizzlyBears());
        bears.setCounterCount(com.github.laxika.magicalvibes.model.CounterType.VOW, 1);
        gd.addFloatingEffect(com.github.laxika.magicalvibes.service.effect.normalfx
                .CreaturesCantAttackControllerUntilNextTurnEffectHandler.banOn("test", null, player1.getId(),
                        bears.getId(), player1.getId(), true, Duration.PERMANENT,
                        new com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate(List.of(
                                new com.github.laxika.magicalvibes.model.filter.PermanentIsSpecificPermanentPredicate(
                                        bears.getId()),
                                new com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate(
                                        com.github.laxika.magicalvibes.model.CounterType.VOW, 0L)))));

        assertThat(als.canAttackDefender(gd, bears, player1.getId())).isFalse();
        assertThat(als.canAttackDefender(gd, other, player1.getId())).isTrue();

        bears.setCounterCount(com.github.laxika.magicalvibes.model.CounterType.VOW, 0);

        assertThat(als.canAttackDefender(gd, bears, player1.getId())).isTrue();
    }

    @Test
    @DisplayName("A ban protecting another player than its controller doesn't protect its controller")
    void creatureBanProtectsOnlyItsPlayer() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        gd.addFloatingEffect(com.github.laxika.magicalvibes.service.effect.normalfx
                .CreaturesCantAttackControllerUntilNextTurnEffectHandler.banOn("test", null, player1.getId(),
                        bears.getId(), player2.getId(), false, Duration.PERMANENT,
                        new com.github.laxika.magicalvibes.model.filter.PermanentIsSpecificPermanentPredicate(
                                bears.getId())));

        assertThat(als.canAttackDefender(gd, bears, player1.getId())).isTrue();
    }

    @Test
    @DisplayName("A floating rule over creatures your opponents control binds an opposing creature that arrives later")
    void floatingSetRequirementCoversLaterOpposingCreatures() {
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Kardur, Doomscourge", null, player1.getId(),
                new MustAttackEffect(Subjects.creaturesYourOpponentsControl()).attackingAPlayerOtherThanYouIfAble(),
                player1.getId(), Duration.UNTIL_YOUR_NEXT_TURN));
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        Permanent ownBears = addCreatureReady(player1, new GrizzlyBears());

        assertThat(als.attackRequirements(gd, bears).size()).isEqualTo(1);
        assertThat(als.attackRequirements(gd, ownBears).size()).isZero();
    }

    @Test
    @DisplayName("Attacking a player other than you is a second requirement, which attacking their planeswalker doesn't obey")
    void playerOtherThanYouRequirementIsNotObeyedByAPlaneswalker() {
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Maximum Carnage", null, player1.getId(),
                new MustAttackEffect(Subjects.allCreatures()).attackingAPlayerOtherThanYouIfAble(),
                player1.getId(), Duration.UNTIL_YOUR_NEXT_TURN));
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new ChandraNalaar());

        assertThat(attackRequirementCount(bears, planeswalker.getId())).isEqualTo(1);
        assertThat(attackRequirementCount(bears, player2.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("With no player other than you to attack, a creature may attack you")
    void playerOtherThanYouRequirementFallsBackToYou() {
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Maximum Carnage", null, player1.getId(),
                new MustAttackEffect(Subjects.allCreatures()).attackingAPlayerOtherThanYouIfAble(),
                player1.getId(), Duration.UNTIL_YOUR_NEXT_TURN));
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        assertThat(als.attackRequirements(gd, bears).size()).isEqualTo(1);
        assertThat(attackRequirementCount(bears, player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Goads by one player are one set of requirements whether static or resolved, goads by two players two")
    void goadsCountOncePerGoadingPlayer() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        for (int i = 0; i < 2; i++) {
            Permanent aura = harness.addToBattlefieldAndReturn(player2, new AcquiredMutation());
            aura.setAttachedTo(bears.getId());
        }
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, player2.getId(),
                new GoadTargetCreatureUntilNextTurnEffect(), bears.getId(), Duration.UNTIL_YOUR_NEXT_TURN));

        // The only other player goaded it, so it attacks if able and that's all.
        assertThat(als.attackRequirements(gd, bears).size()).isEqualTo(1);

        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, player1.getId(),
                new GoadTargetCreatureUntilNextTurnEffect(), bears.getId(), Duration.UNTIL_YOUR_NEXT_TURN));

        // Its own controller's goad: attacks if able, and attacks a player other than its controller.
        assertThat(als.attackRequirements(gd, bears).size()).isEqualTo(3);
    }

    @Test
    @DisplayName("\"Attacks a player each combat if able\" is a requirement attacking a planeswalker doesn't obey")
    void attacksAPlayerRequirementIsWeighedWithTheOthers() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new ChandraNalaar());
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, player2.getId(),
                new MustAttackPlayerEffect(), bears.getId(),
                Duration.UNTIL_END_OF_TURN));

        assertThat(attackRequirementCount(bears, player2.getId())).isEqualTo(1);
        assertThat(attackRequirementCount(bears, planeswalker.getId())).isZero();
    }

    @Test
    @DisplayName("A plain floating set requirement lets a creature attack a planeswalker")
    void plainSetRequirementAllowsAPlaneswalker() {
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("The Akroan War", null, player2.getId(),
                new MustAttackEffect(Subjects.creaturesYourOpponentsControl()), player2.getId(),
                Duration.UNTIL_YOUR_NEXT_TURN));
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new ChandraNalaar());

        assertThat(attackRequirementCount(bears, planeswalker.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("A floating requirement can force a creature to attack a specific player")
    void floatingSpecificAttackRequirementUsesItsPlayerTarget() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new ChandraNalaar());
        var requirement = MustAttackEffect.target(player2.getId());
        gd.addFloatingEffect(new FloatingContinuousEffect(
                UUID.randomUUID(), "Silver Surfer, Galactus's Herald", null, player1.getId(), requirement,
                bears.getId(), null, null, Duration.UNTIL_END_OF_YOUR_NEXT_TURN, 0));

        assertThat(als.attackRequirements(gd, bears).stream().filter(targets -> !targets.isEmpty()).toList()).containsExactly(Set.of(player2.getId()));
        assertThat(attackRequirementCount(bears, player2.getId())).isEqualTo(1);
        assertThat(attackRequirementCount(bears, planeswalker.getId())).isZero();
    }

    @Test
    @DisplayName("A taunt's requirement names the player its creatures must attack and counts only for an attack on them")
    void tauntRequirementCountsOnlyForAnAttackOnItsPlayer() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new ChandraNalaar());

        FloatingCombatRules.taunt(gd, player2.getId(), player1.getId(), player2.getId());

        assertThat(als.attackRequirements(gd, bears).stream().filter(targets -> !targets.isEmpty()).toList()).containsExactly(Set.of(player2.getId()));
        assertThat(attackRequirementCount(bears, player2.getId())).isEqualTo(1);
        assertThat(attackRequirementCount(bears, planeswalker.getId())).isZero();
    }

    @Test
    @DisplayName("A floating \"creatures your opponents control attack\" rule is judged from its controller and binds creatures arriving later")
    void floatingSetRequirementIsJudgedFromItsControllerAndBindsLaterCreatures() {
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("test", null, player1.getId(),
                new MustAttackEffect(Subjects.creaturesYourOpponentsControl()), player1.getId(),
                Duration.UNTIL_END_OF_TURN));

        Permanent ownBears = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentBears = addCreatureReady(player2, new GrizzlyBears());

        assertThat(als.attackRequirements(gd, ownBears).size()).isZero();
        assertThat(als.attackRequirements(gd, opponentBears).size()).isEqualTo(1);
    }

    @Test
    @DisplayName("A floating requirement on one creature binds only that creature")
    void floatingRequirementOnAPermanentBindsOnlyThatCreature() {
        Permanent forced = addCreatureReady(player1, new GrizzlyBears());
        Permanent other = addCreatureReady(player1, new GrizzlyBears());

        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, player2.getId(),
                new MustAttackEffect(), forced.getId(), Duration.UNTIL_END_OF_TURN));

        assertThat(als.attackRequirements(gd, forced).size()).isEqualTo(1);
        assertThat(als.attackRequirements(gd, other).size()).isZero();
        assertThat(als.attackRequirements(gd, forced).stream().filter(targets -> !targets.isEmpty()).toList()).isEmpty();
    }

    @Test
    @DisplayName("A source-relative matcher only forces the source controller's other matching creatures")
    void sourceRelativeMatcherIsScopedToTheSourceController() {
        // Goblin Rabblemaster's matcher is "other Goblin creatures you control", so it must see the
        // source permanent's card id and controller when it is evaluated.
        Permanent ownGoblin = addCreatureReady(player1, new Okk());
        Permanent opponentGoblin = addCreatureReady(player2, new Okk());
        Permanent rabblemaster = harness.addToBattlefieldAndReturn(player1, new GoblinRabblemaster());

        assertThat(als.attackRequirements(gd, ownGoblin).size()).isEqualTo(1);
        assertThat(als.attackRequirements(gd, opponentGoblin).size()).isZero();
        assertThat(als.attackRequirements(gd, rabblemaster).size()).isZero();
    }

    @Test
    @DisplayName("A curse on the controller makes every creature they control a forced attacker")
    void aCurseOnTheControllerCountsForTheirCreatures() {
        // Curse of the Nightly Hunt enchants a player, not a creature.
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent curse = harness.addToBattlefieldAndReturn(player2, new CurseOfTheNightlyHunt());

        assertThat(als.attackRequirements(gd, bears).size()).isZero();

        curse.setAttachedTo(player1.getId());
        assertThat(als.attackRequirements(gd, bears).size()).isEqualTo(1);
    }

    @Test
    @DisplayName("The defending player is always a legal attack target")
    void defendingPlayerIsAValidAttackTarget() {
        assertThat(als.getValidAttackTargetIds(gd, player1.getId())).contains(player2.getId());
        assertThat(als.buildAvailableTargets(gd, player1.getId()))
                .anyMatch(target -> target.id().equals(player2.getId()) && target.isPlayer());
    }

    @Test
    @DisplayName("CR 508.1b: the defending player's planeswalkers are attack targets too")
    void defendingPlaneswalkersAreValidAttackTargets() {
        Permanent chandra = harness.addToBattlefieldAndReturn(player2, new ChandraNalaar());
        // A permanent the attacking player controls is never one of their own attack targets.
        harness.addToBattlefield(player1, new ChandraNalaar());

        assertThat(als.getValidAttackTargetIds(gd, player1.getId()))
                .containsExactlyInAnyOrder(player2.getId(), chandra.getId());
        assertThat(als.buildAvailableTargets(gd, player1.getId()))
                .anyMatch(target -> target.id().equals(chandra.getId()) && !target.isPlayer());
    }

    @Test
    @DisplayName("Each \"attacks a player each combat if able\" effect on a creature is a requirement of its own")
    void eachAttacksAPlayerEffectCounts() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        for (int i = 0; i < 2; i++) {
            gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, player2.getId(),
                    new MustAttackPlayerEffect(), bears.getId(), Duration.UNTIL_END_OF_TURN));
        }

        assertThat(attackRequirementCount(bears, player2.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("A creature bound by a rule on it, a rule over a set and its own ability has three attack requirements, not more")
    void requirementsOfEachFloatShapeCountOnce() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, player2.getId(),
                new MustAttackEffect(), bears.getId(), Duration.UNTIL_END_OF_TURN));
        assertThat(als.attackRequirements(gd, bears).size()).isEqualTo(1);

        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("test", null, player2.getId(),
                new MustAttackEffect(Subjects.creaturesYourOpponentsControl()), player2.getId(),
                Duration.UNTIL_END_OF_TURN));
        assertThat(als.attackRequirements(gd, bears).size()).isEqualTo(2);

        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, player2.getId(),
                new GrantEffectEffect(new MustAttackEffect(), Subjects.target()), bears.getId(),
                Duration.UNTIL_END_OF_TURN));
        assertThat(als.attackRequirements(gd, bears).size()).isEqualTo(3);
    }

    @Test
    @DisplayName("\"Creatures your opponents control can't attack\" stops one that arrives later, not the caster's, with no source left")
    void floatedCantAttackRuleIsJudgedFromItsController() {
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("test", null, player2.getId(),
                new CantAttackEffect(Subjects.controlledBy(Subjects.eachPlayer(),
                        new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate()))),
                player2.getId(), Duration.UNTIL_END_OF_TURN));

        Permanent later = addCreatureReady(player1, new GrizzlyBears());
        Permanent casters = addCreatureReady(player2, new HillGiant());

        assertThat(als.canAttack(gd, later, player1.getId())).isFalse();
        assertThat(als.canAttack(gd, casters, player2.getId())).isTrue();
    }

    /** How many requirements {@code creature} obeys by attacking {@code targetId} (CR 508.1d). */
    private int attackRequirementCount(Permanent creature, UUID targetId) {
        return (int) als.attackRequirements(gd, creature).stream()
                .filter(targets -> targets.isEmpty() || targets.contains(targetId)).count();
    }
}
