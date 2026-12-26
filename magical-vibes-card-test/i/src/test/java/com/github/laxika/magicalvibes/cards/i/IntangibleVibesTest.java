package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.cards.w.WakeTheReflections;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.rules.DepartureHistory;
import com.github.laxika.magicalvibes.model.rules.ZoneMoveHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({IntangibleVibes.class, GrizzlyBears.class, IntangibleVirtue.class,
        Unsummon.class, WakeTheReflections.class})
class IntangibleVibesTest extends BaseCardTest {

    @Test
    void makesAllCreaturesTokensAndTheyCeaseAfterLeavingBattlefield() {
        harness.addToBattlefield(player1, new IntangibleVibes());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        assertThat(gqs.isToken(gd, bears)).isTrue();

        harness.getPermanentRemovalService().destroyPermanentToGraveyard(gd, bears);
        assertThat(gd.playerGraveyards.get(player2.getId())).extracting("name")
                .containsExactly("Grizzly Bears");
        harness.passBothPriorities();
        harness.assertNotInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("A creature made a token dies as a token in this turn's history, not as a nontoken card")
    void creatureMadeATokenDiesAsATokenInTheTurnHistory() {
        harness.addToBattlefield(player1, new IntangibleVibes());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.getPermanentRemovalService().destroyPermanentToGraveyard(gd, bears);

        assertThat(DepartureHistory.creatureDeaths(gd.turnHistory())).singleElement()
                .matches(DepartureHistory::wasToken);
        assertThat(DepartureHistory.countNontokenCreatureDeathsUnder(gd.turnHistory(), player2.getId())).isZero();
        assertThat(DepartureHistory.cardIdsPutIntoGraveyardFromBattlefield(gd.turnHistory(), card -> true)).isEmpty();
        assertThat(ZoneMoveHistory.cardMoves(gd.turnHistory()))
                .filteredOn(move -> move.to() == Zone.GRAVEYARD).singleElement()
                .matches(ZoneMoveHistory.CardMove::isToken);
    }

    @Test
    void affectsBothPlayersCreaturesButNotNoncreatures() {
        Permanent vibes = harness.addToBattlefieldAndReturn(player1, new IntangibleVibes());
        Permanent ownBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opposingBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        assertThat(gqs.isToken(gd, ownBears)).isTrue();
        assertThat(gqs.isToken(gd, opposingBears)).isTrue();
        assertThat(gqs.isToken(gd, vibes)).isFalse();
    }

    @Test
    void creaturesStopBeingTokensWhenVibesLeaves() {
        Permanent vibes = harness.addToBattlefieldAndReturn(player1, new IntangibleVibes());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        assertThat(gqs.isToken(gd, bears)).isTrue();

        harness.getPermanentRemovalService().destroyPermanentToGraveyard(gd, vibes);
        harness.passBothPriorities();

        assertThat(gqs.isToken(gd, bears)).isFalse();
        harness.assertInGraveyard(player1, "Intangible Vibes");
        harness.getPermanentRemovalService().destroyPermanentToGraveyard(gd, bears);
        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    void bouncedCreatureCeasesToExistInItsOwnersHand() {
        harness.addToBattlefield(player1, new IntangibleVibes());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player1, 0, bears.getId());

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertNotInHand(player2, "Grizzly Bears");
        harness.assertNotInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("An exiled creature ceases to exist at the next state-based check, in no zone and with a log entry")
    void exiledCreatureCeasesToExist() {
        assertCeasesToExistAfterLeavingFor(Destination.exile());
    }

    @Test
    @DisplayName("A creature put into a library ceases to exist at the next state-based check")
    void creaturePutIntoLibraryCeasesToExist() {
        assertCeasesToExistAfterLeavingFor(Destination.libraryToShuffle());
    }

    private void assertCeasesToExistAfterLeavingFor(Destination destination) {
        harness.addToBattlefield(player1, new IntangibleVibes());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.depart(DepartureBatch.moving(List.of(bears), destination));
        assertThat(ceaseLogCount()).isZero();
        harness.runStateBasedActions();
        harness.runStateBasedActions();

        assertThat(ceaseLogCount()).isEqualTo(1);
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).extracting(card -> card.getId())
                .doesNotContain(bears.getOriginalCard().getId());
    }

    private long ceaseLogCount() {
        return gd.gameLog.stream().filter(entry -> entry.plainText().equals("Grizzly Bears ceases to exist.")).count();
    }

    @Test
    void bouncedCreatureBrieflyEntersHandBeforeStateBasedActions() {
        harness.addToBattlefield(player1, new IntangibleVibes());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.getPermanentRemovalService().removePermanentToHand(gd, bears);

        harness.assertInHand(player2, "Grizzly Bears");
        harness.passBothPriorities();
        harness.assertNotInHand(player2, "Grizzly Bears");
    }

    @Test
    void tokenAnthemAppliesToCreaturesMadeTokensByVibes() {
        harness.addToBattlefield(player1, new IntangibleVibes());
        harness.addToBattlefield(player1, new IntangibleVirtue());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opposingBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.VIGILANCE)).isTrue();
        assertThat(gqs.getEffectivePower(gd, opposingBears)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, opposingBears, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    void populateCanCopyACreatureMadeATokenByVibes() {
        harness.addToBattlefield(player1, new IntangibleVibes());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new WakeTheReflections()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Grizzly Bears"))
                .hasSize(2);
    }

    @Test
    @CardUsed({IntangibleVibes.class, GrizzlyBears.class})
    @DisplayName("A creature that leaves together with Intangible Vibes leaves as a token and ceases to exist")
    void creatureLeavingTogetherWithVibesLeavesAsAToken() {
        Permanent vibes = harness.addToBattlefieldAndReturn(player1, new IntangibleVibes());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.depart(DepartureBatch.of(List.of(
                DepartureIntent.destroy(vibes.getId(), false),
                DepartureIntent.destroy(bears.getId(), false))));

        assertThat(DepartureHistory.creatureDeaths(gd.turnHistory())).singleElement()
                .matches(DepartureHistory::wasToken);
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Intangible Vibes");
        harness.assertNotInGraveyard(player2, "Grizzly Bears");
    }
}
