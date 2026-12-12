package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.c.ChandraNalaar;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.RagingGoblin;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TerminalCriticism.class, AirElemental.class, RagingGoblin.class, ChandraNalaar.class, GrizzlyBears.class})
class TerminalCriticismTest extends BaseCardTest {

    @Test
    @DisplayName("Destroys a blue creature and its caster gains 1 life")
    void destroysBlueCreatureAndGainsLife() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        cast(target);

        harness.assertNotOnBattlefield(player2, "Air Elemental");
        harness.assertInGraveyard(player2, "Air Elemental");
        assertThat(gd.getLife(player1.getId())).isEqualTo(21);
    }

    @Test
    @DisplayName("Destroys a red creature")
    void destroysRedCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());
        cast(target);

        harness.assertInGraveyard(player2, "Raging Goblin");
    }

    @Test
    @DisplayName("Destroys a red planeswalker")
    void destroysRedPlaneswalker() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new ChandraNalaar());
        target.setCounterCount(CounterType.LOYALTY, 6);
        cast(target);

        harness.assertInGraveyard(player2, "Chandra Nalaar");
        assertThat(gd.getLife(player1.getId())).isEqualTo(21);
    }

    @Test
    @DisplayName("Rejects a creature that is neither blue nor red")
    void rejectsNonBlueNonRedCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new TerminalCriticism()));
        addMana();

        assertThatThrownBy(() -> harness.castInstant(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void cast(Permanent target) {
        harness.setHand(player1, List.of(new TerminalCriticism()));
        addMana();
        harness.castAndResolveInstant(player1, 0, target.getId());
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
    }
}
