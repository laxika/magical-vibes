package com.github.laxika.magicalvibes.cards.d;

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

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed(Degavolver.class)
class DegavolverTest extends BaseCardTest {

    @Test
    @DisplayName("Without kickers, Degavolver enters as a 1/1 without granted abilities")
    void withoutKickers() {
        Permanent degavolver = castDegavolver();

        assertThat(degavolver.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gqs.hasKeyword(gd, degavolver, Keyword.FIRST_STRIKE)).isFalse();
        assertThat(gd.regenerationShieldCount(degavolver.getId())).isZero();
    }

    @Test
    @DisplayName("Black kicker adds two counters and the regeneration ability")
    void blackKicker() {
        addMana(ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.setHand(player1, List.of(new Degavolver()));

        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();

        Permanent degavolver = findDegavolver();
        assertThat(degavolver.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, degavolver, Keyword.FIRST_STRIKE)).isFalse();

        harness.setLife(player1, 20);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(17);
        assertThat(gd.regenerationShieldCount(degavolver.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Red kicker adds one counter and first strike")
    void redKicker() {
        addMana(ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setHand(player1, List.of(new Degavolver()));

        harness.castCreatureWithRepeatedCosts(player1, 0, List.of("{R}"));
        harness.passBothPriorities();

        Permanent degavolver = findDegavolver();
        assertThat(degavolver.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, degavolver, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Both kickers apply both sets of effects")
    void bothKickers() {
        addMana(ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setHand(player1, List.of(new Degavolver()));

        castWithBothKickers();
        harness.passBothPriorities();

        Permanent degavolver = findDegavolver();
        assertThat(degavolver.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, degavolver, Keyword.FIRST_STRIKE)).isTrue();

        harness.setLife(player1, 20);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(17);
        assertThat(gd.regenerationShieldCount(degavolver.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Regeneration can be activated repeatedly while summoning sick")
    void regenerateRepeatedlyWhileSummoningSick() {
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.setHand(player1, List.of(new Degavolver()));
        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();

        Permanent degavolver = findDegavolver();
        harness.setLife(player1, 20);
        harness.activateAbility(player1, 0, 0, null, null);
        assertThat(gd.getLife(player1.getId())).isEqualTo(17);
        assertThat(gd.regenerationShieldCount(degavolver.getId())).isZero();
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, 0, null, null);
        assertThat(gd.getLife(player1.getId())).isEqualTo(14);
        assertThat(gd.regenerationShieldCount(degavolver.getId())).isEqualTo(1);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(degavolver.getId())).isEqualTo(2);
        assertThat(degavolver.isTapped()).isFalse();
        assertThat(degavolver.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    private Permanent castDegavolver() {
        harness.castFromHand(player1, new Degavolver(), "{1}{W}");
        harness.passBothPriorities();
        return findDegavolver();
    }

    private void castWithBothKickers() {
        gs.playCard(gd, player1, CastRequest.forCard(0).kicked(true).repeatedAdditionalCosts(List.of("{R}"))
                .build());
    }

    private void addMana(ManaColor color, int amount) {
        harness.addMana(player1, color, amount);
    }

    private Permanent findDegavolver() {
        return findPermanent(player1, "Degavolver");
    }

    @Test
    @CardUsed({ErtaisTrickery.class})
    @DisplayName("Paying only the red kicker makes it a kicked spell that Ertai's Trickery counters")
    void redKickerAloneCountsAsKickedSpell() {
        Degavolver spell = new Degavolver();
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castCreatureWithRepeatedCosts(player1, 0, List.of("{R}"));
        harness.passPriority(player1);
        harness.setHand(player2, List.of(new ErtaisTrickery()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player2, 0, spell.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(spell);
    }
}
