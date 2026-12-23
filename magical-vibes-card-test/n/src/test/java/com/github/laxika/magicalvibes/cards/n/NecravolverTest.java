package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.e.ErtaisTrickery;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Necravolver.class})
class NecravolverTest extends BaseCardTest {

    @Test
    @DisplayName("Without kickers, Necravolver enters without counters or trample")
    void withoutKickers() {
        Permanent necravolver = castNecravolver();

        assertThat(necravolver.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gqs.hasKeyword(gd, necravolver, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("Green kicker adds two counters and trample")
    void greenKicker() {
        Permanent necravolver = castWithGreenKicker();

        assertThat(necravolver.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, necravolver, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("White kicker adds one counter and gains life from damage")
    void whiteKicker() {
        Permanent necravolver = castWithWhiteKicker();

        assertThat(necravolver.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, necravolver, Keyword.TRAMPLE)).isFalse();

        prepareAttacker(necravolver);
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        resolveCombatAndTrigger();

        assertThat(gd.getLife(player2.getId())).isEqualTo(17);
        assertThat(gd.getLife(player1.getId())).isEqualTo(23);
    }

    @Test
    @DisplayName("White kicker gains life when Necravolver deals combat damage to a creature")
    void whiteKickerGainsLifeFromDamageToCreature() {
        Permanent attacker = castWithWhiteKicker();
        Permanent blocker = addCreatureReady(player2, new Necravolver());

        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        prepareAttacker(attacker);
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);

        resolveCombat();
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(23);
        assertThat(gd.getLife(player2.getId())).isEqualTo(20);
        harness.assertInGraveyard(player2, "Necravolver");
    }

    @Test
    @DisplayName("Both kickers apply both sets of effects")
    void bothKickers() {
        Permanent necravolver = castWithBothKickers();

        assertThat(necravolver.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, necravolver, Keyword.TRAMPLE)).isTrue();

        prepareAttacker(necravolver);
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        resolveCombatAndTrigger();

        assertThat(gd.getLife(player2.getId())).isEqualTo(15);
        assertThat(gd.getLife(player1.getId())).isEqualTo(25);
    }

    @Test
    @DisplayName("White kicker grants its ability during entry without an enters trigger")
    void whiteKickerDoesNotCreateAnEntersTrigger() {
        castWithWhiteKicker();

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Without the white kicker, damage does not gain life")
    void greenKickerDoesNotGainLife() {
        Permanent attacker = castWithGreenKicker();
        prepareAttacker(attacker);
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        resolveCombatAndTrigger();

        assertThat(gd.getLife(player2.getId())).isEqualTo(16);
        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Both kickers gain life for damage to both blocker and player")
    void bothKickersGainLifeFromAllTrampleDamage() {
        Permanent attacker = castWithBothKickers();
        Permanent blocker = addCreatureReady(player2, new Necravolver());
        prepareAttacker(attacker);
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        resolveCombat();
        harness.handleCombatDamageAssigned(player1, 0,
                Map.of(blocker.getId(), 2, player2.getId(), 3));
        resolveAllTriggers();

        assertThat(gd.getLife(player2.getId())).isEqualTo(17);
        assertThat(gd.getLife(player1.getId())).isEqualTo(25);
        harness.assertInGraveyard(player2, "Necravolver");
    }

    @Test
    @DisplayName("Entering without being cast grants neither kicker benefit")
    void enteringWithoutCastingHasNoKickerBenefits() {
        Permanent necravolver = harness.enterBattlefieldAndReturn(player1, new Necravolver());

        assertThat(necravolver.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gqs.hasKeyword(gd, necravolver, Keyword.TRAMPLE)).isFalse();
        assertThat(gd.stack).isEmpty();

        prepareAttacker(necravolver);
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        resolveCombatAndTrigger();

        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
    }

    private Permanent castNecravolver() {
        harness.castFromHand(player1, new Necravolver(), "{2}{B}");
        harness.passBothPriorities();
        return findNecravolver();
    }

    private Permanent castWithGreenKicker() {
        addMana(ManaColor.COLORLESS, 3);
        addMana(ManaColor.BLACK, 1);
        addMana(ManaColor.GREEN, 1);
        harness.setHand(player1, List.of(new Necravolver()));
        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();
        return findNecravolver();
    }

    private Permanent castWithWhiteKicker() {
        addMana(ManaColor.COLORLESS, 2);
        addMana(ManaColor.BLACK, 1);
        addMana(ManaColor.WHITE, 1);
        harness.setHand(player1, List.of(new Necravolver()));
        harness.castCreatureWithRepeatedCosts(player1, 0, List.of("{W}"));
        harness.passBothPriorities();
        return findNecravolver();
    }

    private Permanent castWithBothKickers() {
        addMana(ManaColor.COLORLESS, 3);
        addMana(ManaColor.BLACK, 1);
        addMana(ManaColor.GREEN, 1);
        addMana(ManaColor.WHITE, 1);
        harness.setHand(player1, List.of(new Necravolver()));
        gs.playCard(gd, player1, CastRequest.forCard(0).kicked(true).repeatedAdditionalCosts(List.of("{W}"))
                .build());
        harness.passBothPriorities();
        return findNecravolver();
    }

    private void prepareAttacker(Permanent necravolver) {
        necravolver.setSummoningSick(false);
        necravolver.setAttacking(true);
    }

    private void resolveCombatAndTrigger() {
        resolveCombat();
        harness.passBothPriorities();
    }

    private void addMana(ManaColor color, int amount) {
        harness.addMana(player1, color, amount);
    }

    private Permanent findNecravolver() {
        return findPermanent(player1, "Necravolver");
    }

    @Test
    @CardUsed({ErtaisTrickery.class})
    @DisplayName("Paying only the white kicker makes it a kicked spell that Ertai's Trickery counters")
    void whiteKickerAloneCountsAsKickedSpell() {
        Necravolver spell = new Necravolver();
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castCreatureWithRepeatedCosts(player1, 0, List.of("{W}"));
        harness.passPriority(player1);
        harness.setHand(player2, List.of(new ErtaisTrickery()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player2, 0, spell.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(spell);
    }
}
