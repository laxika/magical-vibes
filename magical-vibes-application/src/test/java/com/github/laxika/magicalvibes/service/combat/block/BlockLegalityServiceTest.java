package com.github.laxika.magicalvibes.service.combat.block;

import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.combat.CombatHelper;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedIfDefenderControlsMatchingPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedByCreaturesMatchingPredicateEffect;
import com.github.laxika.magicalvibes.model.effect.CanBeBlockedOnlyByFilterEffect;
import com.github.laxika.magicalvibes.model.effect.BlockabilityRestrictionEffect;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;

import com.github.laxika.magicalvibes.cards.a.AesthirGlider;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HedronFieldsOfAgadeem;
import com.github.laxika.magicalvibes.cards.l.LeoninScimitar;
import com.github.laxika.magicalvibes.cards.l.LightOfDay;
import com.github.laxika.magicalvibes.cards.m.MaraudingBoneslasher;
import com.github.laxika.magicalvibes.cards.m.MasakoTheHumorless;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.s.ScatheZombies;
import com.github.laxika.magicalvibes.cards.t.TrainingDrone;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Spec for {@link BlockLegalityService#canBlock}, the creature-level half of declare-blockers
 * legality (CR 509.1a): may this permanent be declared as a blocker at all, independent of which
 * attacker it would block. The attacker-dependent half lives in {@link BlockLegalityContextTest}.
 *
 * <p>Each test pins one clause of the gate, so a clause that silently stops being consulted fails
 * here rather than only surfacing as a wrong list of offered blockers deep inside
 * {@code CombatBlockService.getBlockableCreatureIndices} or the AI's blocker search.
 */
@CardUsed({
        AesthirGlider.class,
        Forest.class,
        GrizzlyBears.class,
        HedronFieldsOfAgadeem.class,
        LeoninScimitar.class,
        LightOfDay.class,
        MaraudingBoneslasher.class,
        MasakoTheHumorless.class,
        Pacifism.class,
        ScatheZombies.class,
        TrainingDrone.class
})
class BlockLegalityServiceTest extends BaseCardTest {
    @Test
    void globalBlockRestrictionStopsWhenItsSourceLosesAbilities() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new LightOfDay());
        var card = new com.github.laxika.magicalvibes.model.Card();
        card.setType(com.github.laxika.magicalvibes.model.CardType.CREATURE);
        card.setColor(com.github.laxika.magicalvibes.model.CardColor.BLACK);
        card.setPower(2);
        card.setToughness(2);
        Permanent creature = harness.addToBattlefieldAndReturn(player2, card);
        assertThat(bls.canBlock(gd, creature)).isFalse();

        PermanentGrants.loseAllAbilitiesUntilEndOfTurn(gd, source);

        assertThat(bls.canBlock(gd, creature)).isTrue();
    }

    @Test
    @DisplayName("An untapped creature can block")
    void untappedCreatureCanBlock() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        assertThat(bls.canBlock(gd, bears)).isTrue();
    }

    @Test
    @DisplayName("A tapped creature can't block")
    void tappedCreatureCannotBlock() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        bears.tap();

        assertThat(bls.canBlock(gd, bears)).isFalse();
    }

    @Test
    @DisplayName("Masako lets tapped creatures her controller controls block")
    void masakoLetsControlledTappedCreatureBlock() {
        harness.addToBattlefield(player2, new MasakoTheHumorless());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        bears.tap();

        assertThat(bls.canBlock(gd, bears)).isTrue();
    }

    @Test
    @DisplayName("Masako does not let an opponent's tapped creature block")
    void masakoDoesNotAffectOpponentsTappedCreature() {
        harness.addToBattlefield(player1, new MasakoTheHumorless());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        bears.tap();

        assertThat(bls.canBlock(gd, bears)).isFalse();
    }

    @Test
    @DisplayName("CR 302.6: summoning sickness does not stop a creature from blocking")
    void summoningSickCreatureCanBlock() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        Permanent bears = findPermanent(player2, "Grizzly Bears");
        assertThat(bears.isSummoningSick()).isTrue();

        assertThat(bls.canBlock(gd, bears)).isTrue();
    }

    @Test
    @DisplayName("A non-creature permanent can't block")
    void nonCreaturePermanentCannotBlock() {
        harness.addToBattlefield(player2, new Forest());
        Permanent forest = findPermanent(player2, "Forest");

        assertThat(bls.canBlock(gd, forest)).isFalse();
    }

    @Test
    @DisplayName("The \"can't block this turn\" flag stops blocking")
    void cantBlockThisTurnFlagStopsBlocking() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                new CantBlockEffect(), bears.getId(), Duration.UNTIL_END_OF_TURN));

        assertThat(bls.canBlock(gd, bears)).isFalse();
    }

    @Test
    @DisplayName("A printed \"can't block\" static stops blocking")
    void staticCantBlockStopsBlocking() {
        Permanent glider = addCreatureReady(player2, new AesthirGlider());

        assertThat(bls.canBlock(gd, glider)).isFalse();
    }

    @Test
    @DisplayName("A face-down creature does not have its printed can't-block restriction")
    void faceDownCreatureCanBlockDespitePrintedRestriction() {
        Permanent glider = addCreatureReady(player2, new AesthirGlider());
        glider.setFaceDown(2, 2, Set.of(CardType.CREATURE));

        assertThat(bls.canBlock(gd, glider)).isTrue();
    }

    @Test
    @DisplayName("An aura granting \"can't attack or block\" stops the enchanted creature blocking")
    void auraCantAttackOrBlockStopsBlocking() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        Permanent pacifism = harness.addToBattlefieldAndReturn(player2, new Pacifism());

        assertThat(bls.canBlock(gd, bears)).isTrue();

        pacifism.setAttachedTo(bears.getId());
        assertThat(bls.canBlock(gd, bears)).isFalse();
    }

    @Test
    @DisplayName("\"Can't attack or block unless equipped\" is gated on an attached Equipment")
    void equipmentRequirementGatesBlocking() {
        Permanent drone = addCreatureReady(player2, new TrainingDrone());
        Permanent scimitar = addCreatureReady(player2, new LeoninScimitar());

        // On the battlefield but attached to nothing — the requirement is not met.
        assertThat(bls.canBlock(gd, drone)).isFalse();

        scimitar.setAttachedTo(drone.getId());
        assertThat(bls.canBlock(gd, drone)).isTrue();

        scimitar.setAttachedTo(null);
        assertThat(bls.canBlock(gd, drone)).isFalse();
    }

    @Test
    @DisplayName("\"Can't block unless …\" is re-evaluated against the current board")
    void cantBlockUnlessConditionGatesBlocking() {
        // Marauding Boneslasher: "can't block unless you control another Zombie". It is itself a
        // Zombie, so the condition turns on the *other* Zombie and not on its own subtypes.
        Permanent boneslasher = addCreatureReady(player2, new MaraudingBoneslasher());

        assertThat(bls.canBlock(gd, boneslasher)).isFalse();

        // A Zombie the opponent controls is not one "you control".
        addCreatureReady(player1, new ScatheZombies());
        assertThat(bls.canBlock(gd, boneslasher)).isFalse();

        addCreatureReady(player2, new ScatheZombies());
        assertThat(bls.canBlock(gd, boneslasher)).isTrue();
    }

    @Test
    @DisplayName("A board-wide \"can't attack or block\" restriction applies to matching creatures only")
    void globalCantAttackOrBlockRestrictionStopsBlocking() {
        // Light of Day: "Black creatures can't attack or block."
        Permanent zombies = addCreatureReady(player2, new ScatheZombies());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        assertThat(bls.canBlock(gd, zombies)).isTrue();

        harness.addToBattlefield(player1, new LightOfDay());

        assertThat(bls.canBlock(gd, zombies)).isFalse();
        assertThat(bls.canBlock(gd, bears)).isTrue();
    }

    @Test
    void faceUpPlanarGlobalCantAttackOrBlockRestrictionStopsBlocking() {
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player1.getId();
        gd.planechase.faceUp.add(new PlanarObject(new HedronFieldsOfAgadeem(), gd.nextTimestamp()));

        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        PermanentGrants.setPowerBoost(gd, blocker, 5);

        assertThat(bls.canBlock(gd, blocker)).isFalse();
    }

    @Test
    @DisplayName("A shared context answers each creature on its own merits")
    void sharedContextMatchesSingleUseChecksForEveryCreature() {
        // One creature per reason the gate can refuse, plus two Grizzly Bears that differ only in
        // being tapped — so a cache keyed on anything but the permanent's own id shows up here.
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        Permanent tappedBears = addCreatureReady(player2, new GrizzlyBears());
        tappedBears.tap();
        Permanent glider = addCreatureReady(player2, new AesthirGlider());
        Permanent drone = addCreatureReady(player2, new TrainingDrone());
        Permanent zombies = addCreatureReady(player2, new ScatheZombies());
        harness.addToBattlefield(player1, new LightOfDay());

        List<Permanent> battlefield = gd.playerBattlefields.get(player2.getId());
        BlockLegalityContext context = bls.createBlockLegalityContext(gd, battlefield);
        for (Permanent creature : battlefield) {
            assertThat(bls.canBlock(context, creature))
                    .describedAs(creature.getCard().getName())
                    .isEqualTo(bls.canBlock(gd, creature));
        }

        assertThat(bls.canBlock(context, bears)).isTrue();
        assertThat(bls.canBlock(context, tappedBears)).isFalse();
        assertThat(bls.canBlock(context, glider)).isFalse();
        assertThat(bls.canBlock(context, drone)).isFalse();
        assertThat(bls.canBlock(context, zombies)).isFalse();
    }

    @Test
    @DisplayName("A resolved \"can't be blocked except by\" rule limits the blockers, even after the attacker loses all abilities")
    void resolvedOnlyByRuleLimitsBlockers() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent zombies = addCreatureReady(player2, new ScatheZombies());
        Permanent glider = addCreatureReady(player2, new TrainingDrone());
        rule(attacker, new CanBeBlockedOnlyByFilterEffect(new PermanentIsArtifactPredicate(), "artifact creatures"));
        PermanentGrants.loseAllAbilitiesUntilEndOfTurn(gd, attacker);

        List<Permanent> defenders = gd.playerBattlefields.get(player2.getId());
        assertThat(bls.getBlockingIllegalityReason(bls.createBlockLegalityContext(gd, defenders), zombies, attacker).orElseThrow().renderPublic())
                .contains("artifact creatures");
        assertThat(bls.getBlockingIllegalityReason(bls.createBlockLegalityContext(gd, defenders), glider, attacker)
                .filter(reason -> reason.renderPublic().contains("artifact creatures"))).isEmpty();
    }

    @Test
    @DisplayName("A resolved \"can't be blocked by creatures with greater power\" rule compares with the attacker's power as blockers are declared")
    void resolvedPowerRuleReadsTheAttackersPower() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        rule(attacker, new CantBeBlockedByCreaturesMatchingPredicateEffect(
                new PermanentNotPredicate(new PermanentPowerAtMostSourcePowerPredicate())));
        List<Permanent> defenders = gd.playerBattlefields.get(player2.getId());

        assertThat(bls.canBlockAttacker(gd, blocker, attacker, defenders)).isTrue();

        gd.addPowerToughnessBoost("test", blocker, 1, 0);

        assertThat(bls.canBlockAttacker(gd, blocker, attacker, defenders)).isFalse();
    }

    @Test
    @DisplayName("A resolved \"can't be blocked as long as defending player controls a land\" rule is judged with the board")
    void resolvedDefenderRuleReadsTheDefendersBoard() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        rule(attacker, new CantBeBlockedIfDefenderControlsMatchingPermanentEffect(new PermanentIsLandPredicate()));
        List<Permanent> defenders = gd.playerBattlefields.get(player2.getId());

        assertThat(bls.canBlockAttacker(gd, blocker, attacker, defenders)).isTrue();
        assertThat(unblockableByDefender(attacker, defenders)).isFalse();

        harness.addToBattlefield(player2, new Forest());

        assertThat(bls.canBlockAttacker(gd, blocker, attacker, defenders)).isFalse();
        assertThat(unblockableByDefender(attacker, defenders)).isTrue();
    }

    private boolean unblockableByDefender(Permanent attacker, List<Permanent> defenders) {
        return CombatHelper.isCantBeBlockedDueToDefenderCondition(gqs, new PredicateEvaluationService(gqs), gd,
                attacker, defenders);
    }

    private void rule(Permanent creature, BlockabilityRestrictionEffect rule) {
        gd.addEffectOnPermanent("test", null, player1.getId(), rule, creature.getId(), Duration.UNTIL_END_OF_TURN);
    }

    @Test
    @DisplayName("\"Creatures your opponents control can't block\" stops one that arrives later, not the caster's, whatever abilities it lost")
    void floatedRuleOverASetStopsLaterCreatures() {
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("test", null, player1.getId(),
                new CantBlockEffect(Subjects.controlledBy(Subjects.eachPlayer(),
                        new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate()))),
                player1.getId(), Duration.UNTIL_END_OF_TURN));

        Permanent later = addCreatureReady(player2, new GrizzlyBears());
        Permanent own = addCreatureReady(player1, new GrizzlyBears());
        PermanentGrants.loseAllAbilitiesUntilEndOfTurn(gd, later);

        assertThat(bls.canBlock(gd, later)).isFalse();
        assertThat(bls.canBlock(gd, own)).isTrue();
    }
}
