package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ChampionsFromBeyond.class, GrizzlyBears.class})
class ChampionsFromBeyondTest extends BaseCardTest {

    @Test
    void createsXHeroTokensWhenItEnters() {
        harness.setHand(player1, List.of(new ChampionsFromBeyond()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(3).build());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Hero")).hasSize(3);
    }

    @Test
    void lightPartyScriesThenDraws() {
        addSourceAndAttackers(4);
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(first, second));

        declareAttackers(attackerIndices(4));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.Scry.class);
        gs.handleInteractionAnswer(gd, player1,
                new InteractionAnswer.ScryOrder(List.of(0, 1), List.of()));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(first);
    }

    @Test
    void fullPartyBoostsOnlyTheAttackingCreaturesUntilEndOfTurn() {
        addSourceAndAttackers(8);
        Permanent nonAttacker = addCreatureReady(player1, new GrizzlyBears());
        harness.setLife(player2, 100);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

        declareAttackers(attackerIndices(8));
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            resolveAllTriggers();
            if (gd.interaction.activeInteraction() instanceof PendingInteraction.Scry) {
                gs.handleInteractionAnswer(gd, player1,
                        new InteractionAnswer.ScryOrder(List.of(0, 1), List.of()));
            }
            resolveAllTriggers();
        });

        List<Permanent> attackers = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(Permanent::isAttacking)
                .toList();
        assertThat(attackers).hasSize(8);
        assertThat(attackers).allSatisfy(attacker -> {
            assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(6);
            assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(6);
        });
        assertThat(gqs.getEffectivePower(gd, nonAttacker)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, nonAttacker)).isEqualTo(2);

        harness.forceStep(TurnStep.END_STEP);
        gs.advanceStep(gd);

        assertThat(attackers).allSatisfy(attacker -> {
            assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(2);
            assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(2);
        });
    }

    @Test
    void fewerThanFourAttackersDoNotTrigger() {
        addSourceAndAttackers(3);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));

        declareAttackers(attackerIndices(3));
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    void zeroXCreatesNoHeroTokens() {
        harness.setHand(player1, List.of(new ChampionsFromBeyond()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Hero")).isEmpty();
        assertThat(findPermanents(player1, "Champions from Beyond")).hasSize(1);
    }

    @Test
    void lightPartyDrawsAfterPuttingBothScriedCardsOnTheBottom() {
        addSourceAndAttackers(7);
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        Card third = new GrizzlyBears();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(first, second, third));

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(attackerIndices(7));
            harness.passBothPriorities();
            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.Scry.class);
            gs.handleInteractionAnswer(gd, player1,
                    new InteractionAnswer.ScryOrder(List.of(), List.of(0, 1)));
        });

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(third);
        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .filter(Permanent::isAttacking)).allSatisfy(attacker ->
                assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(2));
    }

    @Test
    void eightAttackersPutTwoSeparatePartyAbilitiesOnTheStack() {
        addSourceAndAttackers(8);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> declareAttackers(attackerIndices(8)));

        assertThat(gd.stack).hasSize(2);
    }

    @Test
    void fullPartyStillBoostsADeclaredAttackerRemovedFromCombat() {
        addSourceAndAttackers(8);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        Permanent removedAttacker = gd.playerBattlefields.get(player1.getId()).get(1);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(attackerIndices(8));
            removedAttacker.setAttacking(false);
            resolveAllTriggers();
            if (gd.interaction.activeInteraction() instanceof PendingInteraction.Scry) {
                gs.handleInteractionAnswer(gd, player1,
                        new InteractionAnswer.ScryOrder(List.of(0, 1), List.of()));
            }
            resolveAllTriggers();
        });

        assertThat(gqs.getEffectivePower(gd, removedAttacker)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, removedAttacker)).isEqualTo(6);
    }

    @Test
    void fullPartyDoesNotBoostACreaturePutOntoTheBattlefieldAttackingAfterDeclaration() {
        addSourceAndAttackers(8);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(attackerIndices(8));
            Permanent laterAttacker = addCreatureReady(player1, new GrizzlyBears());
            laterAttacker.setAttacking(true);
            resolveAllTriggers();
            if (gd.interaction.activeInteraction() instanceof PendingInteraction.Scry) {
                gs.handleInteractionAnswer(gd, player1,
                        new InteractionAnswer.ScryOrder(List.of(0, 1), List.of()));
            }
            resolveAllTriggers();

            assertThat(gqs.getEffectivePower(gd, laterAttacker)).isEqualTo(2);
            assertThat(gqs.getEffectiveToughness(gd, laterAttacker)).isEqualTo(2);
        });
    }

    private void addSourceAndAttackers(int attackerCount) {
        harness.addToBattlefield(player1, new ChampionsFromBeyond());
        for (int i = 0; i < attackerCount; i++) {
            addCreatureReady(player1, new GrizzlyBears());
        }
    }

    private List<Integer> attackerIndices(int attackerCount) {
        return java.util.stream.IntStream.rangeClosed(1, attackerCount).boxed().toList();
    }
}
