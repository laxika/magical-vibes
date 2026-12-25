package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.a.AsForetold;
import com.github.laxika.magicalvibes.cards.b.BlazingRootwalla;
import com.github.laxika.magicalvibes.cards.c.ControlMagic;
import com.github.laxika.magicalvibes.cards.e.EnduringInnocence;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.ImplementOfImprovement;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.Spellbook;
import com.github.laxika.magicalvibes.cards.t.TheVision;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({FelidarGuardian.class, ImplementOfImprovement.class, Ornithopter.class, ControlMagic.class})
class FelidarGuardianTest extends BaseCardTest {

    private void castGuardian() {
        harness.castFromHand(player1, new FelidarGuardian(), "{3}{W}");
    }

    @Test
    @DisplayName("ETB may flicker another permanent you control")
    void flickersChosenPermanent() {
        harness.addToBattlefield(player1, new Ornithopter());
        UUID targetId = harness.getPermanentId(player1, "Ornithopter");
        castGuardian();

        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, targetId);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player1, "Ornithopter");
        assertThat(harness.getPermanentId(player1, "Ornithopter")).isNotEqualTo(targetId);
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .noneMatch(card -> card.getName().equals("Ornithopter"));
    }

    @Test
    @DisplayName("Declining the ETB ability leaves the target unchanged")
    void decliningDoesNotFlicker() {
        harness.addToBattlefield(player1, new Ornithopter());
        UUID targetId = harness.getPermanentId(player1, "Ornithopter");
        castGuardian();

        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, targetId);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(harness.getPermanentId(player1, "Ornithopter")).isEqualTo(targetId);
    }

    @Test
    @DisplayName("The ETB ability is not put on the stack without another legal permanent")
    void noOtherPermanentMeansNoTrigger() {
        castGuardian();

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Felidar Guardian");
    }

    @Test
    @DisplayName("An opponent's permanent is not a legal target")
    void cannotTargetOpponentsPermanent() {
        harness.addToBattlefield(player2, new Ornithopter());
        castGuardian();

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player2, "Ornithopter");
        harness.assertOnBattlefield(player1, "Felidar Guardian");
    }

    @Test
    void flickersNoncreatureArtifactWithoutTriggeringItsGraveyardAbility() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new ImplementOfImprovement());
        artifact.tap();
        castGuardian();
        int handSize = gd.playerHands.get(player1.getId()).size();
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, artifact.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        Permanent returned = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getName().equals("Implement of Improvement"))
                .findFirst().orElseThrow();
        assertThat(returned.getId()).isNotEqualTo(artifact.getId());
        assertThat(returned.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSize);
    }

    @Test
    void stolenPermanentReturnsUnderItsOwnersControl() {
        Ornithopter card = new Ornithopter();
        card.setOwnerId(player2.getId());
        Permanent target = harness.addToBattlefieldAndReturn(player2, card);
        harness.setHand(player1, List.of(new ControlMagic()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castEnchantment(player1, 0, target.getId());
        harness.passBothPriorities();
        castGuardian();
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertNotOnBattlefield(player1, "Ornithopter");
        harness.assertOnBattlefield(player2, "Ornithopter");
        assertThat(harness.getPermanentId(player2, "Ornithopter")).isNotEqualTo(target.getId());
    }

    @Test
    void tokenCopyDoesNotReturnAfterBeingExiled() {
        Ornithopter token = new Ornithopter();
        token.setToken(true);
        Permanent target = harness.addToBattlefieldAndReturn(player1, token);
        castGuardian();
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertNotOnBattlefield(player1, "Ornithopter");
        harness.assertNotOnBattlefield(player2, "Ornithopter");
        harness.assertOnBattlefield(player1, "Felidar Guardian");
    }

    @Test
    void targetLeavingBeforeResolutionIsNotReturned() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
        castGuardian();
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        harness.getPermanentRemovalService().removePermanentToExile(gd, target);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        harness.assertNotOnBattlefield(player1, "Ornithopter");
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(target.getCard());
    }

    @Test
    @CardUsed({JaceBeleren.class})
    @DisplayName("A flickered planeswalker is a new object whose loyalty abilities may be activated again this turn")
    void flickeredPlaneswalkerMayBeActivatedAgain() {
        Permanent jace = harness.addToBattlefieldAndReturn(player1, new JaceBeleren());
        jace.setCounterCount(CounterType.LOYALTY, 3);
        harness.setLibrary(player1, List.of(new Ornithopter(), new Ornithopter()));
        harness.setLibrary(player2, List.of(new Ornithopter(), new Ornithopter()));
        activate(jace, 0);
        assertThatThrownBy(() -> activate(jace, 0)).isInstanceOf(IllegalStateException.class);

        Permanent returned = flicker(jace);

        assertThat(returned.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
        activate(returned, 0);
        assertThat(returned.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
        assertThatThrownBy(() -> activate(returned, 0)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @CardUsed({BlazingRootwalla.class})
    @DisplayName("A flickered permanent may use an ability again that is activated only once each turn")
    void flickeredPermanentMayActivateOnceEachTurnAbilityAgain() {
        Permanent rootwalla = harness.addToBattlefieldAndReturn(player1, new BlazingRootwalla());
        harness.addMana(player1, ManaColor.RED, 2);
        activate(rootwalla, 0);
        assertThatThrownBy(() -> activate(rootwalla, 0)).isInstanceOf(IllegalStateException.class);

        Permanent returned = flicker(rootwalla);
        harness.addMana(player1, ManaColor.RED, 2);

        assertThat(gqs.getEffectivePower(gd, returned)).isEqualTo(1);
        activate(returned, 0);
        assertThat(gqs.getEffectivePower(gd, returned)).isEqualTo(3);
        assertThatThrownBy(() -> activate(returned, 0)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @CardUsed({EnduringInnocence.class})
    @DisplayName("A flickered permanent's ability that triggers only once each turn triggers again")
    void flickeredPermanentTriggersAgain() {
        Permanent innocence = harness.addToBattlefieldAndReturn(player1, new EnduringInnocence());
        harness.setLibrary(player1, List.of(new Ornithopter(), new Ornithopter(), new Ornithopter()));
        int library = 3;
        castOrnithopter();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(library - 1);
        castOrnithopter();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(library - 1);

        flicker(innocence);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(library - 1);

        castOrnithopter();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(library - 2);
        castOrnithopter();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(library - 2);
    }

    @Test
    @CardUsed({TheVision.class, Spellbook.class})
    @DisplayName("A flickered permanent may choose a mode again that was chosen for it this turn")
    void flickeredPermanentMayChooseAModeAgain() {
        String draw = "Technopathy — Draw a card.";
        Permanent vision = harness.addToBattlefieldAndReturn(player1, new TheVision());
        castSpellbook();
        assertThat(offeredModes()).contains(draw).hasSize(3);
        harness.handleListChoice(player1, draw);
        resolveAllTriggers();
        castSpellbook();
        assertThat(offeredModes()).doesNotContain(draw).hasSize(2);
        harness.handleListChoice(player1, offeredModes().getFirst());
        resolveAllTriggers();

        flicker(vision);

        castSpellbook();
        assertThat(offeredModes()).contains(draw).hasSize(3);
    }

    @Test
    @CardUsed({AsForetold.class, GrizzlyBears.class})
    @DisplayName("A flickered permanent offers its once each turn free cast again")
    void flickeredPermanentOffersItsFreeCastAgain() {
        Permanent asForetold = harness.addToBattlefieldAndReturn(player1, new AsForetold());
        asForetold.setCounterCount(CounterType.TIME, 2);
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        assertThatThrownBy(() -> harness.castCreature(player1, 0)).isInstanceOf(IllegalStateException.class);

        Permanent returned = flicker(asForetold);
        returned.setCounterCount(CounterType.TIME, 2);

        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        assertThat(findPermanents(player1, "Grizzly Bears")).hasSize(2);
    }

    /** Casts a Guardian that flickers {@code permanent}, and gives the object it returned as. */
    private Permanent flicker(Permanent permanent) {
        castGuardian();
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, permanent.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        Permanent returned = findPermanent(player1, permanent.getCard().getName());
        assertThat(returned.getId()).isNotEqualTo(permanent.getId());
        return returned;
    }

    private void activate(Permanent permanent, int ability) {
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(permanent), ability,
                null, null);
        harness.passBothPriorities();
    }

    private void castOrnithopter() {
        harness.setHand(player1, List.of(new Ornithopter()));
        harness.castCreature(player1, 0);
        resolveAllTriggers();
    }

    private void castSpellbook() {
        harness.setHand(player1, List.of(new Spellbook()));
        harness.castArtifact(player1, 0);
    }

    private List<String> offeredModes() {
        return gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options();
    }
}
