package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.n.NyxbornBrute;
import com.github.laxika.magicalvibes.cards.n.NyxbornCourser;
import com.github.laxika.magicalvibes.cards.s.SoulGuideLantern;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AshiokSculptorOfFears.class, Forest.class, GrizzlyBears.class, NyxbornBrute.class, NyxbornCourser.class,
        SoulGuideLantern.class})
class AshiokSculptorOfFearsTest extends BaseCardTest {

    @Test
    @DisplayName("+2 draws a card and makes each player mill two cards")
    void plusTwoDrawsAndMills() {
        Permanent ashiok = addReadyAshiok(player1, 4);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.setLibrary(player2, List.of(new GrizzlyBears(), new GrizzlyBears()));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
        assertThat(ashiok.getCounterCount(CounterType.LOYALTY)).isEqualTo(6);
    }

    @Test
    @DisplayName("-5 returns a target creature card from any graveyard under its controller's control")
    void minusFiveReanimatesCreatureFromAnyGraveyard() {
        Permanent ashiok = addReadyAshiok(player1, 5);
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(creature));

        harness.activateAbilityWithGraveyardTargets(player1, 0, 1, List.of(creature.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() == creature);
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(ashiok.getCounterCount(CounterType.LOYALTY)).isZero();
    }

    @Test
    @DisplayName("-5 cannot target a noncreature card")
    void minusFiveCannotTargetNoncreatureCard() {
        addReadyAshiok(player1, 5);
        Card land = new Forest();
        harness.setGraveyard(player2, List.of(land));

        assertThatThrownBy(() -> harness.activateAbilityWithGraveyardTargets(
                player1, 0, 1, List.of(land.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("-11 gains control of all creatures controlled by the targeted opponent")
    void minusElevenGainsControlOfOpponentsCreatures() {
        Permanent ashiok = addReadyAshiok(player1, 11);
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent opponentLand = harness.addToBattlefieldAndReturn(player2, new Forest());

        harness.activateAbility(player1, 0, 2, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(ownCreature, opponentCreature);
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(opponentLand);
        assertThat(ashiok.getCounterCount(CounterType.LOYALTY)).isZero();
    }

    @Test
    @DisplayName("-11 cannot target Ashiok's controller")
    void minusElevenCannotTargetItsController() {
        addReadyAshiok(player1, 11);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 2, null, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("+2 draws the top card before its controller mills the next two")
    void plusTwoDrawsBeforeMilling() {
        addReadyAshiok(player1, 4);
        Card top = new NyxbornCourser();
        Card second = new Forest();
        Card third = new NyxbornBrute();
        Card fourth = new Forest();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(top, second, third, fourth));
        harness.setLibrary(player2, List.of(new Forest(), new Forest(), new Forest()));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(top);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyInAnyOrder(second, third);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(fourth);
    }

    @Test
    @DisplayName("+2 mills a player's whole library when it has fewer than two cards")
    void plusTwoMillsAsManyAsPossible() {
        addReadyAshiok(player1, 4);
        Card onlyCard = new Forest();
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(onlyCard));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(onlyCard);
    }

    @Test
    @DisplayName("-5 puts only the targeted creature card from its controller's own graveyard onto the battlefield")
    void minusFiveReanimatesOnlyTargetFromOwnGraveyard() {
        addReadyAshiok(player1, 5);
        Card target = new NyxbornBrute();
        Card other = new NyxbornCourser();
        harness.setGraveyard(player1, List.of(other, target));

        harness.activateAbility(player1, 0, 1, null, target.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() == target)
                .noneMatch(permanent -> permanent.getCard() == other);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(other).doesNotContain(target);
    }

    @Test
    @DisplayName("-5 does nothing when the targeted card is exiled in response")
    void minusFiveDoesNothingWhenTargetIsExiled() {
        addReadyAshiok(player1, 6);
        harness.addToBattlefield(player2, new SoulGuideLantern());
        Card target = new NyxbornBrute();
        harness.setGraveyard(player1, List.of(target));

        harness.activateAbility(player1, 0, 1, null, target.getId(), Zone.GRAVEYARD);
        harness.activateAbility(player2, 0, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(target);
        harness.assertNotOnBattlefield(player1, "Nyxborn Brute");
    }

    @Test
    @DisplayName("-5 cannot be activated with only four loyalty counters")
    void minusFiveNeedsFiveLoyalty() {
        Permanent ashiok = addReadyAshiok(player1, 4);
        Card target = new NyxbornBrute();
        harness.setGraveyard(player1, List.of(target));

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, target.getId(), Zone.GRAVEYARD))
                .isInstanceOf(IllegalStateException.class);
        assertThat(ashiok.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
    }

    @Test
    @DisplayName("-11 keeps control after Ashiok leaves the battlefield and the turn ends")
    void minusElevenLastsIndefinitely() {
        addReadyAshiok(player1, 11);
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new NyxbornCourser());
        harness.setLibrary(player2, List.of(new Forest(), new Forest()));

        harness.activateAbility(player1, 0, 2, null, player2.getId());
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Ashiok, Sculptor of Fears");
        harness.beginTurnOf(player2);

        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(creature);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(creature);
    }

    @Test
    @DisplayName("-11 doesn't take a creature that enters under the opponent's control after it resolved")
    void minusElevenIgnoresLaterCreatures() {
        addReadyAshiok(player1, 11);
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new NyxbornCourser());

        harness.activateAbility(player1, 0, 2, null, player2.getId());
        harness.passBothPriorities();
        Permanent later = harness.enterBattlefieldAndReturn(player2, new NyxbornBrute());

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(creature).doesNotContain(later);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(later);
    }

    private Permanent addReadyAshiok(Player player, int loyalty) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new AshiokSculptorOfFears());
        perm.setCounterCount(CounterType.LOYALTY, loyalty);
        perm.setSummoningSick(false);
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return perm;
    }
}
