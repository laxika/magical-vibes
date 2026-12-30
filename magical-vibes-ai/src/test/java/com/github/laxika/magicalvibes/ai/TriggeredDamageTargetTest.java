package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.d.DressDown;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LeylineOfSanctity;
import com.github.laxika.magicalvibes.cards.p.PhyrexianVindicator;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** What the AIs aim the damage of a triggered ability at, through the engine. */
@CardUsed({PhyrexianVindicator.class, Shock.class, GrizzlyBears.class})
class TriggeredDamageTargetTest extends HardAiDecisionEngineTestSupport {

    private Player human;
    private Player aiPlayer;
    private Permanent aiVindicator;

    @BeforeEach
    void setUpVindicator() {
        human = player2;
        aiPlayer = player1;
        harness.forceActivePlayer(human);
        aiVindicator = harness.addToBattlefieldAndReturn(aiPlayer, new PhyrexianVindicator());
        harness.setLife(human, 20);
        harness.setLife(aiPlayer, 20);
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    @DisplayName("The AI deals the damage its Vindicator prevented to the opponent, not to their Vindicator or its own creature")
    void aimsAtTheOpponentRatherThanAVindicator(Difficulty difficulty) {
        harness.addToBattlefield(human, new PhyrexianVindicator());
        Permanent ownBears = harness.addToBattlefieldAndReturn(aiPlayer, new GrizzlyBears());

        shockTheAisVindicator(difficulty);

        assertThat(gd.playerLifeTotals.get(human.getId())).isEqualTo(18);
        assertThat(gd.playerLifeTotals.get(aiPlayer.getId())).isEqualTo(20);
        assertThat(gd.playerBattlefields.get(aiPlayer.getId())).contains(ownBears);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    @DisplayName("The AI aims at a weaker creature that damage kills before a Vindicator")
    void aimsAtACreatureDamageHurts(Difficulty difficulty) {
        harness.addToBattlefield(human, new PhyrexianVindicator());
        Permanent bears = harness.addToBattlefieldAndReturn(human, new GrizzlyBears());

        shockTheAisVindicator(difficulty);

        assertThat(gd.playerBattlefields.get(human.getId())).doesNotContain(bears);
        assertThat(gd.playerLifeTotals.get(human.getId())).isEqualTo(20);
        assertThat(gd.stack).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    @CardUsed(LeylineOfSanctity.class)
    @DisplayName("With the opponent hexproof, the AI breaks the loop by taking the damage rather than aiming at a Vindicator")
    void takesTheDamageRatherThanLoop(Difficulty difficulty) {
        harness.addToBattlefield(human, new PhyrexianVindicator());
        harness.addToBattlefield(human, new LeylineOfSanctity());
        harness.addToBattlefield(aiPlayer, new PhyrexianVindicator());

        shockTheAisVindicator(difficulty);

        assertThat(gd.playerLifeTotals.get(aiPlayer.getId())).isEqualTo(18);
        assertThat(gd.playerLifeTotals.get(human.getId())).isEqualTo(20);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    @CardUsed(DressDown.class)
    @DisplayName("The AI aims at a Vindicator that lost its abilities, as damage hurts it")
    void aimsAtAVindicatorWithoutAbilities(Difficulty difficulty) {
        Permanent vindicator = harness.addToBattlefieldAndReturn(human, new PhyrexianVindicator());
        castShockAtTheAisVindicator();
        harness.addToBattlefield(human, new DressDown());

        answer(difficulty);

        assertThat(vindicator.getMarkedDamage()).isEqualTo(2);
        assertThat(gd.playerLifeTotals.get(human.getId())).isEqualTo(20);
    }

    private void shockTheAisVindicator(Difficulty difficulty) {
        castShockAtTheAisVindicator();
        answer(difficulty);
    }

    private void castShockAtTheAisVindicator() {
        harness.setHand(human, List.of(new Shock()));
        harness.addMana(human, ManaColor.RED, 1);
        harness.castInstant(human, 0, aiVindicator.getId());
        harness.passBothPriorities();
    }

    private void answer(Difficulty difficulty) {
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).playerId())
                .isEqualTo(aiPlayer.getId());
        createAi(difficulty, harness.getGameService()).handleEvent(AiDecisionKind.INTERACTION);
        harness.passBothPriorities();
    }
}
