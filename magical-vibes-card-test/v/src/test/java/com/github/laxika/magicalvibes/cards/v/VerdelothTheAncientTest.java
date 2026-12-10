package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.f.FutureSight;
import com.github.laxika.magicalvibes.cards.i.IronrootTreefolk;
import com.github.laxika.magicalvibes.cards.r.Repulse;
import com.github.laxika.magicalvibes.cards.t.Thallid;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.service.PlayCardRequestDispatchService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({VerdelothTheAncient.class, IronrootTreefolk.class, Thallid.class, Repulse.class})
class VerdelothTheAncientTest extends BaseCardTest {

    @Test
    @DisplayName("Other Treefolk get +1/+1 regardless of controller")
    void buffsOtherTreefolk() {
        Permanent ownTreefolk = harness.addToBattlefieldAndReturn(player1,
                new IronrootTreefolk());
        Permanent opponentTreefolk = harness.addToBattlefieldAndReturn(player2,
                new IronrootTreefolk());
        Permanent unrelated = harness.addToBattlefieldAndReturn(player2,
                new Thallid());
        Permanent source = harness.addToBattlefieldAndReturn(player1, new VerdelothTheAncient());

        assertThat(gqs.getEffectivePower(gd, ownTreefolk)).isEqualTo(ownTreefolk.getCard().getPower() + 1);
        assertThat(gqs.getEffectiveToughness(gd, ownTreefolk)).isEqualTo(ownTreefolk.getCard().getToughness() + 1);
        assertThat(gqs.getEffectivePower(gd, opponentTreefolk)).isEqualTo(opponentTreefolk.getCard().getPower() + 1);
        assertThat(gqs.getEffectiveToughness(gd, opponentTreefolk)).isEqualTo(opponentTreefolk.getCard().getToughness() + 1);
        assertThat(gqs.getEffectivePower(gd, unrelated)).isEqualTo(unrelated.getCard().getPower());
        assertThat(gqs.getEffectiveToughness(gd, unrelated)).isEqualTo(unrelated.getCard().getToughness());

        int sourcePower = source.getCard().getPower();
        int sourceToughness = source.getCard().getToughness();
        assertThat(gqs.getEffectivePower(gd, source)).isEqualTo(sourcePower);
        assertThat(gqs.getEffectiveToughness(gd, source)).isEqualTo(sourceToughness);
    }

    @Test
    @DisplayName("Saprolings controlled by an opponent get +1/+1")
    void buffsOpponentSaproling() {
        harness.addToBattlefieldAndReturn(player1, new VerdelothTheAncient());
        Permanent thallid = harness.addToBattlefieldAndReturn(player2, new Thallid());
        thallid.setCounterCount(CounterType.SPORE, 3);

        harness.activateAbility(player2, 0, null, null);
        resolveAllTriggers();

        List<Permanent> tokens = gd.playerBattlefields.get(player2.getId()).stream()
                .filter(p -> p.getCard().isToken())
                .toList();
        assertThat(tokens).singleElement().satisfies(token -> {
            assertThat(token.getCard().getColor()).isEqualTo(CardColor.GREEN);
            assertThat(token.getCard().getSubtypes()).containsExactly(CardSubtype.SAPROLING);
            assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(2);
            assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(2);
        });
    }

    @Test
    @DisplayName("An un-kicked Verdeloth creates no Saproling tokens")
    void unKickedCreatesNoTokens() {
        harness.setHand(player1, List.of(new VerdelothTheAncient()));
        harness.addMana(player1, ManaColor.GREEN, 6);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken())).isEmpty();
    }

    @Test
    @DisplayName("Kicker X pays X and creates X Saproling tokens")
    void kickedCreatesXTokensAndPaysX() {
        harness.setHand(player1, List.of(new VerdelothTheAncient()));
        harness.addMana(player1, ManaColor.GREEN, 9);
        harness.ensurePriority(player1);

        gs.playCard(gd, player1, 0, 3, null, null, List.of(), List.of(), false,
                null, null, null, null, true);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();

        resolveAllTriggers();

        List<Permanent> tokens = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken())
                .toList();
        assertThat(tokens).hasSize(3);
        assertThat(tokens).allSatisfy(token -> {
            assertThat(token.getCard().getColor()).isEqualTo(CardColor.GREEN);
            assertThat(token.getCard().getSubtypes()).containsExactly(CardSubtype.SAPROLING);
            assertThat(token.getCard().getPower()).isEqualTo(1);
            assertThat(token.getCard().getToughness()).isEqualTo(1);
            assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(2);
            assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(2);
        });
    }

    @Test
    @DisplayName("Kicker X=0 creates no Saproling tokens")
    void kickedWithZeroXCreatesNoTokens() {
        harness.setHand(player1, List.of(new VerdelothTheAncient()));
        harness.addMana(player1, ManaColor.GREEN, 6);

        harness.castKickedCreature(player1, 0);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();

        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken())).isEmpty();
    }

    @Test
    @CardUsed({VerdelothTheAncient.class, Repulse.class})
    @DisplayName("The kicked trigger retains X after Verdeloth returns to hand")
    void kickedTriggerCreatesTokensAfterSourceLeaves() {
        harness.setHand(player1, List.of(new VerdelothTheAncient()));
        harness.addMana(player1, ManaColor.GREEN, 9);
        harness.ensurePriority(player1);
        gs.playCard(gd, player1, 0, 3, null, null, List.of(), List.of(), false,
                null, null, null, null, true);
        harness.passBothPriorities();

        Permanent source = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard() instanceof VerdelothTheAncient)
                .findFirst().orElseThrow();
        assertThat(gd.stack).hasSize(1);
        harness.setHand(player2, List.of(new Repulse()));
        harness.setLibrary(player2, List.of(new Repulse()));
        harness.addMana(player2, ManaColor.BLUE, 3);
        harness.castInstant(player2, 0, source.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player1.getId()))
                .anyMatch(card -> card instanceof VerdelothTheAncient);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(3).allSatisfy(token -> {
            assertThat(token.getCard().isToken()).isTrue();
            assertThat(token.getCard().getSubtypes()).containsExactly(CardSubtype.SAPROLING);
            assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(1);
            assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(1);
        });
    }

    @Test
    @CardUsed({FutureSight.class})
    @DisplayName("Cast from the top of the library with Future Sight, kicker X pays X and creates X Saprolings")
    void kickedFromLibraryTopCreatesXTokens() {
        harness.addToBattlefield(player1, new FutureSight());
        harness.setLibrary(player1, List.of(new VerdelothTheAncient()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.GREEN, 8);

        new PlayCardRequestDispatchService(gs).dispatch(gd, player1, new PlayCardRequest(0, 2, null, null, null,
                null, null, null, null, null, null, null, null, true, true, null, null, null, null, null));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.stack.getLast().isKicked()).isTrue();
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken())).hasSize(2);
    }
}
