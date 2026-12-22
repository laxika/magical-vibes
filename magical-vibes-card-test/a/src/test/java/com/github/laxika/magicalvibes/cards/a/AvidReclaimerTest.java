package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.i.ImprisonedInTheMoon;
import com.github.laxika.magicalvibes.cards.n.NissaGenesisMage;
import com.github.laxika.magicalvibes.cards.n.NissaStewardOfElements;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AvidReclaimer.class, ImprisonedInTheMoon.class, NissaGenesisMage.class,
        NissaStewardOfElements.class})
class AvidReclaimerTest extends BaseCardTest {

    @Test
    @DisplayName("{T}: Add {G} — adds green mana and taps")
    void tapForGreen() {
        Permanent reclaimer = addCreatureReady(player1, new AvidReclaimer());
        int lifeBefore = gd.getLife(player1.getId());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(reclaimer.isTapped()).isTrue();
        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @DisplayName("{T}: Add {U} — adds blue mana and taps")
    void tapForBlue() {
        Permanent reclaimer = addCreatureReady(player1, new AvidReclaimer());

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(reclaimer.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Gains 2 life when controller has a Nissa planeswalker")
    void gainsLifeWithNissa() {
        Permanent reclaimer = addCreatureReady(player1, new AvidReclaimer());
        addReadyNissa(player1, 5);
        int lifeBefore = gd.getLife(player1.getId());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore + 2);
        assertThat(reclaimer.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Does not gain life when opponent controls the Nissa")
    void noLifeGainWhenOpponentHasNissa() {
        addCreatureReady(player1, new AvidReclaimer());
        addReadyNissa(player2, 5);
        int lifeBefore = gd.getLife(player1.getId());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Adding blue mana also gains 2 life with a Nissa planeswalker")
    void blueManaAlsoGainsLifeWithNissa() {
        Permanent reclaimer = addCreatureReady(player1, new AvidReclaimer());
        addReadyNissa(player1, 5);
        int lifeBefore = gd.getLife(player1.getId());
        int opponentLifeBefore = gd.getLife(player2.getId());

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore + 2);
        assertThat(gd.getLife(player2.getId())).isEqualTo(opponentLifeBefore);
        assertThat(reclaimer.isTapped()).isTrue();
    }

    @Test
    @DisplayName("A Nissa card in hand doesn't count as a controlled Nissa planeswalker")
    void nissaInHandDoesNotGrantLifeGain() {
        addCreatureReady(player1, new AvidReclaimer());
        harness.setHand(player1, List.of(new NissaGenesisMage()));
        int lifeBefore = gd.getLife(player1.getId());

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @DisplayName("Can't add the other color once tapped for the first one")
    void cannotActivateOtherColorAfterTapping() {
        addCreatureReady(player1, new AvidReclaimer());
        addReadyNissa(player1, 5);
        int lifeBefore = gd.getLife(player1.getId());
        harness.activateAbility(player1, 0, 0, null, null);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already tapped");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore + 2);
    }

    @Test
    @DisplayName("Controlling two Nissa planeswalkers still gains only 2 life")
    void twoNissasGainLifeOnce() {
        addCreatureReady(player1, new AvidReclaimer());
        addReadyNissa(player1, 5);
        Permanent secondNissa = harness.addToBattlefieldAndReturn(player1, new NissaStewardOfElements());
        secondNissa.setCounterCount(CounterType.LOYALTY, 3);
        int lifeBefore = gd.getLife(player1.getId());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore + 2);
    }

    @Test
    @DisplayName("A Nissa that has stopped being a planeswalker doesn't grant the life gain")
    void nissaTurnedIntoLandDoesNotGrantLifeGain() {
        addCreatureReady(player1, new AvidReclaimer());
        Permanent nissa = addReadyNissa(player1, 5);
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new ImprisonedInTheMoon());
        aura.setAttachedTo(nissa.getId());
        int lifeBefore = gd.getLife(player1.getId());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @DisplayName("Summoning sickness prevents adding either color")
    void summoningSicknessPreventsBothManaChoices() {
        harness.addToBattlefield(player1, new AvidReclaimer());
        addReadyNissa(player1, 5);
        int lifeBefore = gd.getLife(player1.getId());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("summoning sickness");
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("summoning sickness");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore);
        assertThat(gd.stack).isEmpty();
    }

    private Permanent addReadyNissa(Player player, int loyalty) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new NissaGenesisMage());
        perm.setCounterCount(CounterType.LOYALTY, loyalty);
        perm.setSummoningSick(false);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return perm;
    }
}
