package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.a.Acquire;
import com.github.laxika.magicalvibes.cards.b.BoonweaverGiant;
import com.github.laxika.magicalvibes.cards.c.Cultivate;
import com.github.laxika.magicalvibes.cards.e.EchoingTruth;
import com.github.laxika.magicalvibes.cards.d.DarksteelRelic;
import com.github.laxika.magicalvibes.cards.d.DeliveryMoogle;
import com.github.laxika.magicalvibes.cards.e.EcologicalAppreciation;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.s.SakuraTribeElder;
import com.github.laxika.magicalvibes.cards.t.TurtlesForever;
import com.github.laxika.magicalvibes.cards.w.WitnessProtection;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({OmnipresentImpostor.class, SakuraTribeElder.class, Forest.class,
        EchoingTruth.class, Cultivate.class, WitnessProtection.class, Acquire.class, BoonweaverGiant.class,
        DarksteelRelic.class, DeliveryMoogle.class, EcologicalAppreciation.class, TurtlesForever.class})
class OmnipresentImpostorTest extends BaseCardTest {

    @Test
    void mayBeChosenInPlaceOfARestrictedBasicLandSearch() {
        harness.addToBattlefieldAndReturn(player1, new SakuraTribeElder());
        Card impostor = new OmnipresentImpostor();
        harness.setLibrary(player1, List.of(impostor, new Forest()));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        PendingInteraction.LibrarySearch search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).contains(impostor);

        harness.handleCardChosen(player1, search.params().cards().indexOf(impostor));

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(impostor.getId()) && permanent.isTapped());
    }

    @Test
    void sharesTheNameOfAnotherTargetedPermanent() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new SakuraTribeElder());
        harness.addToBattlefield(player2, new OmnipresentImpostor());
        harness.setHand(player1, List.of(new EchoingTruth()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, target.getId());

        harness.assertInHand(player1, "Sakura-Tribe Elder");
        harness.assertInHand(player2, "Omnipresent Impostor");
        harness.assertNotOnBattlefield(player2, "Omnipresent Impostor");
    }

    @Test
    void targetingImpostorAlsoReturnsOtherNamedPermanentsIncludingLands() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new OmnipresentImpostor());
        harness.addToBattlefield(player2, new SakuraTribeElder());
        harness.addToBattlefield(player2, new Forest());
        harness.setHand(player1, List.of(new EchoingTruth()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, target.getId());

        harness.assertInHand(player1, "Omnipresent Impostor");
        harness.assertInHand(player2, "Sakura-Tribe Elder");
        harness.assertInHand(player2, "Forest");
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
    }

    @Test
    void mayReplaceBothCardsInATwoBasicLandSearch() {
        Card first = new OmnipresentImpostor();
        Card second = new OmnipresentImpostor();
        harness.setLibrary(player1, List.of(first, second));
        harness.setHand(player1, List.of(new Cultivate()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castAndResolveSorcery(player1, 0, 0);

        PendingInteraction.LibrarySearch search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).contains(first, second);
        harness.handleCardChosen(player1, search.params().cards().indexOf(first));

        search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).contains(second);
        harness.handleCardChosen(player1, search.params().cards().indexOf(second));

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(first.getId()) && permanent.isTapped());
        assertThat(gd.playerHands.get(player1.getId())).contains(second);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Renamed by Witness Protection, it no longer shares a name with other permanents")
    void renamedImpostorHasOnlyItsNewName() {
        Permanent impostor = harness.addToBattlefieldAndReturn(player2, new OmnipresentImpostor());
        harness.addToBattlefieldAndReturn(player2, new WitnessProtection()).setAttachedTo(impostor.getId());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new SakuraTribeElder());
        harness.setHand(player1, List.of(new EchoingTruth()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, target.getId());

        harness.assertInHand(player1, "Sakura-Tribe Elder");
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(impostor);
    }

    @Test
    @DisplayName("Can't be found in place of an artifact card in an opponent's library, only in its owner's search")
    void notFoundInPlaceOfAnArtifactInAnOpponentsLibrary() {
        Card artifact = new DarksteelRelic();
        harness.setLibrary(player2, List.of(new OmnipresentImpostor(), artifact));
        harness.setHand(player1, List.of(new Acquire()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().cards())
                .containsExactly(artifact);
    }

    @Test
    @DisplayName("Can be found in place of an artifact card in the library, but not in the graveyard searched with it")
    void foundInPlaceOfAnArtifactOnlyInTheLibrary() {
        Card impostor = new OmnipresentImpostor();
        harness.setLibrary(player1, List.of(impostor, new Forest()));
        harness.setGraveyard(player1, List.of(new OmnipresentImpostor()));
        harness.castFromHand(player1, new DeliveryMoogle(), "{3}{W}");
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.SearchLibraryAndOrGraveyardChoice.class)
                .validCardIds()).containsExactly(impostor.getId());
        harness.handleMultipleCardsChosen(player1, List.of(impostor.getId()));
        assertThat(gd.playerHands.get(player1.getId())).contains(impostor);
    }

    @Test
    @DisplayName("Found in place of an Aura to be attached, it comes only from the library and enters attached to nothing")
    void foundInPlaceOfAnAuraEntersUnattached() {
        Card impostor = new OmnipresentImpostor();
        harness.setLibrary(player1, List.of(impostor));
        harness.setGraveyard(player1, List.of(new OmnipresentImpostor()));
        harness.castFromHand(player1, new BoonweaverGiant(), "{6}{W}");
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.SearchLibraryAndOrGraveyardChoice.class)
                .validCardIds()).containsExactly(impostor.getId());
        harness.handleMultipleCardsChosen(player1, List.of(impostor.getId()));

        assertThat(findPermanent(player1, "Omnipresent Impostor").getAttachedTo()).isNull();
    }

    @Test
    @DisplayName("Can be found in place of a creature card with mana value X or less")
    void foundInPlaceOfACreatureCardWithLimitedManaValue() {
        Card impostor = new OmnipresentImpostor();
        Card elder = new SakuraTribeElder();
        harness.setLibrary(player1, List.of(impostor, elder));
        harness.setHand(player1, List.of(new EcologicalAppreciation()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.IntuitionSearchChoice.class).pool())
                .containsExactly(impostor);
    }

    @Test
    @DisplayName("Can be found in place of each legendary creature card with a different name")
    void foundInPlaceOfLegendaryCreatureCards() {
        List<Card> impostors = List.of(new OmnipresentImpostor(), new OmnipresentImpostor(),
                new OmnipresentImpostor(), new OmnipresentImpostor());
        harness.setLibrary(player1, impostors);
        harness.castFromHand(player1, new TurtlesForever(), "{3}{W}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.TurtlesForeverSearchChoice.class).pool())
                .containsExactlyElementsOf(impostors);
    }
}
