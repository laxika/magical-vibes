package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.Blink;
import com.github.laxika.magicalvibes.cards.c.CybermanPatrol;
import com.github.laxika.magicalvibes.cards.e.EnchantedEvening;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.service.planar.PlanechaseService;
import com.github.laxika.magicalvibes.service.turn.StepTriggerService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.model.Permanent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AplanMortarium.class, AshcoatBear.class, Blink.class, CybermanPatrol.class, EnchantedEvening.class,
        GrizzlyBears.class})
class AplanMortariumTest extends BaseCardTest {

    private PlanechaseService planar;
    private PlanarObject source;

    @BeforeEach
    void preparePlane() {
        planar = GameTestEngineContext.get().getBean(PlanechaseService.class);
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player1.getId();
        source = new PlanarObject(new AplanMortarium(), gd.nextTimestamp());
        gd.planechase.faceUp.add(source);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("Each upkeep adds an exposure counter, then its controller loses life equal to the total")
    void upkeepAddsExposureCounterAndControllerLosesLifeEqualToTotal() {
        harness.setLife(player1, 20);
        StepTriggerService steps = GameTestEngineContext.get().getBean(StepTriggerService.class);

        triggerUpkeep(steps);
        assertThat(source.getCounters()).containsEntry(CounterType.EXPOSURE, 1);
        assertThat(gd.getLife(player1.getId())).isEqualTo(19);

        triggerUpkeep(steps);
        assertThat(source.getCounters()).containsEntry(CounterType.EXPOSURE, 2);
        assertThat(gd.getLife(player1.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("On the other player's upkeep that player controls the plane and loses the life")
    void otherPlayersUpkeepMakesThatPlayerLoseLife() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        source.getCounters().put(CounterType.EXPOSURE, 2);
        harness.forceActivePlayer(player2);
        harness.clearPriorityPassed();

        triggerUpkeep(GameTestEngineContext.get().getBean(StepTriggerService.class));

        assertThat(source.getCounters()).containsEntry(CounterType.EXPOSURE, 3);
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Chaos creates two Alien Angels that stop being creatures when an opponent casts a creature spell")
    void chaosCreatesTwoAlienAngelTokensWithTheSpellCastAbility() {
        List<Permanent> tokens = createTokens();
        assertThat(tokens).hasSize(2);
        assertThat(tokens).allSatisfy(token -> {
            assertThat(gqs.isCreature(gd, token)).isTrue();
            assertThat(gqs.isArtifact(gd, token)).isTrue();
            assertThat(gqs.hasKeyword(gd, token, Keyword.FIRST_STRIKE)).isTrue();
            assertThat(gqs.hasKeyword(gd, token, Keyword.VIGILANCE)).isTrue();
        });

        startMainPhaseOfPlayer2();
        harness.castFromHand(player2, new GrizzlyBears(), "{1}{G}");
        resolveAllTriggers();

        assertThat(tokens).allSatisfy(token -> {
            assertThat(gqs.isCreature(gd, token)).isFalse();
            assertThat(gqs.isArtifact(gd, token)).isTrue();
        });
    }

    @Test
    @DisplayName("The tokens lose Alien and Angel while they aren't creatures and regain them as the turn ends")
    void tokensLoseCreatureTypesUntilEndOfTurn() {
        List<Permanent> tokens = createTokens();
        startMainPhaseOfPlayer2();
        harness.castFromHand(player2, new CybermanPatrol(), "{2}");
        resolveAllTriggers();

        assertThat(tokens).hasSize(2).allSatisfy(token -> {
            assertThat(gqs.isCreature(gd, token)).isFalse();
            assertThat(gqs.hasEffectiveSubtype(gd, token, CardSubtype.ALIEN)).isFalse();
            assertThat(gqs.hasEffectiveSubtype(gd, token, CardSubtype.ANGEL)).isFalse();
        });

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(tokens).allSatisfy(token -> {
            assertThat(gqs.isCreature(gd, token)).isTrue();
            assertThat(gqs.hasEffectiveSubtype(gd, token, CardSubtype.ALIEN)).isTrue();
            assertThat(gqs.hasEffectiveSubtype(gd, token, CardSubtype.ANGEL)).isTrue();
        });
    }

    @Test
    @DisplayName("A token that stops being a creature keeps the other card types it has gained")
    void tokensKeepOtherCardTypes() {
        List<Permanent> tokens = createTokens();
        harness.addToBattlefield(player1, new EnchantedEvening());
        assertThat(tokens).hasSize(2).allSatisfy(token -> assertThat(gqs.isEnchantment(gd, token)).isTrue());
        startMainPhaseOfPlayer2();

        harness.castFromHand(player2, new CybermanPatrol(), "{2}");
        resolveAllTriggers();

        assertThat(tokens).allSatisfy(token -> {
            assertThat(gqs.isCreature(gd, token)).isFalse();
            assertThat(gqs.isArtifact(gd, token)).isTrue();
            assertThat(gqs.isEnchantment(gd, token)).isTrue();
        });
    }

    @Test
    @DisplayName("An attacking token is removed from combat when an opponent casts a creature spell with flash")
    void attackingTokenIsRemovedFromCombat() {
        Permanent attacker = createTokens().getFirst();
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        attacker.setAttacking(true);
        attacker.setAttackTarget(player2.getId());

        harness.castFromHand(player2, new AshcoatBear(), "{1}{G}");
        assertThat(gd.stack).hasSize(3);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, attacker)).isFalse();
        assertThat(attacker.isAttacking()).isFalse();
    }

    @Test
    @DisplayName("A creature spell cast by the tokens' controller doesn't trigger them")
    void controllersCreatureSpellDoesNotTrigger() {
        List<Permanent> tokens = createTokens();
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromHand(player1, new CybermanPatrol(), "{2}");

        assertThat(gd.stack).hasSize(1);
        assertThat(tokens).hasSize(2).allSatisfy(token -> assertThat(gqs.isCreature(gd, token)).isTrue());
    }

    @Test
    @DisplayName("An opponent's noncreature spell doesn't trigger the tokens")
    void opponentsNoncreatureSpellDoesNotTrigger() {
        List<Permanent> tokens = createTokens();
        startMainPhaseOfPlayer2();

        harness.castFromHand(player2, new Blink(), "{2}{U}{B}");

        assertThat(gd.stack).hasSize(1);
        assertThat(tokens).hasSize(2).allSatisfy(token -> assertThat(gqs.isCreature(gd, token)).isTrue());
    }

    private List<Permanent> createTokens() {
        harness.inMutationScope(() -> planar.chaos(gd));
        harness.passBothPriorities();
        return findPermanents(player1, "Alien Angel");
    }

    private void startMainPhaseOfPlayer2() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private void triggerUpkeep(StepTriggerService steps) {
        harness.inMutationScope(() -> steps.handleUpkeepTriggers(gd));
        harness.passBothPriorities();
    }
}
