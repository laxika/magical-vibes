package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.cards.g.GlacialRay;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.Mulldrifter;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.StartingTownNpc;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.ControlPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** The named-way casts of {@link TestCasts}, each one cast request through the game's cast route. */
@CardUsed({Mulldrifter.class, StartingTownNpc.class, Island.class, Shock.class, GlacialRay.class})
@DisplayName("Test fixture named-way casts")
class TestCastsTest extends BaseCardTest {

    @Test
    @DisplayName("An evoke cast evokes the creature even while a static effect grants it an Adventure")
    void evokeCastEvokesDespiteAGrantedAdventure() {
        harness.addToBattlefield(player1, new StartingTownNpc());
        Mulldrifter mulldrifter = new Mulldrifter();
        harness.setHand(player1, List.of(mulldrifter));
        harness.setLibrary(player1, List.of(new Island(), new Island(), new Island()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        casts.playCardWithEvoke(player1, 0, 0, null, null, List.of());

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.isCastWithAdventure()).isFalse();
            assertThat(entry.getCard().getId()).isEqualTo(mulldrifter.getId());
        });
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A controller's splice cast splices from the controlled player's hand")
    void controllersSpliceCastUsesTheControlledPlayersHand() {
        Card arcaneShock = new Shock().createRuntimeCopy();
        arcaneShock.setSubtypes(List.of(CardSubtype.ARCANE));
        GlacialRay ray = new GlacialRay();
        harness.setHand(player2, List.of(arcaneShock, ray));
        harness.setHand(player1, List.of());
        harness.addMana(player2, ManaColor.RED, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.inMutationScope(() -> gd.putFloatingEffect(FloatingContinuousEffect.onPlayer("Mindslaver", null,
                player1.getId(), new ControlPlayerEffect(player1.getId(), false), player2.getId(),
                Duration.THROUGH_AFFECTED_PLAYERS_NEXT_TURN)));
        harness.setLife(player1, 20);

        casts.playCardWithSplice(player1, 0, 0, player1.getId(), null, List.of(), List.of(1));

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getControllerId()).isEqualTo(player2.getId()));
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(ray);
        harness.passBothPriorities();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(16);
    }
}
