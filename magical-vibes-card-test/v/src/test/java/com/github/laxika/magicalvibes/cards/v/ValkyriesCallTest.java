package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.b.BishopOfWings;
import com.github.laxika.magicalvibes.cards.d.DoublingSeason;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Murder;
import com.github.laxika.magicalvibes.cards.s.StarlitAngel;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ValkyriesCall.class, BishopOfWings.class, DoublingSeason.class, GrizzlyBears.class, Murder.class, StarlitAngel.class})
class ValkyriesCallTest extends BaseCardTest {

    @Test
    @DisplayName("Returns a nontoken non-Angel creature with a counter, flying, and Angel subtype")
    void returnsNontokenNonAngelCreatureWithRiders() {
        harness.addToBattlefield(player1, new ValkyriesCall());
        harness.addToBattlefield(player1, new GrizzlyBears());

        destroyWithMurder(player2, player1, "Grizzly Bears");
        harness.passBothPriorities();

        Permanent returned = findPermanents(player1, "Grizzly Bears").getFirst();
        assertThat(returned.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, returned, Keyword.FLYING)).isTrue();
        assertThat(PermanentGrants.subtypesOf(gd, returned)).contains(CardSubtype.ANGEL);
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Does not return an Angel or a token")
    void doesNotReturnAngelOrToken() {
        harness.addToBattlefield(player1, new ValkyriesCall());
        harness.addToBattlefield(player1, new BishopOfWings());
        harness.addToBattlefield(player1, new StarlitAngel());

        destroyWithMurder(player2, player1, "Starlit Angel");
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Starlit Angel");
        assertThat(findPermanents(player1, "Spirit")).hasSize(1);
        destroyWithMurder(player2, player1, "Spirit");

        assertThat(gd.stack).isEmpty();
        assertThat(findPermanents(player1, "Spirit")).isEmpty();
    }

    @Test
    @DisplayName("A returned creature is an Angel when it dies again and is not returned again")
    void doesNotReturnPreviouslyReturnedCreatureAgain() {
        harness.addToBattlefield(player1, new ValkyriesCall());
        harness.addToBattlefield(player1, new GrizzlyBears());

        destroyWithMurder(player2, player1, "Grizzly Bears");
        harness.passBothPriorities();
        destroyWithMurder(player2, player1, "Grizzly Bears");

        assertThat(gd.stack).isEmpty();
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Does not return an opponent's creature")
    void doesNotReturnOpponentsCreature() {
        harness.addToBattlefield(player1, new ValkyriesCall());
        harness.addToBattlefield(player2, new GrizzlyBears());

        destroyWithMurder(player1, player2, "Grizzly Bears");

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("The returned creature enters as an Angel and triggers Bishop of Wings")
    void returnedCreatureTriggersAngelEntryAbility() {
        harness.addToBattlefield(player1, new ValkyriesCall());
        harness.addToBattlefield(player1, new BishopOfWings());
        harness.addToBattlefield(player1, new GrizzlyBears());
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        destroyWithMurder(player2, player1, "Grizzly Bears");
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player1, lifeBefore + 4);
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Doubling Season doubles the counter on the returned creature")
    void doublesReturnCounter() {
        harness.addToBattlefield(player1, new ValkyriesCall());
        harness.addToBattlefield(player1, new DoublingSeason());
        harness.addToBattlefield(player1, new GrizzlyBears());

        destroyWithMurder(player2, player1, "Grizzly Bears");
        harness.passBothPriorities();

        Permanent returned = findPermanents(player1, "Grizzly Bears").getFirst();
        assertThat(returned.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    private void destroyWithMurder(Player caster, Player targetController, String targetName) {
        harness.forceActivePlayer(caster);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(caster, List.of(new Murder()));
        harness.addMana(caster, ManaColor.BLACK, 3);

        UUID targetId = harness.getPermanentId(targetController, targetName);
        harness.castAndResolveInstant(caster, 0, targetId);
    }

    @Test
    @DisplayName("A creature you control but don't own returns under its owner's control as a flying Angel")
    void returnsACreatureAnotherPlayerOwnsToItsOwner() {
        harness.addToBattlefield(player1, new ValkyriesCall());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        setOwnerAndController(bears, player2, player1);

        destroyWithMurder(player2, player1, "Grizzly Bears");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        Permanent returned = findPermanent(player2, "Grizzly Bears");
        assertThat(returned.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, returned, Keyword.FLYING)).isTrue();
        assertThat(PermanentGrants.subtypesOf(gd, returned)).contains(CardSubtype.ANGEL);
    }
}
