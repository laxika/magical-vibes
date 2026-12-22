package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.EleshNornGrandCenobite;
import com.github.laxika.magicalvibes.cards.k.KozilekTheGreatDistortion;
import com.github.laxika.magicalvibes.cards.t.ThrasiosTritonHero;
import com.github.laxika.magicalvibes.cards.t.TymnaTheWeaver;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArcaneSignet.class, AtraxaPraetorsVoice.class, EleshNornGrandCenobite.class,
        KozilekTheGreatDistortion.class, ThrasiosTritonHero.class, TymnaTheWeaver.class})
class ArcaneSignetTest extends BaseCardTest {

    @Test
    @DisplayName("Tapping it adds one mana of the chosen color without using the stack")
    void addsOneManaOfChosenColorAndTaps() {
        gd.playerCommanders.put(player1.getId(), List.of(new AtraxaPraetorsVoice()));
        Permanent signet = harness.addToBattlefieldAndReturn(player1, new ArcaneSignet());

        harness.activateAbility(player1, 0, null, null);
        harness.handleListChoice(player1, "BLUE");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(signet.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Offers only the colors in its controller's commander's color identity")
    void offersOnlyColorsInControllersCommanderIdentity() {
        gd.playerCommanders.put(player1.getId(), List.of(new AtraxaPraetorsVoice()));
        harness.addToBattlefield(player1, new ArcaneSignet());

        harness.activateAbility(player1, 0, null, null);

        PendingInteraction.ColorChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.options()).containsExactlyInAnyOrder("WHITE", "BLUE", "BLACK", "GREEN");

        harness.handleListChoice(player1, "GREEN");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Rejects a color outside the commander's color identity")
    void rejectsColorOutsideCommanderIdentity() {
        gd.playerCommanders.put(player1.getId(), List.of(new AtraxaPraetorsVoice()));
        harness.addToBattlefield(player1, new ArcaneSignet());

        harness.activateAbility(player1, 0, null, null);

        assertThatThrownBy(() -> harness.handleListChoice(player1, "RED"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();

        harness.handleListChoice(player1, "WHITE");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Produces no mana when its controller has no commander, even if an opponent has one")
    void producesNoManaWithoutCommanderEvenWhenOpponentHasOne() {
        gd.playerCommanders.put(player1.getId(), List.of());
        gd.playerCommanders.put(player2.getId(), List.of(new AtraxaPraetorsVoice()));
        Permanent signet = harness.addToBattlefieldAndReturn(player1, new ArcaneSignet());

        harness.activateAbility(player1, 0, null, null);

        assertThat(signet.isTapped()).isTrue();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        for (ManaColor color : ManaColor.values()) {
            assertThat(gd.playerManaPools.get(player1.getId()).get(color)).isZero();
        }
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("With a colorless commander it taps but produces no mana, not even colorless")
    void producesNoManaWithColorlessCommander() {
        gd.playerCommanders.put(player1.getId(), List.of(new KozilekTheGreatDistortion()));
        Permanent signet = harness.addToBattlefieldAndReturn(player1, new ArcaneSignet());

        harness.activateAbility(player1, 0, null, null);

        assertThat(signet.isTapped()).isTrue();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("With two commanders it adds only one mana, of any color in their combined color identities")
    void combinesIdentitiesOfTwoCommanders() {
        gd.playerCommanders.put(player1.getId(), List.of(new TymnaTheWeaver(), new ThrasiosTritonHero()));
        harness.addToBattlefield(player1, new ArcaneSignet());

        harness.activateAbility(player1, 0, null, null);

        PendingInteraction.ColorChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.options()).containsExactlyInAnyOrder("WHITE", "BLUE", "BLACK", "GREEN");

        harness.handleListChoice(player1, "BLUE");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }

    @Test
    @DisplayName("With a one-color commander it adds that color without asking for a choice")
    void addsTheOnlyColorOfMonocoloredCommander() {
        gd.playerCommanders.put(player1.getId(), List.of(new EleshNornGrandCenobite()));
        Permanent signet = harness.addToBattlefieldAndReturn(player1, new ArcaneSignet());

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(signet.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("It can't be activated again while it is tapped")
    void cannotActivateWhileTapped() {
        gd.playerCommanders.put(player1.getId(), List.of(new EleshNornGrandCenobite()));
        harness.addToBattlefield(player1, new ArcaneSignet());
        harness.activateAbility(player1, 0, null, null);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }
}
