package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BreathOfFury;
import com.github.laxika.magicalvibes.cards.c.CursedLand;
import com.github.laxika.magicalvibes.cards.d.Domineer;
import com.github.laxika.magicalvibes.cards.f.FistsOfIronwood;
import com.github.laxika.magicalvibes.cards.m.MoldervineCloak;
import com.github.laxika.magicalvibes.cards.m.MycosynthLattice;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AuratouchedMage.class, BreathOfFury.class, CursedLand.class, Domineer.class, FistsOfIronwood.class,
        MoldervineCloak.class, MycosynthLattice.class})
class AuratouchedMageTest extends BaseCardTest {

    @Test
    @DisplayName("Searches for an Aura that can enchant it and attaches the Aura")
    void searchesForAuraAndAttachesIt() {
        castMage();
        MoldervineCloak cloak = new MoldervineCloak();
        harness.setLibrary(player1, List.of(new CursedLand(), cloak));

        harness.passBothPriorities();
        harness.passBothPriorities();

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().cards()).containsExactly(cloak);

        harness.handleCardChosen(player1, 0);

        Permanent mage = findPermanent(player1, "Auratouched Mage");
        Permanent aura = findPermanent(player1, "Moldervine Cloak");
        assertThat(aura.getAttachedTo()).isEqualTo(mage.getId());
    }

    @Test
    @DisplayName("Puts the Aura into hand if it is no longer on the battlefield")
    void putsAuraIntoHandIfSourceLeaves() {
        castMage();
        harness.setLibrary(player1, List.of(new MoldervineCloak()));

        harness.passBothPriorities();
        Permanent mage = findPermanent(player1, "Auratouched Mage");
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, mage));
        harness.passBothPriorities();

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().reveals()).isTrue();

        harness.handleCardChosen(player1, 0);

        harness.assertInHand(player1, "Moldervine Cloak");
        harness.assertInHand(player1, "Auratouched Mage");
        harness.assertNotOnBattlefield(player1, "Auratouched Mage");
    }

    @Test
    @DisplayName("Does not offer an Aura that cannot enchant it")
    void filtersOutIneligibleAuras() {
        castMage();
        CursedLand cursedLand = new CursedLand();
        harness.setLibrary(player1, List.of(cursedLand));

        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        harness.assertOnBattlefield(player1, "Auratouched Mage");
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(cursedLand);
    }

    @Test
    @DisplayName("Can fail to find even when an eligible Aura is in the library")
    void canFailToFindEligibleAura() {
        castMage();
        MoldervineCloak cloak = new MoldervineCloak();
        harness.setLibrary(player1, List.of(cloak));

        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleCardChosen(player1, -1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(cloak);
        harness.assertNotOnBattlefield(player1, "Moldervine Cloak");
        harness.assertNotInHand(player1, "Moldervine Cloak");
    }

    @Test
    @DisplayName("An empty library does not leave the trigger waiting for a choice")
    void resolvesWithEmptyLibrary() {
        castMage();
        harness.setLibrary(player1, List.of());

        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Auratouched Mage");
    }

    @Test
    @DisplayName("An Aura put onto the battlefield still triggers its enters ability")
    void searchedAuraTriggersEntersAbility() {
        castMage();
        harness.setLibrary(player1, List.of(new FistsOfIronwood()));

        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(findPermanent(player1, "Fists of Ironwood").getAttachedTo())
                .isEqualTo(findPermanent(player1, "Auratouched Mage").getId());
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Saproling"))
                .hasSize(2);
    }

    @Test
    @DisplayName("Searching an empty library still counts as a search")
    void emptyLibrarySearchIsRecorded() {
        castMage();
        harness.setLibrary(player1, List.of());

        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(LibraryHistory.searched(gd.turnHistory(), player1.getId())).isTrue();
    }

    @Test
    @DisplayName("Can find an Aura with enchant artifact creature while an effect makes the Mage an artifact")
    void findsArtifactAuraWhileMageIsArtifact() {
        harness.addToBattlefield(player1, new MycosynthLattice());
        castMage();
        Domineer domineer = new Domineer();
        harness.setLibrary(player1, List.of(domineer));

        harness.passBothPriorities();
        harness.passBothPriorities();
        assertOffered(domineer);
        harness.handleCardChosen(player1, 0);

        assertThat(findPermanent(player1, "Domineer").getAttachedTo())
                .isEqualTo(findPermanent(player1, "Auratouched Mage").getId());
    }

    @Test
    @DisplayName("Can't find an Aura with enchant artifact creature while the Mage isn't an artifact")
    void doesNotFindArtifactAuraForNonartifactMage() {
        castMage();
        MoldervineCloak cloak = new MoldervineCloak();
        harness.setLibrary(player1, List.of(new Domineer(), cloak));

        harness.passBothPriorities();
        harness.passBothPriorities();

        assertOffered(cloak);
    }

    @Test
    @DisplayName("Can find an Aura with enchant artifact creature if the Mage was an artifact when it left the battlefield")
    void findsArtifactAuraIfMageWasArtifactAsItLeft() {
        harness.addToBattlefield(player1, new MycosynthLattice());
        castMage();
        Domineer domineer = new Domineer();
        harness.setLibrary(player1, List.of(domineer));

        harness.passBothPriorities();
        returnMageToHand();
        harness.passBothPriorities();
        assertOffered(domineer);
        harness.handleCardChosen(player1, 0);

        harness.assertInHand(player1, "Domineer");
        harness.assertNotOnBattlefield(player1, "Domineer");
    }

    @Test
    @DisplayName("Can find an Aura with enchant creature you control and attach it to the Mage")
    void findsAuraThatEnchantsCreatureYouControl() {
        castMage();
        BreathOfFury breath = new BreathOfFury();
        harness.setLibrary(player1, List.of(breath));

        harness.passBothPriorities();
        harness.passBothPriorities();
        assertOffered(breath);
        harness.handleCardChosen(player1, 0);

        assertThat(findPermanent(player1, "Breath of Fury").getAttachedTo())
                .isEqualTo(findPermanent(player1, "Auratouched Mage").getId());
    }

    @Test
    @DisplayName("Can find an Aura with enchant creature you control after the Mage you controlled left the battlefield")
    void findsAuraThatEnchantsCreatureYouControlAfterMageLeft() {
        castMage();
        BreathOfFury breath = new BreathOfFury();
        harness.setLibrary(player1, List.of(breath));

        harness.passBothPriorities();
        returnMageToHand();
        harness.passBothPriorities();
        assertOffered(breath);
        harness.handleCardChosen(player1, 0);

        harness.assertInHand(player1, "Breath of Fury");
        harness.assertNotOnBattlefield(player1, "Breath of Fury");
    }

    private void assertOffered(Card aura) {
        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).containsExactly(aura);
    }

    private void returnMageToHand() {
        Permanent mage = findPermanent(player1, "Auratouched Mage");
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, mage));
    }

    private void castMage() {
        harness.setHand(player1, List.of(new AuratouchedMage()));
        harness.addMana(player1, com.github.laxika.magicalvibes.model.ManaColor.WHITE, 1);
        harness.addMana(player1, com.github.laxika.magicalvibes.model.ManaColor.COLORLESS, 5);
        harness.castCreature(player1, 0);
    }

}
