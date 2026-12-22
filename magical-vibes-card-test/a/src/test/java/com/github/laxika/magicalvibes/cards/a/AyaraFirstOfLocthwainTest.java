package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.Gravecrawler;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Moonlace;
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

@CardUsed({AyaraFirstOfLocthwain.class, Forest.class, Gravecrawler.class, GrizzlyBears.class, Moonlace.class})
class AyaraFirstOfLocthwainTest extends BaseCardTest {

    @Test
    @DisplayName("Ayara drains each opponent for itself and another black creature entering")
    void drainsForAyaraAndAnotherBlackCreatureEntering() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        harness.castFromHand(player1, new AyaraFirstOfLocthwain(), "{B}{B}{B}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(21);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);

        harness.castFromHand(player1, new Gravecrawler(), "{B}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(22);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Ayara does not trigger for a nonblack creature or an opponent's black creature")
    void doesNotTriggerForNonblackOrOpponentCreature() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new AyaraFirstOfLocthwain());

        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player2, new Gravecrawler(), "{B}");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Ayara sacrifices another black creature to draw a card")
    void sacrificesAnotherBlackCreatureToDraw() {
        Permanent ayara = addAyaraReady(player1);
        harness.addToBattlefield(player1, new Gravecrawler());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest()));

        harness.activateAbility(player1, 0, null, null);

        harness.assertInGraveyard(player1, "Gravecrawler");
        assertThat(ayara.isTapped()).isTrue();

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerHands.get(player1.getId()).getFirst().getName()).isEqualTo("Forest");
    }

    @Test
    @DisplayName("Ayara cannot sacrifice itself or a nonblack creature")
    void cannotSacrificeItselfOrNonblackCreature() {
        addAyaraReady(player1);
        harness.addToBattlefield(player1, new GrizzlyBears());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    private Permanent addAyaraReady(Player player) {
        Permanent permanent = harness.addToBattlefieldAndReturn(player, new AyaraFirstOfLocthwain());
        permanent.setSummoningSick(false);
        return permanent;
    }

    @Test
    @CardUsed({AyaraFirstOfLocthwain.class, Moonlace.class})
    @DisplayName("Ayara triggers for its own entry even when its spell became colorless")
    void colorlessAyaraStillTriggersForItself() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new AyaraFirstOfLocthwain(), new Moonlace()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castCreature(player1, 0);
        harness.castInstant(player1, 0, gd.stack.getFirst().getCard().getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        harness.assertLife(player1, 21);
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("A summoning-sick Ayara cannot activate its tap ability")
    void summoningSicknessPreventsActivation() {
        Permanent ayara = harness.addToBattlefieldAndReturn(player1, new AyaraFirstOfLocthwain());
        ayara.setSummoningSick(true);
        harness.addToBattlefield(player1, new Gravecrawler());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Gravecrawler");
        assertThat(ayara.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A tapped Ayara cannot activate or sacrifice a creature")
    void tappedAyaraCannotActivate() {
        Permanent ayara = addAyaraReady(player1);
        ayara.tap();
        harness.addToBattlefield(player1, new Gravecrawler());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Gravecrawler");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Ayara cannot sacrifice an opponent's black creature")
    void cannotSacrificeOpponentsCreature() {
        Permanent ayara = addAyaraReady(player1);
        harness.addToBattlefield(player2, new Gravecrawler());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player2, "Gravecrawler");
        assertThat(ayara.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed({AyaraFirstOfLocthwain.class, Forest.class, Gravecrawler.class})
    @DisplayName("Ayara's controller chooses which of several other black creatures to sacrifice")
    void choosesWhichBlackCreatureToSacrifice() {
        addAyaraReady(player1);
        Permanent kept = harness.addToBattlefieldAndReturn(player1, new Gravecrawler());
        Permanent sacrificed = harness.addToBattlefieldAndReturn(player1, new Gravecrawler());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest()));

        harness.activateAbility(player1, 0, null, null);
        harness.handlePermanentChosen(player1, sacrificed.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(kept).doesNotContain(sacrificed);
        harness.assertInHand(player1, "Forest");
    }

    @Test
    @CardUsed({AyaraFirstOfLocthwain.class, Gravecrawler.class, Moonlace.class})
    @DisplayName("A black creature that became colorless cannot be sacrificed to Ayara")
    void cannotSacrificeCreatureThatBecameColorless() {
        Permanent ayara = addAyaraReady(player1);
        Permanent gravecrawler = harness.addToBattlefieldAndReturn(player1, new Gravecrawler());
        harness.setHand(player1, List.of(new Moonlace()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, gravecrawler.getId());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Gravecrawler");
        assertThat(ayara.isTapped()).isFalse();
    }

    @Test
    @CardUsed({AyaraFirstOfLocthwain.class, Gravecrawler.class, Moonlace.class})
    @DisplayName("Ayara does not trigger for another creature whose spell became colorless")
    void doesNotTriggerForAnotherCreatureThatEntersColorless() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new AyaraFirstOfLocthwain());
        harness.setHand(player1, List.of(new Gravecrawler(), new Moonlace()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castCreature(player1, 0);
        harness.castAndResolveInstant(player1, 0, gd.stack.getFirst().getCard().getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Gravecrawler");
        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @CardUsed({AyaraFirstOfLocthwain.class, Forest.class, Gravecrawler.class})
    @DisplayName("Sacrificing the entering creature in response draws first and does not stop the drain")
    void sacrificingEnteringCreatureInResponseDoesNotStopDrain() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        addAyaraReady(player1);
        harness.setLibrary(player1, List.of(new Forest()));
        harness.castFromHand(player1, new Gravecrawler(), "{B}");
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        harness.activateAbility(player1, 0, null, null);
        harness.assertInGraveyard(player1, "Gravecrawler");
        assertThat(gd.stack).hasSize(2);

        harness.passBothPriorities();
        harness.assertInHand(player1, "Forest");
        harness.assertLife(player2, 20);

        harness.passBothPriorities();
        harness.assertLife(player1, 21);
        harness.assertLife(player2, 19);
    }
}
