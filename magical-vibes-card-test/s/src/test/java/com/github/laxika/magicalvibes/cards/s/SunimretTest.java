package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.a.AvenMindcensor;
import com.github.laxika.magicalvibes.cards.d.DemonicTutor;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Sunimret.class, DemonicTutor.class, GrizzlyBears.class, AvenMindcensor.class, Swamp.class})
class SunimretTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles all creatures")
    void exilesAllCreatures() {
        Card firstCreature = new GrizzlyBears();
        Card secondCreature = new GrizzlyBears();
        harness.addToBattlefield(player1, firstCreature);
        harness.addToBattlefield(player2, secondCreature);
        Card sunimret = new Sunimret();

        harness.castFromHand(player1, sunimret, "{4}{B}{B}");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.exiledCards).extracting(entry -> entry.card())
                .containsExactlyInAnyOrder(firstCreature, secondCreature);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(sunimret);
    }

    @Test
    @DisplayName("Offered from the bottom of the library before a search, cast for its reverse miracle cost, then the search goes on")
    void offersBottomCardBeforeLibrarySearchAndResumesSearchAfterCast() {
        Card sunimret = new Sunimret();
        Card searchedCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(searchedCard, sunimret));
        Card tutor = new DemonicTutor();
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castFromHand(player1, tutor, "{1}{B}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).containsExactly(searchedCard);
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(sunimret);
        assertThat(gd.stack).anyMatch(entry -> entry.getEntryType() == StackEntryType.SORCERY_SPELL
                && entry.getCard().getId().equals(sunimret.getId())
                && entry.isAlternateCost());

        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(sunimret);
    }

    @Test
    @DisplayName("Declining the reverse miracle leaves it in the library for the search to find")
    void decliningReverseMiracleLeavesSunimretAvailableToSearchFor() {
        Card sunimret = new Sunimret();
        harness.setLibrary(player1, List.of(new GrizzlyBears(), sunimret));

        harness.castFromHand(player1, new DemonicTutor(), "{1}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).contains(sunimret);
        harness.handleCardChosen(player1, search.params().cards().indexOf(sunimret));

        assertThat(gd.playerHands.get(player1.getId())).contains(sunimret);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(sunimret.getId()));
    }

    @Test
    @DisplayName("Not offered when it isn't the bottom card of the library")
    void doesNotOfferReverseMiracleWhenSunimretIsNotTheBottomCard() {
        Card sunimret = new Sunimret();
        harness.setLibrary(player1, List.of(sunimret, new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castFromHand(player1, new DemonicTutor(), "{1}{B}");
        harness.passBothPriorities();

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        harness.handleCardChosen(player1, search.params().cards().indexOf(sunimret));
        assertThat(gd.playerHands.get(player1.getId())).contains(sunimret);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(sunimret.getId()));
    }

    @Test
    @DisplayName("Its reverse miracle cost can be paid by tapping a Swamp for mana as it is cast")
    void paysReverseMiracleCostWithALandTappedDuringTheCast() {
        Card sunimret = new Sunimret();
        Card searchedCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(searchedCard, sunimret));
        Permanent swamp = harness.addToBattlefieldAndReturn(player1, new Swamp());

        harness.castFromHand(player1, new DemonicTutor(), "{1}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(harness.optionLabels(player1)).containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(swamp));
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(sunimret.getId())
                && entry.isAlternateCost());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .containsExactly(searchedCard);
    }

    @Test
    @DisplayName("Declining to pay its reverse miracle cost leaves it in the library for the search to find")
    void notPayingTheReverseMiracleCostLeavesItForTheSearch() {
        Card sunimret = new Sunimret();
        harness.setLibrary(player1, List.of(new GrizzlyBears(), sunimret));
        harness.addToBattlefieldAndReturn(player1, new Swamp());

        harness.castFromHand(player1, new DemonicTutor(), "{1}{B}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(sunimret.getId()));
        assertThat(gd.playerDecks.get(player1.getId()).getLast().getId()).isEqualTo(sunimret.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .contains(sunimret);
    }

    @Test
    @DisplayName("No reverse miracle offer when an opponent's Aven Mindcensor keeps the bottom card out of the search")
    void noOfferWhenOnlyTheTopFourAreSearched() {
        harness.addToBattlefield(player2, new AvenMindcensor());
        Card sunimret = new Sunimret();
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears(), sunimret));

        harness.castFromHand(player1, new DemonicTutor(), "{1}{B}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).doesNotContain(sunimret);
    }
}
