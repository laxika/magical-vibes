package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.n.Negate;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SternDismissal;
import com.github.laxika.magicalvibes.cards.t.Twincast;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArastaOfTheEndlessWeb.class, Divination.class, GrizzlyBears.class, Shock.class})
class ArastaOfTheEndlessWebTest extends BaseCardTest {

    @Test
    @DisplayName("An opponent's instant creates a 1/2 green Spider token with reach")
    void opponentInstantCreatesSpiderTokenWithReach() {
        setUpArasta();
        UUID bearId = harness.getPermanentId(player1, "Grizzly Bears");
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, bearId);

        assertThat(countPermanents(player1, "Spider")).isEqualTo(1);
        Permanent spider = findPermanent(player1, "Spider");
        assertThat(gqs.getEffectivePower(gd, spider)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, spider)).isEqualTo(2);
        assertThat(gqs.getEffectiveColors(gd, spider)).containsExactly(CardColor.GREEN);
        assertThat(gqs.hasKeyword(gd, spider, Keyword.REACH)).isTrue();
    }

    @Test
    @DisplayName("An opponent's sorcery creates a Spider token")
    void opponentSorceryCreatesSpiderToken() {
        setUpArasta();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Divination()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castAndResolveSorcery(player2, 0, 0);

        assertThat(countPermanents(player1, "Spider")).isEqualTo(1);
    }

    @Test
    @DisplayName("An opponent's creature spell doesn't create a Spider token")
    void opponentCreatureSpellDoesNotCreateSpiderToken() {
        setUpArasta();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);

        harness.castCreature(player2, 0);
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Spider")).isZero();
    }

    @Test
    @DisplayName("Your own instant doesn't create a Spider token")
    void ownInstantDoesNotCreateSpiderToken() {
        setUpArasta();
        UUID bearId = harness.getPermanentId(player1, "Grizzly Bears");
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, bearId);

        assertThat(countPermanents(player1, "Spider")).isZero();
    }

    @Test
    @DisplayName("Your own sorcery doesn't create a Spider token")
    void ownSorceryDoesNotCreateSpiderToken() {
        setUpArasta();
        harness.setHand(player1, List.of(new Divination()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(countPermanents(player1, "Spider")).isZero();
    }

    @Test
    @CardUsed(SternDismissal.class)
    @DisplayName("The Spider token is created before the opponent's spell resolves")
    void spiderIsCreatedBeforeOpponentsSpellResolves() {
        harness.addToBattlefield(player1, new ArastaOfTheEndlessWeb());
        UUID arastaId = harness.getPermanentId(player1, "Arasta of the Endless Web");
        harness.setHand(player2, List.of(new SternDismissal()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castInstant(player2, 0, arastaId);
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Spider")).isEqualTo(1);
        harness.assertOnBattlefield(player1, "Arasta of the Endless Web");
        assertThat(countPermanents(player2, "Spider")).isZero();

        harness.passBothPriorities();
        harness.assertInHand(player1, "Arasta of the Endless Web");
    }

    @Test
    @CardUsed(SternDismissal.class)
    @DisplayName("Each spell cast creates a Spider token even if Arasta leaves before the first trigger resolves")
    void eachCastTriggersEvenWhenArastaLeavesAndOriginalSpellLosesItsTarget() {
        harness.addToBattlefield(player1, new ArastaOfTheEndlessWeb());
        UUID arastaId = harness.getPermanentId(player1, "Arasta of the Endless Web");
        harness.setHand(player2, List.of(new SternDismissal(), new SternDismissal()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstant(player2, 0, arastaId);
        harness.castInstant(player2, 0, arastaId);
        resolveAllTriggers();

        harness.assertInHand(player1, "Arasta of the Endless Web");
        harness.assertNotOnBattlefield(player1, "Arasta of the Endless Web");
        assertThat(countPermanents(player1, "Spider")).isEqualTo(2);
        assertThat(countPermanents(player2, "Spider")).isZero();
    }

    @Test
    @CardUsed(Negate.class)
    @DisplayName("A Spider token is still created when the opponent's spell is countered")
    void counteredSpellStillCreatesSpiderToken() {
        setUpArasta();
        UUID bearId = harness.getPermanentId(player1, "Grizzly Bears");
        Shock shock = new Shock();
        harness.setHand(player2, List.of(shock));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.setHand(player1, List.of(new Negate()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castInstant(player2, 0, bearId);
        harness.castAndResolveInstant(player1, 0, shock.getId());

        harness.assertInGraveyard(player2, "Shock");
        assertThat(countPermanents(player1, "Spider")).isZero();

        resolveAllTriggers();

        assertThat(countPermanents(player1, "Spider")).isEqualTo(1);
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @CardUsed(Twincast.class)
    @DisplayName("A copy of a spell put onto the stack by an opponent isn't cast and creates no Spider token")
    void opponentsSpellCopyDoesNotCreateSpiderToken() {
        setUpArasta();
        Divination divination = new Divination();
        harness.setHand(player1, List.of(divination));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, divination.getId());
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
        assertThat(countPermanents(player1, "Spider")).isEqualTo(1);
    }

    private void setUpArasta() {
        harness.addToBattlefield(player1, new ArastaOfTheEndlessWeb());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }
}
