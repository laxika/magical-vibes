package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.h.HardenedScales;
import com.github.laxika.magicalvibes.cards.c.CorpsejackMenace;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RaiseTheAlarm.class, RenataCalledToTheHunt.class, HardenedScales.class, CorpsejackMenace.class})
class RaiseTheAlarmTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving Raise the Alarm creates two 1/1 white Soldier tokens under its controller")
    void createsTwoSoldierTokens() {
        harness.setHand(player1, List.of(new RaiseTheAlarm()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0);

        List<Permanent> tokens = findPermanents(player1, "Soldier");
        assertThat(tokens).hasSize(2);
        assertThat(findPermanents(player2, "Soldier")).isEmpty();
        assertThat(tokens).allSatisfy(token -> {
            assertThat(token.getCard().getPower()).isEqualTo(1);
            assertThat(token.getCard().getToughness()).isEqualTo(1);
            assertThat(token.getCard().getColor()).isEqualTo(CardColor.WHITE);
        });
    }

    @Test
    @DisplayName("Raise the Alarm's tokens are creature tokens with the Soldier subtype")
    void createsCreatureSoldierTokens() {
        harness.setHand(player1, List.of(new RaiseTheAlarm()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0);

        assertThat(findPermanents(player1, "Soldier")).hasSize(2).allSatisfy(token -> {
            assertThat(token.getCard().getType()).isEqualTo(CardType.CREATURE);
            assertThat(token.getCard().getSubtypes()).containsExactly(CardSubtype.SOLDIER);
            assertThat(token.getCard().isToken()).isTrue();
        });
    }

    @Test
    @DisplayName("The nonactive player creates untapped Soldiers only when Raise the Alarm resolves")
    void nonactivePlayerCreatesTokensOnResolution() {
        harness.forceActivePlayer(player1);
        harness.setHand(player2, List.of(new RaiseTheAlarm()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castInstant(player2, 0);

        assertThat(findPermanents(player1, "Soldier")).isEmpty();
        assertThat(findPermanents(player2, "Soldier")).isEmpty();

        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Soldier")).isEmpty();
        assertThat(findPermanents(player2, "Soldier")).hasSize(2).allSatisfy(token -> {
            assertThat(token.isTapped()).isFalse();
            assertThat(token.isAttacking()).isFalse();
        });
        harness.assertInGraveyard(player2, "Raise the Alarm");
    }

    @Test
    @DisplayName("Each token is asked for the order of its counter replacements, and both enter once both are answered")
    void everyTokenIsAskedForItsCounterOrder() {
        harness.addToBattlefield(player1, new RenataCalledToTheHunt());
        harness.addToBattlefield(player1, new HardenedScales());
        harness.addToBattlefield(player1, new CorpsejackMenace());
        harness.castFromHand(player1, new RaiseTheAlarm(), "{1}{W}");
        harness.passBothPriorities();

        harness.handleListChoiceContaining(player1, "Corpsejack Menace");
        assertThat(findPermanents(player1, "Soldier")).isEmpty();
        harness.handleListChoiceContaining(player1, "Hardened Scales");

        assertThat(findPermanents(player1, "Soldier"))
                .extracting(token -> token.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).containsExactly(3, 4);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.pendingBattlefieldEntryRequests).isEmpty();
    }
}
