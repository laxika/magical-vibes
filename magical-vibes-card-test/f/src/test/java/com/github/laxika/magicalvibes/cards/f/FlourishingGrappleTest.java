package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.c.ChandraNalaar;
import com.github.laxika.magicalvibes.cards.c.ColossalDreadmaw;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.RagingGoblin;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({FlourishingGrapple.class, ChandraNalaar.class, ColossalDreadmaw.class, GrizzlyBears.class,
        RagingGoblin.class, SerraAngel.class})
class FlourishingGrappleTest extends BaseCardTest {

    @Test
    @DisplayName("Opponent's white creature loses all abilities until end of turn and is dealt damage equal to your creature's power")
    void losesAbilitiesAndIsDealtDamage() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent angel = harness.addToBattlefieldAndReturn(player2, new SerraAngel());
        prepareSpell();

        harness.castAndResolveInstant(player1, 0, List.of(angel.getId(), bear.getId()));

        assertThat(angel.getMarkedDamage()).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, angel, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, angel, Keyword.VIGILANCE)).isFalse();
        harness.assertInGraveyard(player1, "Flourishing Grapple");
    }

    @Test
    @DisplayName("The lost abilities return at end of turn")
    void abilitiesReturnAtEndOfTurn() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent angel = harness.addToBattlefieldAndReturn(player2, new SerraAngel());
        prepareSpell();

        harness.castAndResolveInstant(player1, 0, List.of(angel.getId(), bear.getId()));
        harness.passUntilWithNoAttackers(player1, TurnStep.CLEANUP);

        assertThat(gqs.hasKeyword(gd, angel, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Kills a red creature with enough damage")
    void killsRedCreature() {
        Permanent dreadmaw = harness.addToBattlefieldAndReturn(player1, new ColossalDreadmaw());
        Permanent goblin = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());
        prepareSpell();

        harness.castAndResolveInstant(player1, 0, List.of(goblin.getId(), dreadmaw.getId()));

        harness.assertInGraveyard(player2, "Raging Goblin");
    }

    @Test
    @DisplayName("Can target a red planeswalker an opponent controls, removing loyalty")
    void damagesRedPlaneswalker() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent chandra = harness.addToBattlefieldAndReturn(player2, new ChandraNalaar());
        chandra.setCounterCount(CounterType.LOYALTY, 6);
        prepareSpell();

        harness.castAndResolveInstant(player1, 0, List.of(chandra.getId(), bear.getId()));

        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
    }

    @Test
    @DisplayName("Cannot target an opponent's creature that is neither red nor white")
    void cannotTargetGreenCreature() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opposingBear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        prepareSpell();

        assertThatThrownBy(() -> harness.castInstant(player1, 0, List.of(opposingBear.getId(), bear.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a red or white creature you control as the first target")
    void cannotTargetOwnRedCreature() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent ownGoblin = harness.addToBattlefieldAndReturn(player1, new RagingGoblin());
        prepareSpell();

        assertThatThrownBy(() -> harness.castInstant(player1, 0, List.of(ownGoblin.getId(), bear.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("No damage is dealt if your creature leaves, but the target still loses its abilities")
    void noDamageWhenSourceLeaves() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent angel = harness.addToBattlefieldAndReturn(player2, new SerraAngel());
        prepareSpell();

        harness.castInstant(player1, 0, List.of(angel.getId(), bear.getId()));
        gd.playerBattlefields.get(player1.getId()).remove(bear);
        harness.passBothPriorities();

        assertThat(angel.getMarkedDamage()).isZero();
        assertThat(gqs.hasKeyword(gd, angel, Keyword.FLYING)).isFalse();
    }

    private void prepareSpell() {
        harness.setHand(player1, List.of(new FlourishingGrapple()));
        harness.addMana(player1, ManaColor.GREEN, 1);
    }
}
