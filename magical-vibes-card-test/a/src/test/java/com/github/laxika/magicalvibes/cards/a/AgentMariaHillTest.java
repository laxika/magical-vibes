package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.h.HelicarrierStrike;
import com.github.laxika.magicalvibes.cards.q.QuinjetTechnician;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AgentMariaHill.class, HelicarrierStrike.class, QuinjetTechnician.class})
class AgentMariaHillTest extends BaseCardTest {

    @Test
    @DisplayName("Gets a +1/+1 counter and draws a card when tapped to pay a teamwork cost")
    void getsACounterAndDrawsWhenTappedForTeamwork() {
        Permanent maria = addCreatureReady(player1, new AgentMariaHill());
        Card drawnCard = card("Drawn card");
        harness.setLibrary(player1, List.of(drawnCard));
        harness.setHand(player1, List.of(teamworkSpell(2)));

        harness.castInstantWithSacrifices(player1, 0, null, List.of(maria.getId()));

        assertThat(gd.stack).anyMatch(entry -> entry.isTeamworkCostPaid());
        resolveAllTriggers();

        assertThat(maria.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerHands.get(player1.getId())).contains(drawnCard);
    }

    @Test
    @DisplayName("Declining teamwork neither taps Maria nor triggers her ability")
    void mayDeclineTeamworkWithoutTappingOrTriggeringMaria() {
        Permanent maria = addCreatureReady(player1, new AgentMariaHill());
        harness.setHand(player1, List.of(teamworkSpell(2)));

        harness.castInstantWithSacrifices(player1, 0, null, List.of());
        resolveAllTriggers();

        assertThat(maria.isTapped()).isFalse();
        assertThat(maria.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Can pay teamwork while summoning sick, and her ability resolves before the spell")
    void canPayTeamworkWhileSummoningSickAndTriggerBeforeTheSpellResolves() {
        Permanent maria = harness.addToBattlefieldAndReturn(player1, new AgentMariaHill());
        maria.setSummoningSick(true);
        Permanent target = addCreatureReady(player2, new AgentMariaHill());
        target.setAttacking(true);
        target.setAttackTarget(player1.getId());
        target.tap();
        Card drawnCard = new HelicarrierStrike();
        harness.setLibrary(player1, List.of(drawnCard));
        harness.setHand(player1, List.of(new HelicarrierStrike()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castInstantWithSacrifices(player1, 0, target.getId(), List.of(maria.getId()));

        assertThat(maria.isTapped()).isTrue();
        assertThat(maria.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(drawnCard);
        harness.passBothPriorities();

        assertThat(maria.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawnCard);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
        resolveAllTriggers();
    }

    @Test
    @DisplayName("Still draws a card if Maria dies before her ability resolves")
    void stillDrawsIfMariaDiesBeforeHerTriggerResolves() {
        Permanent maria = addCreatureReady(player1, new AgentMariaHill());
        Permanent attacker = addCreatureReady(player2, new AgentMariaHill());
        attacker.setAttacking(true);
        attacker.setAttackTarget(player1.getId());
        attacker.tap();
        maria.setBlocking(true);
        maria.addBlockingTargetId(attacker.getId());
        Card drawnCard = new HelicarrierStrike();
        harness.setLibrary(player1, List.of(drawnCard));
        harness.setHand(player1, List.of(new HelicarrierStrike()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castInstantWithSacrifices(player1, 0, attacker.getId(), List.of(maria.getId()));

        harness.setHand(player2, List.of(new HelicarrierStrike()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.ensurePriority(player2);
        harness.castInstant(player2, 0, maria.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Agent Maria Hill");
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(drawnCard);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawnCard);
    }

    @Test
    @DisplayName("Tapping another creature for teamwork does not trigger Maria's ability")
    void anotherCreaturePayingTeamworkDoesNotTriggerMaria() {
        Permanent maria = addCreatureReady(player1, new AgentMariaHill());
        Permanent technician = addCreatureReady(player1, new QuinjetTechnician());
        Card topCard = new HelicarrierStrike();
        harness.setLibrary(player1, List.of(topCard));

        castStrikeAtAttacker(List.of(technician.getId()));
        resolveAllTriggers();

        assertThat(technician.isTapped()).isTrue();
        assertThat(maria.isTapped()).isFalse();
        assertThat(maria.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(topCard);
        harness.assertInGraveyard(player2, "Agent Maria Hill");
    }

    @Test
    @DisplayName("Triggers once when tapped together with another creature for more power than teamwork needs")
    void triggersOnceWhenTappedAlongsideAnotherCreature() {
        Permanent maria = addCreatureReady(player1, new AgentMariaHill());
        Permanent technician = addCreatureReady(player1, new QuinjetTechnician());
        Card firstCard = new HelicarrierStrike();
        Card secondCard = new HelicarrierStrike();
        harness.setLibrary(player1, List.of(firstCard, secondCard));

        castStrikeAtAttacker(List.of(maria.getId(), technician.getId()));
        resolveAllTriggers();

        assertThat(maria.isTapped()).isTrue();
        assertThat(technician.isTapped()).isTrue();
        assertThat(maria.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(technician.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(firstCard);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(secondCard);
    }

    /** Player 1 casts Helicarrier Strike at an attacking creature of player 2, tapping {@code payers} for teamwork. */
    private void castStrikeAtAttacker(List<UUID> payers) {
        Permanent attacker = addCreatureReady(player2, new AgentMariaHill());
        attacker.setAttacking(true);
        attacker.setAttackTarget(player1.getId());
        attacker.tap();
        harness.setHand(player1, List.of(new HelicarrierStrike()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castInstantWithSacrifices(player1, 0, attacker.getId(), payers);
    }

    @Test
    @DisplayName("Tapping to attack does not trigger Maria's ability")
    void attackingDoesNotTriggerTheTeamworkAbility() {
        Permanent maria = addCreatureReady(player1, new AgentMariaHill());
        Card topCard = new HelicarrierStrike();
        harness.setLibrary(player1, List.of(topCard));

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(maria.isTapped()).isTrue();
        assertThat(maria.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(topCard);
        assertThat(gd.playerDecks.get(player1.getId())).contains(topCard);
    }

    private Card teamworkSpell(int requiredPower) {
        Card spell = card("Teamwork test spell");
        spell.setType(CardType.INSTANT);
        spell.setManaCost("{0}");
        spell.addCastingCost(new TeamworkCost(requiredPower));
        return spell;
    }

    private Card card(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }
}
