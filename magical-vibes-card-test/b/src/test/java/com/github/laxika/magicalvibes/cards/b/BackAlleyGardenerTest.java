package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.d.DryadArbor;
import com.github.laxika.magicalvibes.cards.f.FieldOfRuin;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.r.RaiseTheAlarm;
import com.github.laxika.magicalvibes.cards.v.VexyrIchTekiksHeir;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BackAlleyGardener.class, FieldOfRuin.class, Forest.class, GrizzlyBears.class, GiantGrowth.class,
        RaiseTheAlarm.class, VexyrIchTekiksHeir.class, GrafdiggersCage.class,
        DryadArbor.class})
class BackAlleyGardenerTest extends BaseCardTest {

    @Test
    @DisplayName("Seeks any land card onto the battlefield tapped when another creature enters")
    void seeksAnyLandOntoTheBattlefieldTappedWhenAnotherCreatureEnters() {
        addCreatureReady(player1, new BackAlleyGardener());
        GiantGrowth giantGrowth = new GiantGrowth();
        harness.setLibrary(player1, List.of(new FieldOfRuin(), giantGrowth));
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        Permanent land = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().hasType(CardType.LAND))
                .findFirst()
                .orElseThrow();
        assertThat(land.isTapped()).isTrue();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(giantGrowth);
    }

    @Test
    @DisplayName("Triggers only once each turn")
    void triggersOnlyOnceEachTurn() {
        addCreatureReady(player1, new BackAlleyGardener());
        harness.setLibrary(player1, List.of(new Forest(), new FieldOfRuin()));
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().hasType(CardType.LAND)))
                .hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Triggers again when a creature enters under your control on the next turn")
    void triggersAgainOnTheNextTurn() {
        addCreatureReady(player1, new BackAlleyGardener());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.enterBattlefieldAndReturn(player1, new GrizzlyBears());
        resolveAllTriggers();
        assertThat(countPermanents(player1, "Forest")).isEqualTo(1);

        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);
        harness.enterBattlefieldAndReturn(player1, new GrizzlyBears());
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Forest")).isEqualTo(2);
    }

    @Test
    @DisplayName("Triggers once when two creature tokens enter at the same time")
    void triggersOnceForSimultaneousTokens() {
        addCreatureReady(player1, new BackAlleyGardener());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setHand(player1, List.of(new RaiseTheAlarm()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castInstant(player1, 0);
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Forest")).isEqualTo(1);
    }

    @Test
    @DisplayName("Doesn't trigger when it enters itself")
    void doesNotTriggerForItself() {
        harness.setLibrary(player1, List.of(new Forest()));

        harness.enterBattlefieldAndReturn(player1, new BackAlleyGardener());

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Doesn't trigger when a creature enters under an opponent's control")
    void doesNotTriggerForOpponentsCreature() {
        addCreatureReady(player1, new BackAlleyGardener());
        harness.setLibrary(player1, List.of(new Forest()));

        harness.enterBattlefieldAndReturn(player2, new GrizzlyBears());

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Puts nothing onto the battlefield when the library has no land card")
    void findsNothingWithoutLandCard() {
        addCreatureReady(player1, new BackAlleyGardener());
        GiantGrowth giantGrowth = new GiantGrowth();
        harness.setLibrary(player1, List.of(giantGrowth));

        harness.enterBattlefieldAndReturn(player1, new GrizzlyBears());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(giantGrowth);
    }

    @Test
    @DisplayName("Seeking a land triggers \"whenever you seek one or more cards\" abilities")
    void seekingTriggersSeekAbilities() {
        addCreatureReady(player1, new BackAlleyGardener());
        addCreatureReady(player1, new VexyrIchTekiksHeir());
        harness.setLibrary(player1, List.of(new Forest()));

        harness.enterBattlefieldAndReturn(player1, new GrizzlyBears());
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Forest")).isEqualTo(1);
        assertThat(countPermanents(player1, "Phyrexian Golem")).isEqualTo(1);
    }

    @Test
    @DisplayName("Grafdigger's Cage doesn't stop a sought creature land: it enters from the hand the seek put it in")
    void grafdiggersCageDoesNotStopTheSoughtCreatureLand() {
        harness.addToBattlefield(player2, new GrafdiggersCage());
        addCreatureReady(player1, new BackAlleyGardener());
        harness.setLibrary(player1, List.of(new DryadArbor()));
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(findPermanent(player1, "Dryad Arbor").isTapped()).isTrue();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }
}
