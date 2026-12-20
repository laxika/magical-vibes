package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationSource;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * {@link AbilityActivationPipeline#canActivate}: whether an ability of a card in exile could be activated now, asked
 * with the activation's own checks (who may activate it, prohibitions, timing, use limits, a target existing, its costs
 * and its total mana cost) without paying anything, and the exile cards the client is offered from it.
 */
class ExileAbilityDryRunTest extends BaseCardTest {

    private AbilityActivationPipeline pipeline;

    @BeforeEach
    void setUpPipeline() {
        pipeline = GameTestEngineContext.get().getBean(AbilityActivationPipeline.class);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Nested
    @DisplayName("Dry run")
    class DryRun {

        @Test
        @DisplayName("Answers yes for a payable ability and pays, records and puts nothing on the stack")
        void payableAbilityIsActivatableWithoutSideEffects() {
            Card relic = exileCardWith(oncePerTurnDraw());
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            boolean activatable = pipeline.canActivate(gd, player1.getId(), new ActivationSource.InExile(relic.getId()),
                    0, gd.playerManaPools.get(player1.getId()));

            assertThat(activatable).isTrue();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
            assertThat(gd.stack).isEmpty();
            assertThat(pipeline.canActivate(gd, player1.getId(), new ActivationSource.InExile(relic.getId()),
                    0, gd.playerManaPools.get(player1.getId()))).isTrue();
        }

        @Test
        @DisplayName("Judges the mana against the pool it is given, not the player's pool")
        void judgesManaAgainstTheGivenPool() {
            Card relic = exileCardWith(oncePerTurnDraw());
            ManaPool hypothetical = new ManaPool();
            hypothetical.add(ManaColor.COLORLESS, 1);

            assertThat(pipeline.canActivate(gd, player1.getId(), new ActivationSource.InExile(relic.getId()),
                    0, new ManaPool())).isFalse();
            assertThat(pipeline.canActivate(gd, player1.getId(), new ActivationSource.InExile(relic.getId()),
                    0, hypothetical)).isTrue();
        }

        @Test
        @DisplayName("Answers no once the ability's activations this turn are used up")
        void refusesOnceTheLimitIsUsedUp() {
            Card relic = exileCardWith(oncePerTurnDraw());
            harness.addMana(player1, ManaColor.COLORLESS, 1);
            harness.activateExileAbility(player1, relic.getId());
            harness.passBothPriorities();
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            assertThat(pipeline.canActivate(gd, player1.getId(), new ActivationSource.InExile(relic.getId()),
                    0, gd.playerManaPools.get(player1.getId()))).isFalse();
        }

        @Test
        @DisplayName("Answers no for a targeted ability while no legal target exists")
        void refusesWithoutALegalTarget() {
            Card relic = exileCardWith(destroyTargetCreature());
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            assertThat(pipeline.canActivate(gd, player1.getId(), new ActivationSource.InExile(relic.getId()),
                    0, gd.playerManaPools.get(player1.getId()))).isFalse();

            harness.addToBattlefield(player2, new GrizzlyBears());

            assertThat(pipeline.canActivate(gd, player1.getId(), new ActivationSource.InExile(relic.getId()),
                    0, gd.playerManaPools.get(player1.getId()))).isTrue();
        }

        @Test
        @DisplayName("Answers no for a card that is not in exile or an ability index it doesn't have")
        void refusesAMissingSourceOrAbility() {
            Card relic = exileCardWith(oncePerTurnDraw());
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            assertThat(pipeline.canActivate(gd, player1.getId(), new ActivationSource.InExile(UUID.randomUUID()),
                    0, gd.playerManaPools.get(player1.getId()))).isFalse();
            assertThat(pipeline.canActivate(gd, player1.getId(), new ActivationSource.InExile(relic.getId()),
                    1, gd.playerManaPools.get(player1.getId()))).isFalse();
        }

        @Test
        @DisplayName("Answers no for another player, who doesn't control the exiled card")
        void refusesAnotherPlayer() {
            Card relic = exileCardWith(oncePerTurnDraw());
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.COLORLESS, 1);

            assertThat(pipeline.canActivate(gd, player2.getId(), new ActivationSource.InExile(relic.getId()),
                    0, pool)).isFalse();
        }

        @Test
        @DisplayName("Refuses to judge a permanent's ability, which has its own dry run")
        void rejectsAPermanentSource() {
            assertThatThrownBy(() -> pipeline.canActivate(gd, player1.getId(),
                    new ActivationSource.OnBattlefield(UUID.randomUUID()), 0, new ManaPool()))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Exile cards offered")
    class Offered {

        @Test
        @DisplayName("A card whose exile ability reached its limit this turn is no longer offered")
        void notOfferedOnceTheLimitIsUsedUp() {
            Card relic = exileCardWith(oncePerTurnDraw());
            harness.addMana(player1, ManaColor.COLORLESS, 1);
            assertThat(playableExileCardIds()).containsExactly(relic.getId());

            harness.activateExileAbility(player1, relic.getId());
            harness.passBothPriorities();
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            assertThat(playableExileCardIds()).isEmpty();
        }

        @Test
        @DisplayName("A card whose exile ability needs a target is offered only while a legal target exists")
        void offeredOnlyWithALegalTarget() {
            Card relic = exileCardWith(destroyTargetCreature());
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            assertThat(playableExileCardIds()).isEmpty();

            harness.addToBattlefield(player2, new GrizzlyBears());

            assertThat(playableExileCardIds()).containsExactly(relic.getId());
        }
    }

    private Card exileCardWith(ActivatedAbility ability) {
        Card card = new Card();
        card.setName("Test Exile Relic");
        card.setType(CardType.ARTIFACT);
        card.addActivatedAbility(AbilityZones.EXILE, ability);
        harness.setExile(player1, List.of(card));
        return card;
    }

    private static ActivatedAbility oncePerTurnDraw() {
        return new ActivatedAbility(false, "{1}", List.of(new DrawCardEffect()),
                "{1}: Draw a card. Activate only once each turn.", 1);
    }

    private static ActivatedAbility destroyTargetCreature() {
        return new ActivatedAbility(false, "{1}", List.of(new DestroyTargetPermanentEffect(false)),
                "{1}: Destroy target creature.",
                new PermanentPredicateTargetFilter(new PermanentIsCreaturePredicate(), "Target must be a creature"));
    }

    private List<UUID> playableExileCardIds() {
        return harness.publishedGameState(player1).playableExileCards().stream().map(CardView::id).toList();
    }
}
