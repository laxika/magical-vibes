package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.c.CliffhavenSellSword;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({EmeriasCall.class, EmeriaShatteredSkyclave.class, GrizzlyBears.class, SerraAngel.class,
        CliffhavenSellSword.class})
class EmeriasCallTest extends BaseCardTest {

    @Test
    @DisplayName("Emeria's Call creates two flying Angel Warrior tokens")
    void createsAngelWarriorTokens() {
        castEmeriasCall();

        List<Permanent> tokens = findPermanents(player1, "Angel Warrior");
        assertThat(tokens).hasSize(2);
        assertThat(tokens).allSatisfy(token -> {
            assertThat(token.getCard().getColor()).isEqualTo(CardColor.WHITE);
            assertThat(token.getCard().getSubtypes())
                    .containsExactly(CardSubtype.ANGEL, CardSubtype.WARRIOR);
            assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(4);
            assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(4);
            assertThat(gqs.hasKeyword(gd, token, Keyword.FLYING)).isTrue();
        });
    }

    @Test
    @DisplayName("Emeria's Call grants non-Angel creatures indestructible until your next turn")
    void grantsIndestructibleToNonAngelsUntilNextTurn() {
        Permanent nonAngel = addCreatureReady(player1, new GrizzlyBears());
        Permanent angel = addCreatureReady(player1, new SerraAngel());

        castEmeriasCall();

        assertThat(gqs.hasKeyword(gd, nonAngel, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, angel, Keyword.INDESTRUCTIBLE)).isFalse();

        harness.setHand(player2, List.of());
        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(player1, TurnStep.UPKEEP);

        assertThat(gqs.hasKeyword(gd, nonAngel, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("Emeria, Shattered Skyclave can enter untapped by paying 3 life and produces white mana")
    void backFaceEntersUntappedForThreeLifeAndProducesWhiteMana() {
        harness.setLife(player1, 20);
        harness.setHand(player1, List.of(new EmeriasCall()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(1).build());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, true);

        Permanent land = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(gd.getLife(player1.getId())).isEqualTo(17);
        assertThat(land.isTapped()).isFalse();

        harness.activateAbility(player1, 0, 0, null, null);

        ManaPool mana = gd.playerManaPools.get(player1.getId());
        assertThat(mana.get(ManaColor.WHITE)).isEqualTo(1);
    }

    private void castEmeriasCall() {
        harness.setHand(player1, List.of(new EmeriasCall()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castSorcery(player1, 0, 0);
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Only non-Angels controlled when Emeria's Call resolves gain indestructible")
    void protectsOnlyExistingControlledNonAngels() {
        Permanent existing = addCreatureReady(player1, new CliffhavenSellSword());
        Permanent opposing = addCreatureReady(player2, new CliffhavenSellSword());

        castEmeriasCall();

        Permanent later = addCreatureReady(player1, new CliffhavenSellSword());
        assertThat(gqs.hasKeyword(gd, existing, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, opposing, Keyword.INDESTRUCTIBLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, later, Keyword.INDESTRUCTIBLE)).isFalse();
        assertThat(findPermanents(player1, "Angel Warrior")).allSatisfy(token ->
                assertThat(gqs.hasKeyword(gd, token, Keyword.INDESTRUCTIBLE)).isFalse());
    }

    @Test
    @DisplayName("Indestructible persists through the opponent's turn")
    void indestructiblePersistsThroughOpponentsTurn() {
        Permanent creature = addCreatureReady(player1, new CliffhavenSellSword());
        castEmeriasCall();

        harness.setHand(player2, List.of());
        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(gqs.hasKeyword(gd, creature, Keyword.INDESTRUCTIBLE)).isTrue();
        harness.passUntil(player1, TurnStep.UPKEEP);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("Declining the life payment makes the land face enter tapped")
    void backFaceEntersTappedWhenPaymentDeclined() {
        harness.setLife(player1, 20);
        harness.setHand(player1, List.of(new EmeriasCall()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(1).build());
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        assertThat(gd.playerBattlefields.get(player1.getId()).getFirst().isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The land face enters tapped when its controller cannot afford 3 life")
    void backFaceEntersTappedWithInsufficientLife() {
        harness.setLife(player1, 2);
        harness.setHand(player1, List.of(new EmeriasCall()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(1).build());

        assertThat(gd.getLife(player1.getId())).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player1.getId()).getFirst().isTapped()).isTrue();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.stack).isEmpty();
    }
}
