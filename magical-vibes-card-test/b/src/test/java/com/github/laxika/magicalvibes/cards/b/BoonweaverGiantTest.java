package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.o.OppositionAgent;
import com.github.laxika.magicalvibes.cards.c.CurseOfThePiercedHeart;
import com.github.laxika.magicalvibes.cards.a.AnimateDead;
import com.github.laxika.magicalvibes.cards.a.AvenMindcensor;
import com.github.laxika.magicalvibes.cards.c.CosisTrickster;
import com.github.laxika.magicalvibes.cards.e.EternalThirst;
import com.github.laxika.magicalvibes.cards.l.LeoninArbiter;
import com.github.laxika.magicalvibes.cards.m.MarkedByHonor;
import com.github.laxika.magicalvibes.cards.o.ObNixilisUnshackled;
import com.github.laxika.magicalvibes.cards.p.PillarOfLight;
import com.github.laxika.magicalvibes.cards.p.PsychogenicProbe;
import com.github.laxika.magicalvibes.cards.r.RuneclawBear;
import com.github.laxika.magicalvibes.cards.v.VerdantHaven;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.rules.LibraryEvent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import com.github.laxika.magicalvibes.testutil.LibraryHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BoonweaverGiant.class, MarkedByHonor.class, EternalThirst.class, RuneclawBear.class,
        AvenMindcensor.class, CosisTrickster.class, ObNixilisUnshackled.class,
        PillarOfLight.class, VerdantHaven.class, LeoninArbiter.class, PsychogenicProbe.class,
        AnimateDead.class,
        CurseOfThePiercedHeart.class,
        OppositionAgent.class})
class BoonweaverGiantTest extends BaseCardTest {

    @Test
    @DisplayName("Searching the library too offers one Aura from the graveyard, hand, or library")
    void offersOneAuraFromSearchableZones() {
        MarkedByHonor handAura = new MarkedByHonor();
        MarkedByHonor graveyardAura = new MarkedByHonor();
        EternalThirst libraryAura = new EternalThirst();
        harness.setHand(player1, List.of(new BoonweaverGiant(), handAura));
        harness.setGraveyard(player1, List.of(graveyardAura));
        harness.setLibrary(player1, List.of(libraryAura));

        castGiantAndSearch(true);

        PendingInteraction.LibrarySearch choice = activeSearch();
        assertThat(choice.params().remainingCount()).isEqualTo(1);
        assertThat(choice.params().cards()).containsExactlyInAnyOrder(handAura, graveyardAura, libraryAura);
    }

    @Test
    @DisplayName("Puts a chosen Aura from the library onto the battlefield attached to itself")
    void attachesChosenLibraryAura() {
        EternalThirst aura = new EternalThirst();
        harness.setHand(player1, List.of(new BoonweaverGiant()));
        harness.setGraveyard(player1, List.of());
        harness.setLibrary(player1, List.of(aura));

        castGiantAndSearch(true);
        harness.handleCardFound(player1, aura);

        Permanent giantPermanent = findPermanent(player1, "Boonweaver Giant");
        Permanent auraPermanent = findPermanent(player1, "Eternal Thirst");
        assertThat(auraPermanent.getAttachedTo()).isEqualTo(giantPermanent.getId());
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(aura);
    }

    @Test
    @DisplayName("Does not offer an Aura already on the battlefield")
    void doesNotOfferBattlefieldAura() {
        Permanent bears = addCreatureReady(player1, new RuneclawBear());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new MarkedByHonor());
        aura.setAttachedTo(bears.getId());
        harness.setHand(player1, List.of(new BoonweaverGiant()));
        harness.setGraveyard(player1, List.of());
        harness.setLibrary(player1, List.of());

        castGiantAndSearch(false);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(aura.getAttachedTo()).isEqualTo(bears.getId());
    }

    @Test
    @DisplayName("Choosing no Aura leaves the available Aura where it was")
    void mayChooseNoAura() {
        MarkedByHonor aura = new MarkedByHonor();
        harness.setHand(player1, List.of(new BoonweaverGiant(), aura));
        harness.setGraveyard(player1, List.of());
        harness.setLibrary(player1, List.of());

        castGiantAndSearch(false);
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(aura);
        harness.assertNotOnBattlefield(player1, "Marked by Honor");
    }

    @Test
    @DisplayName("Declining the search leaves a graveyard Aura where it is")
    void mayDeclineTheSearch() {
        EternalThirst aura = new EternalThirst();
        harness.setHand(player1, List.of(new BoonweaverGiant()));
        harness.setGraveyard(player1, List.of(aura));
        harness.setLibrary(player1, List.of());

        castGiant();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Eternal Thirst");
    }

    @Test
    @DisplayName("Puts a chosen hand Aura onto the battlefield without paying its mana cost")
    void attachesChosenHandAura() {
        MarkedByHonor aura = new MarkedByHonor();
        harness.setHand(player1, List.of(new BoonweaverGiant(), aura));
        harness.setGraveyard(player1, List.of());
        harness.setLibrary(player1, List.of());

        castGiantAndSearch(false);
        harness.handleCardFound(player1, aura);

        assertThat(findPermanent(player1, "Marked by Honor").getAttachedTo())
                .isEqualTo(findPermanent(player1, "Boonweaver Giant").getId());
        harness.assertNotInHand(player1, "Marked by Honor");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Puts a chosen graveyard Aura onto the battlefield attached to itself")
    void attachesChosenGraveyardAura() {
        EternalThirst aura = new EternalThirst();
        harness.setHand(player1, List.of(new BoonweaverGiant()));
        harness.setGraveyard(player1, List.of(aura));
        harness.setLibrary(player1, List.of());

        castGiantAndSearch(false);
        harness.handleCardFound(player1, aura);

        assertThat(findPermanent(player1, "Eternal Thirst").getAttachedTo())
                .isEqualTo(findPermanent(player1, "Boonweaver Giant").getId());
        harness.assertNotInGraveyard(player1, "Eternal Thirst");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Excludes Auras that can't enchant the Giant and Auras belonging to the opponent")
    void offersOnlyOwnedAurasThatCanEnchantTheGiant() {
        MarkedByHonor legalAura = new MarkedByHonor();
        VerdantHaven landAura = new VerdantHaven();
        MarkedByHonor opponentAura = new MarkedByHonor();
        harness.setHand(player1, List.of(new BoonweaverGiant(), legalAura, landAura));
        harness.setGraveyard(player1, List.of());
        harness.setLibrary(player1, List.of());
        harness.setHand(player2, List.of(opponentAura));
        harness.setGraveyard(player2, List.of(new EternalThirst()));
        harness.setLibrary(player2, List.of(new MarkedByHonor()));

        castGiantAndSearch(true);

        assertThat(activeSearch().params().cards()).containsExactly(legalAura);
        harness.handleCardFound(player1, legalAura);
        harness.assertInHand(player1, "Verdant Haven");
        harness.assertInHand(player2, "Marked by Honor");
        harness.assertInGraveyard(player2, "Eternal Thirst");
    }

    @Test
    @DisplayName("Does not put an Aura onto the battlefield if the Giant leaves before resolution")
    void cannotAttachAfterGiantLeavesBattlefield() {
        EternalThirst aura = new EternalThirst();
        harness.setHand(player1, List.of(new BoonweaverGiant(), new PillarOfLight()));
        harness.setGraveyard(player1, List.of(aura));
        harness.setLibrary(player1, List.of());
        harness.addMana(player1, ManaColor.WHITE, 10);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.castAndResolveInstant(player1, 0,
                findPermanent(player1, "Boonweaver Giant").getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, false);
        harness.handleCardFound(player1, aura);

        harness.assertNotOnBattlefield(player1, "Boonweaver Giant");
        harness.assertNotOnBattlefield(player1, "Eternal Thirst");
        harness.assertInGraveyard(player1, "Eternal Thirst");
    }

    @Test
    @DisplayName("With the Giant gone its controller may still search the library, which is then shuffled")
    void mayStillSearchAndShuffleAfterGiantLeaves() {
        harness.addToBattlefield(player2, new PsychogenicProbe());
        harness.setHand(player1, List.of(new BoonweaverGiant(), new PillarOfLight()));
        harness.setGraveyard(player1, List.of());
        harness.setLibrary(player1, List.of(new RuneclawBear(), new RuneclawBear()));
        harness.addMana(player1, ManaColor.WHITE, 10);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.castAndResolveInstant(player1, 0,
                findPermanent(player1, "Boonweaver Giant").getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(LibraryHistoryFixtures.searchers(gd)).containsExactly(player1.getId());
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Aven Mindcensor prevents finding an Aura below the top four library cards")
    void respectsRestrictedLibrarySearch() {
        harness.addToBattlefield(player2, new AvenMindcensor());
        MarkedByHonor handAura = new MarkedByHonor();
        EternalThirst libraryAura = new EternalThirst();
        harness.setHand(player1, List.of(new BoonweaverGiant(), handAura));
        harness.setGraveyard(player1, List.of());
        harness.setLibrary(player1, List.of(new RuneclawBear(), new RuneclawBear(),
                new RuneclawBear(), new RuneclawBear(), libraryAura));

        castGiantAndSearch(true);

        assertThat(activeSearch().params().cards()).containsExactly(handAura);
    }

    @Test
    @DisplayName("Auras that enchant players or graveyard cards can't enchant the Giant, so they aren't offered from any zone")
    void aurasForPlayersAndGraveyardCardsAreNotOffered() {
        Card curse = new CurseOfThePiercedHeart();
        Card animateDead = new AnimateDead();
        MarkedByHonor legalAura = new MarkedByHonor();
        harness.setHand(player1, List.of(new BoonweaverGiant(), new AnimateDead(), legalAura));
        harness.setGraveyard(player1, List.of(animateDead, new RuneclawBear()));
        harness.setLibrary(player1, List.of(curse));

        castGiantAndSearch(true);

        assertThat(activeSearch().params().cards()).containsExactly(legalAura);
    }

    @Test
    @DisplayName("Under an opponent's Opposition Agent an Aura found in the graveyard is exiled instead of attached")
    void oppositionAgentExilesAGraveyardFind() {
        EternalThirst aura = new EternalThirst();
        harness.addToBattlefield(player2, new OppositionAgent());
        harness.setHand(player1, List.of(new BoonweaverGiant()));
        harness.setGraveyard(player1, List.of(aura));
        harness.setLibrary(player1, List.of(new RuneclawBear()));

        castGiantAndSearch(true);
        harness.handleCardFound(player2, aura);

        harness.assertNotOnBattlefield(player1, "Eternal Thirst");
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(aura);
        assertThat(ExilePlayPermissions.holder(gd, aura.getId())).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Finding a library Aura triggers Ob Nixilis's library-search ability")
    void librarySearchTriggersOpponentAbilities() {
        harness.addToBattlefield(player2, new ObNixilisUnshackled());
        EternalThirst aura = new EternalThirst();
        harness.setHand(player1, List.of(new BoonweaverGiant()));
        harness.setGraveyard(player1, List.of());
        harness.setLibrary(player1, List.of(aura));

        castGiantAndSearch(true);
        harness.handleCardFound(player1, aura);

        assertThat(gd.stack).anyMatch(entry ->
                entry.getCard().getName().equals("Ob Nixilis, Unshackled"));
    }

    @Test
    @DisplayName("A library searched but left without an Aura is still searched and shuffled")
    void libraryLeftWithoutAnAuraIsSearchedAndShuffled() {
        harness.addToBattlefield(player2, new PsychogenicProbe());
        MarkedByHonor handAura = new MarkedByHonor();
        harness.setHand(player1, List.of(new BoonweaverGiant(), handAura));
        harness.setGraveyard(player1, List.of());
        harness.setLibrary(player1, List.of(new EternalThirst(), new RuneclawBear()));

        castGiantAndSearch(true);
        harness.handleCardFound(player1, handAura);
        resolveAllTriggers();

        assertThat(LibraryHistoryFixtures.searchers(gd)).containsExactly(player1.getId());
        harness.assertLife(player1, 18);
        assertThat(findPermanent(player1, "Marked by Honor").getAttachedTo())
                .isEqualTo(findPermanent(player1, "Boonweaver Giant").getId());
    }

    @Test
    @DisplayName("Choosing not to search the library neither searches nor shuffles it")
    void decliningTheLibraryDoesNotShuffle() {
        harness.addToBattlefield(player2, new CosisTrickster());
        harness.addToBattlefield(player2, new ObNixilisUnshackled());
        harness.setHand(player1, List.of(new BoonweaverGiant()));
        harness.setGraveyard(player1, List.of());
        harness.setLibrary(player1, List.of(new RuneclawBear(), new RuneclawBear()));

        castGiantAndSearch(false);

        assertThat(gd.stack).noneMatch(entry ->
                entry.getCard().getName().equals("Cosi's Trickster")
                        || entry.getCard().getName().equals("Ob Nixilis, Unshackled"));
        assertThat(gd.turnHistory().events(LibraryEvent.Searched.class)).isEmpty();
    }

    @Test
    @DisplayName("While the library can't be searched its Auras aren't offered and nothing is shuffled or recorded")
    void preventedLibraryIsNotOfferedNorShuffled() {
        harness.addToBattlefield(player2, new LeoninArbiter());
        harness.addToBattlefield(player2, new PsychogenicProbe());
        MarkedByHonor handAura = new MarkedByHonor();
        EternalThirst libraryAura = new EternalThirst();
        harness.setHand(player1, List.of(new BoonweaverGiant(), handAura));
        harness.setGraveyard(player1, List.of());
        harness.setLibrary(player1, List.of(libraryAura));

        castGiant();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(activeSearch().params().cards()).containsExactly(handAura);
        harness.handleCardFound(player1, handAura);
        resolveAllTriggers();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryAura);
        assertThat(gd.turnHistory().events(LibraryEvent.Searched.class)).isEmpty();
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Taking a library Aura is one search: it is recorded once")
    void takingALibraryAuraIsRecordedOnce() {
        EternalThirst aura = new EternalThirst();
        harness.setHand(player1, List.of(new BoonweaverGiant()));
        harness.setGraveyard(player1, List.of());
        harness.setLibrary(player1, List.of(aura));

        castGiantAndSearch(true);
        harness.handleCardFound(player1, aura);

        assertThat(LibraryHistoryFixtures.searchers(gd)).containsExactly(player1.getId());
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName).isEmpty();
    }

    /** Casts the Giant from the first hand slot and resolves it and its entry trigger up to the "may search" choice. */
    private void castGiant() {
        harness.addMana(player1, ManaColor.WHITE, 7);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    /** Casts the Giant, chooses to search and answers whether the library is searched too. */
    private void castGiantAndSearch(boolean searchLibrary) {
        castGiant();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, searchLibrary);
    }

    private PendingInteraction.LibrarySearch activeSearch() {
        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        return search;
    }
}
