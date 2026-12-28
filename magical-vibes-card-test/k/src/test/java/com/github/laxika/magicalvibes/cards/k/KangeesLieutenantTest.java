package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.testutil.FloatingCombatRules;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.ParallelLives;
import com.github.laxika.magicalvibes.cards.q.QueenAllenalOfRuadach;
import com.github.laxika.magicalvibes.cards.w.WindDrake;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({KangeesLieutenant.class, WindDrake.class, GrizzlyBears.class, QueenAllenalOfRuadach.class, ParallelLives.class})
class KangeesLieutenantTest extends BaseCardTest {

    @Test
    @DisplayName("When Kangee's Lieutenant attacks, attacking creatures with flying get +1/+1")
    void attackingCreaturesWithFlyingGetBoost() {
        Permanent lieutenant = addCreatureReady(player1, new KangeesLieutenant());
        Permanent drake = addCreatureReady(player1, new WindDrake());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0, 1, 2));
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, lieutenant)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, lieutenant)).isEqualTo(1);
        assertThat(PermanentGrants.powerBoostOf(gd, drake)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, drake)).isEqualTo(1);
        assertThat(PermanentGrants.powerBoostOf(gd, bears)).isEqualTo(0);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bears)).isEqualTo(0);
    }

    @Test
    @DisplayName("Encore creates an untapped hasty token copy that attacks the opponent")
    void encoreCreatesHastyTokenCopyThatAttacksOpponent() {
        harness.setGraveyard(player1, List.of(new KangeesLieutenant()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();

        Permanent token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();
        assertThat(token.isTapped()).isFalse();
        assertThat(token.isAttacking()).isFalse();
        assertThat(gqs.hasKeyword(gd, token, Keyword.HASTE)).isTrue();
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(1);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(0)));

        assertThat(token.isTapped()).isTrue();
        assertThat(token.isAttacking()).isTrue();
        assertThat(token.getAttackTarget()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Encore with Queen Allenal and Parallel Lives: the player orders them, and every token gains haste, must attack and is sacrificed")
    void encoreOrdersQueenAndParallelLives() {
        harness.addToBattlefield(player1, new QueenAllenalOfRuadach());
        harness.addToBattlefield(player1, new ParallelLives());
        harness.setGraveyard(player1, List.of(new KangeesLieutenant()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();

        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.context()).isInstanceOf(ChoiceContext.ReplacementEffectOrder.class);
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        harness.handleListChoice(player1, choice.options().stream()
                .filter(option -> option.startsWith("Queen Allenal")).findFirst().orElseThrow());

        List<Permanent> tokens = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .toList();
        assertThat(tokens).filteredOn(token -> token.getCard().getName().equals("Kangee's Lieutenant")).hasSize(2);
        assertThat(tokens).filteredOn(token -> token.getCard().getName().equals("Soldier")).hasSize(2);
        assertThat(tokens).hasSize(4).allSatisfy(token -> {
            assertThat(gqs.hasKeyword(gd, token, Keyword.HASTE)).isTrue();
            assertThat(gd.hasFloatingEffectOnPermanent(token.getId(), MustAttackEffect.class)).isTrue();
            assertThat(FloatingCombatRules.mustAttackDefender(gd, token.getId())).isEqualTo(player2.getId());
        });

        List<Integer> tokenIndices = tokens.stream()
                .map(token -> gd.playerBattlefields.get(player1.getId()).indexOf(token)).toList();
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(tokenIndices));
        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().isToken());
    }
}
