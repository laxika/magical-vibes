package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.r.Reminisce;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.u.UnendingWhisper;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AttunedHunter.class, AgentOfKotis.class, Reminisce.class, Shock.class, UnendingWhisper.class})
class AttunedHunterTest extends BaseCardTest {

    @Test
    @CardUsed({AttunedHunter.class, Reminisce.class, Shock.class})
    @DisplayName("Several cards leaving your graveyard together during your turn trigger it only once")
    void putsOneCounterWhenCardsLeaveGraveyardDuringYourTurn() {
        Permanent hunter = addReadyHunter(player1);
        harness.setGraveyard(player1, List.of(new Shock(), new Shock()));

        castReminisce(player1, player1.getId());
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(hunter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @CardUsed({AttunedHunter.class, Reminisce.class, Shock.class})
    @DisplayName("Cards leaving your graveyard during an opponent's turn don't trigger it")
    void doesNotTriggerDuringOpponentTurn() {
        Permanent hunter = addReadyHunter(player1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setGraveyard(player1, List.of(new Shock()));

        castReminisce(player2, player1.getId());

        assertThat(hunter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @CardUsed({AttunedHunter.class, Reminisce.class, Shock.class})
    @DisplayName("Cards leaving an opponent's graveyard during your turn don't trigger it")
    void doesNotTriggerWhenOpponentGraveyardEmptiesDuringYourTurn() {
        Permanent hunter = addReadyHunter(player1);
        harness.setGraveyard(player2, List.of(new Shock()));

        castReminisce(player1, player2.getId());

        assertThat(hunter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
    }

    @Test
    @CardUsed({AttunedHunter.class, Reminisce.class})
    @DisplayName("Shuffling an empty graveyard into a library doesn't trigger it")
    void doesNotTriggerWhenEmptyGraveyardIsShuffled() {
        Permanent hunter = addReadyHunter(player1);
        harness.setGraveyard(player1, List.of());

        castReminisce(player1, player1.getId());

        assertThat(hunter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed({AttunedHunter.class, Reminisce.class, Shock.class})
    @DisplayName("It triggers again each time cards leave your graveyard during the same turn")
    void triggersForEachSeparateDepartureDuringSameTurn() {
        Permanent hunter = addReadyHunter(player1);
        harness.setGraveyard(player1, List.of(new Shock()));

        castReminisce(player1, player1.getId());
        harness.passBothPriorities();
        assertThat(hunter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);

        castReminisce(player1, player1.getId());
        harness.passBothPriorities();

        assertThat(hunter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @CardUsed({AttunedHunter.class, Shock.class, UnendingWhisper.class})
    @DisplayName("Casting a spell from your graveyard triggers it, and the counter arrives before the spell resolves")
    void triggersWhenSpellIsCastFromGraveyard() {
        Permanent hunter = addReadyHunter(player1);
        UnendingWhisper whisper = new UnendingWhisper();
        harness.setLibrary(player1, List.of(new Shock()));
        harness.setGraveyard(player1, List.of(whisper));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.castFlashbackWithTapCost(player1, 0, List.of());
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();

        assertThat(hunter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(whisper);
    }

    @Test
    @CardUsed({AttunedHunter.class, AgentOfKotis.class})
    @DisplayName("Exiling a card from your graveyard to pay for renew triggers it above the renew ability")
    void triggersWhenCardIsExiledAsCost() {
        Permanent hunter = addReadyHunter(player1);
        harness.setGraveyard(player1, List.of(new AgentOfKotis()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateGraveyardAbility(player1, 0, hunter.getId());
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        assertThat(hunter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);

        harness.passBothPriorities();

        assertThat(hunter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gd.stack).isEmpty();
    }

    private Permanent addReadyHunter(Player player) {
        Permanent hunter = harness.addToBattlefieldAndReturn(player, new AttunedHunter());
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        return hunter;
    }

    private void castReminisce(Player caster, UUID targetPlayerId) {
        harness.setHand(caster, List.of(new Reminisce()));
        harness.addMana(caster, ManaColor.BLUE, 3);
        harness.castAndResolveSorcery(caster, 0, targetPlayerId);
    }
}
