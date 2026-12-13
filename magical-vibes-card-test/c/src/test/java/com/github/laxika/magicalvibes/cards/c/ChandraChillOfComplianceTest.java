package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.o.Opt;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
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

@CardUsed({ChandraChillOfCompliance.class, GrizzlyBears.class, Island.class, Opt.class, Ornithopter.class,
        Shock.class})
class ChandraChillOfComplianceTest extends BaseCardTest {

    @Test
    @DisplayName("First +1 puts a noncreature, nonland card surveilled into the graveyard into your hand")
    void surveilReturnsNoncreatureNonlandCard() {
        Permanent chandra = addReadyChandra(3);
        Card shock = new Shock();
        harness.setLibrary(player1, List.of(shock, new GrizzlyBears()));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).contains(shock);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(shock);
        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
    }

    @Test
    @DisplayName("First +1 leaves a surveilled creature card in the graveyard")
    void surveilLeavesCreatureInGraveyard() {
        addReadyChandra(3);
        Card bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(bears, new Island()));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(bears);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(bears);
    }

    @Test
    @DisplayName("First +1 leaves a surveilled land card in the graveyard")
    void surveilLeavesLandInGraveyard() {
        addReadyChandra(3);
        Card island = new Island();
        harness.setLibrary(player1, List.of(island, new GrizzlyBears()));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(island);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(island);
    }

    @Test
    @DisplayName("First +1 doesn't put a card kept on top of the library into your hand")
    void surveilKeptOnTopStaysInLibrary() {
        addReadyChandra(3);
        Card shock = new Shock();
        harness.setLibrary(player1, List.of(shock, new GrizzlyBears()));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(shock);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(shock);
    }

    @Test
    @DisplayName("Second +1 adds blue mana that can cast a noncreature spell")
    void restrictedManaCastsNoncreatureSpell() {
        Permanent chandra = addReadyChandra(3);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new Opt()));
        harness.castInstant(player1, 0);

        assertThat(gd.stack).anyMatch(e -> e.getCard().getName().equals("Opt"));
        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
    }

    @Test
    @DisplayName("Second +1's mana can't be spent on a creature spell")
    void restrictedManaCannotCastCreatureSpell() {
        addReadyChandra(3);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("−X taps target creature and puts X stun counters on it")
    void minusXTapsCreatureAndStuns() {
        Permanent chandra = addReadyChandra(5);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.activateAbility(player1, 0, 2, 3, bears.getId());
        harness.passBothPriorities();

        assertThat(bears.isTapped()).isTrue();
        assertThat(bears.getCounterCount(CounterType.STUN)).isEqualTo(3);
        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
    }

    @Test
    @DisplayName("−X can target an artifact")
    void minusXTargetsArtifact() {
        addReadyChandra(5);
        Permanent ornithopter = harness.addToBattlefieldAndReturn(player2, new Ornithopter());

        harness.activateAbility(player1, 0, 2, 2, ornithopter.getId());
        harness.passBothPriorities();

        assertThat(ornithopter.isTapped()).isTrue();
        assertThat(ornithopter.getCounterCount(CounterType.STUN)).isEqualTo(2);
    }

    @Test
    @DisplayName("−X can't target a land")
    void minusXCantTargetLand() {
        Permanent chandra = addReadyChandra(5);
        Permanent island = harness.addToBattlefieldAndReturn(player2, new Island());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 2, 1, island.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
    }

    @Test
    @DisplayName("−6 creates an emblem that draws a card whenever you cast a spell")
    void minusSixEmblemDrawsOnCast() {
        addReadyChandra(6);

        harness.activateAbility(player1, 0, 3, null, null);
        harness.passBothPriorities();
        assertThat(gd.emblems).hasSize(1);

        harness.setLibrary(player1, List.of(new Island(), new Island(), new Island()));
        harness.setHand(player1, List.of(new Opt()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0);
        int handAfterCast = gd.playerHands.get(player1.getId()).size();

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handAfterCast + 1);
    }

    private Permanent addReadyChandra(int loyalty) {
        Permanent permanent = harness.addToBattlefieldAndReturn(player1, new ChandraChillOfCompliance());
        permanent.setCounterCount(CounterType.LOYALTY, loyalty);
        permanent.setSummoningSick(false);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return permanent;
    }
}
