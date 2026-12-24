package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.q.QueenAllenalOfRuadach;
import com.github.laxika.magicalvibes.cards.p.ParallelLives;
import com.github.laxika.magicalvibes.cards.n.NyxbornRollicker;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BrimazKingOfOreskos.class, NyxbornRollicker.class})
class BrimazKingOfOreskosTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking creates an untapped vigilant Cat Soldier without declaring it as an attacker")
    void attackingCreatesCatSoldierToken() {
        Permanent brimaz = addCreatureReady(player1, new BrimazKingOfOreskos());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            harness.passBothPriorities();
        });

        Permanent token = findPermanents(player1, "Cat Soldier").stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();
        assertThat(brimaz.isTapped()).isFalse();
        assertThat(token.isTapped()).isFalse();
        assertThat(token.isAttacking()).isTrue();
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), token.getId())).isFalse();
        assertThat(AttackHistory.timesAttacked(gd.turnHistory(), token.getId())).isZero();
        assertThat(token.getCard().getSubtypes()).containsExactly(CardSubtype.CAT, CardSubtype.SOLDIER);
        assertThat(token.getCard().getKeywords()).contains(Keyword.VIGILANCE);
    }

    @Test
    @DisplayName("Blocking creates an untapped Cat Soldier token blocking that creature")
    void blockingCreatesCatSoldierTokenBlockingAttacker() {
        Permanent attacker = addCreatureReady(player1, new NyxbornRollicker());
        addCreatureReady(player2, new BrimazKingOfOreskos());

        declareAttackersAndPrepareBlockers(List.of(0));
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
            resolveAllTriggers();
        });

        Permanent token = findPermanents(player2, "Cat Soldier").stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();
        assertThat(token.isTapped()).isFalse();
        assertThat(token.isBlocking()).isTrue();
        assertThat(token.getBlockingTargetIds()).containsExactly(attacker.getId());
        assertThat(blockedPositions(token)).containsExactly(0);
        assertThat(gqs.isBlockedByAnyCreature(gd, attacker)).isTrue();
    }

    @Test
    @DisplayName("The blocking token is still created if the blocked attacker leaves before resolution")
    void createsTokenWhenBlockedAttackerLeaves() {
        Permanent attacker = addCreatureReady(player1, new NyxbornRollicker());
        addCreatureReady(player2, new BrimazKingOfOreskos());
        declareAttackersAndPrepareBlockers(List.of(0));

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
            gd.playerBattlefields.get(player1.getId()).remove(attacker);
            gd.playerGraveyards.get(player1.getId()).add(attacker.getCard());
            resolveAllTriggers();
        });

        assertThat(findPermanents(player2, "Cat Soldier")).singleElement().satisfies(token -> {
            assertThat(token.isTapped()).isFalse();
            assertThat(token.isBlocking()).isFalse();
        });
    }

    @Test
    @DisplayName("The blocking token still blocks the attacker after Brimaz leaves")
    void createsBlockingTokenWhenBrimazLeaves() {
        Permanent attacker = addCreatureReady(player1, new NyxbornRollicker());
        Permanent brimaz = addCreatureReady(player2, new BrimazKingOfOreskos());
        declareAttackersAndPrepareBlockers(List.of(0));

        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
            gd.playerBattlefields.get(player2.getId()).remove(brimaz);
            gd.playerGraveyards.get(player2.getId()).add(brimaz.getCard());
            resolveAllTriggers();
        });

        assertThat(findPermanents(player2, "Cat Soldier")).singleElement().satisfies(token -> {
            assertThat(token.isTapped()).isFalse();
            assertThat(token.isBlocking()).isTrue();
            assertThat(token.getBlockingTargetIds()).containsExactly(attacker.getId());
        });
    }

    @Test
    @CardUsed({BrimazKingOfOreskos.class, NyxbornRollicker.class, QueenAllenalOfRuadach.class, ParallelLives.class})
    @DisplayName("Cat Soldiers created after their controller orders the token replacements still block that creature")
    void tokensCreatedAfterReplacementOrderStillBlock() {
        Permanent attacker = addCreatureReady(player1, new NyxbornRollicker());
        addCreatureReady(player2, new BrimazKingOfOreskos());
        harness.addToBattlefield(player2, new QueenAllenalOfRuadach());
        harness.addToBattlefield(player2, new ParallelLives());

        declareAttackersAndPrepareBlockers(List.of(0));
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
            resolveAllTriggers();
            chooseReplacement(player2, "Parallel Lives");
            resolveAllTriggers();
        });

        assertThat(findPermanents(player2, "Cat Soldier")).filteredOn(permanent -> permanent.getCard().isToken())
                .hasSize(2).allSatisfy(token -> {
                    assertThat(token.isBlocking()).isTrue();
                    assertThat(token.getBlockingTargetIds()).containsExactly(attacker.getId());
                });
    }

    private void chooseReplacement(Player player, String optionPrefix) {
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player.getId());
        harness.handleListChoice(player, choice.options().stream()
                .filter(option -> option.startsWith(optionPrefix)).findFirst().orElseThrow());
    }

    @Test
    @DisplayName("What the attacking token attacks is chosen before it enters (CR 508.4)")
    void tokenAttackTargetIsChosenBeforeItEnters() {
        addCreatureReady(player1, new BrimazKingOfOreskos());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2,
                new com.github.laxika.magicalvibes.cards.g.GideonJura());
        planeswalker.setCounterCount(com.github.laxika.magicalvibes.model.CounterType.LOYALTY, 6);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            harness.passBothPriorities();
            assertThat(findPermanents(player1, "Cat Soldier")).isEmpty();
            harness.handlePermanentChosen(player1, planeswalker.getId());
        });

        assertThat(findPermanents(player1, "Cat Soldier")).singleElement().satisfies(token -> {
            assertThat(token.isAttacking()).isTrue();
            assertThat(token.isTapped()).isFalse();
            assertThat(token.getAttackTarget()).isEqualTo(planeswalker.getId());
        });
    }
}
