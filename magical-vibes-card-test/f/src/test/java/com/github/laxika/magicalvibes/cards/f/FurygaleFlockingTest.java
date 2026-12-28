package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.q.QueenAllenalOfRuadach;
import com.github.laxika.magicalvibes.cards.p.ParallelLives;

import com.github.laxika.magicalvibes.cards.i.InfernalGrasp;
import com.github.laxika.magicalvibes.cards.z.ZulaportCutthroat;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.FloatingCombatRules;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({FurygaleFlocking.class, InfernalGrasp.class, ZulaportCutthroat.class})
class FurygaleFlockingTest extends BaseCardTest {

    @Test
    @DisplayName("Instant and sorcery cards in the graveyard reduce the spell's generic cost")
    void graveyardCardsReduceCost() {
        harness.setGraveyard(player1, List.of(new InfernalGrasp(), new InfernalGrasp()));
        harness.setHand(player1, List.of(new FurygaleFlocking()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.castSorcery(player1, 0);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Creates two flying hasty Elementals for each opponent")
    void createsElementalsForEachOpponent() {
        harness.setHand(player1, List.of(new FurygaleFlocking()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 8);

        harness.castAndResolveSorcery(player1, 0, 0);

        List<Permanent> tokens = findPermanents(player1, "Elemental").stream()
                .filter(permanent -> permanent.getCard().isToken())
                .toList();
        assertThat(tokens).hasSize(2);
        assertThat(tokens).allSatisfy(token -> {
            assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(3);
            assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(3);
            assertThat(gqs.hasKeyword(gd, token, Keyword.FLYING)).isTrue();
            assertThat(gqs.hasKeyword(gd, token, Keyword.HASTE)).isTrue();
            assertThat(gd.hasFloatingEffectOnPermanent(token.getId(), MustAttackEffect.class)).isTrue();
            assertThat(FloatingCombatRules.mustAttackDefender(gd, token.getId())).isEqualTo(player2.getId());
        });
    }

    @Test
    @DisplayName("The tokens must attack their assigned opponent if able")
    void tokensMustAttackAssignedOpponent() {
        harness.setHand(player1, List.of(new FurygaleFlocking()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 8);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(), null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Haste and the attack requirement end with the turn")
    void temporaryAbilitiesWearOff() {
        harness.setHand(player1, List.of(new FurygaleFlocking()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 8);

        harness.castAndResolveSorcery(player1, 0, 0);
        Permanent token = findPermanents(player1, "Elemental").stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, token, Keyword.HASTE)).isFalse();
        assertThat(gd.hasFloatingEffectOnPermanent(token.getId(), MustAttackEffect.class)).isFalse();
        assertThat(FloatingCombatRules.mustAttackDefender(gd, token.getId())).isNull();
    }

    @Test
    void countsSorceriesButNotCreaturesOrOpponentsGraveyards() {
        harness.setGraveyard(player1, List.of(new FurygaleFlocking(), new ZulaportCutthroat()));
        harness.setGraveyard(player2, List.of(new InfernalGrasp(), new FurygaleFlocking()));
        harness.setHand(player1, List.of(new FurygaleFlocking()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        harness.castSorcery(player1, 0);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    void excessReductionDoesNotReduceRedManaRequirement() {
        harness.setGraveyard(player1, java.util.stream.IntStream.range(0, 10)
                .<Card>mapToObj(i -> new InfernalGrasp()).toList());
        harness.setHand(player1, List.of(new FurygaleFlocking()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player1, ManaColor.RED, 1);
        harness.castSorcery(player1, 0);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    void tokensCanAttackImmediatelyButTappedTokensAreNotRequiredToAttack() {
        harness.setHand(player1, List.of(new FurygaleFlocking()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 8);
        harness.castAndResolveSorcery(player1, 0, 0);
        List<Permanent> tokens = findPermanents(player1, "Elemental");
        assertThat(tokens).allSatisfy(token -> {
            assertThat(token.isTapped()).isFalse();
            assertThat(token.isAttacking()).isFalse();
        });
        tokens.get(0).tap();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> gs.declareAttackers(gd, player1, List.of(1), null, null));

        assertThat(tokens.get(0).isAttacking()).isFalse();
        assertThat(tokens.get(1).isAttacking()).isTrue();
    }

    @Test
    @CardUsed({FurygaleFlocking.class, QueenAllenalOfRuadach.class, ParallelLives.class})
    @DisplayName("Tokens created after their controller orders the token replacements must attack the opponent")
    void tokensCreatedAfterReplacementOrderMustAttack() {
        harness.addToBattlefield(player1, new QueenAllenalOfRuadach());
        harness.addToBattlefield(player1, new ParallelLives());
        harness.setHand(player1, List.of(new FurygaleFlocking()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 8);

        harness.castAndResolveSorcery(player1, 0, 0);
        PendingInteraction.ColorChoice order = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, order.options().stream()
                .filter(option -> option.startsWith("Parallel Lives")).findFirst().orElseThrow());

        assertThat(findPermanents(player1, "Elemental")).filteredOn(permanent -> permanent.getCard().isToken())
                .isNotEmpty()
                .allSatisfy(token -> assertThat(FloatingCombatRules.mustAttackDefender(gd, token.getId())).isEqualTo(player2.getId()));
    }
}
