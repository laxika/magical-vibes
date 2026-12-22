package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.d.DuskmantleHouseOfShadow;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.r.Reclaim;
import com.github.laxika.magicalvibes.cards.w.WrathOfGod;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArashinSovereign.class, Clone.class, DuskmantleHouseOfShadow.class, Plains.class, Reclaim.class,
        WrathOfGod.class})
class ArashinSovereignTest extends BaseCardTest {

    @Test
    @DisplayName("When it dies, its controller may put it on top of its owner's library")
    void mayBePutOnTopOfItsOwnersLibraryWhenItDies() {
        Card topCard = new Plains();
        harness.setLibrary(player1, List.of(topCard));
        Card sovereignCard = addSovereign();

        destroySovereign();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Top");

        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId)
                .containsExactly(sovereignCard.getId(), topCard.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).noneMatch(card -> card.getId().equals(sovereignCard.getId()));
    }

    @Test
    @DisplayName("When it dies, its controller may put it on the bottom of its owner's library")
    void mayBePutOnBottomOfItsOwnersLibraryWhenItDies() {
        Card topCard = new Plains();
        Card bottomCard = new Plains();
        harness.setLibrary(player1, List.of(topCard, bottomCard));
        Card sovereignCard = addSovereign();

        destroySovereign();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Bottom");

        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId)
                .containsExactly(topCard.getId(), bottomCard.getId(), sovereignCard.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).noneMatch(card -> card.getId().equals(sovereignCard.getId()));
    }

    @Test
    @DisplayName("Stays in its owner's graveyard if its controller declines")
    void mayBeDeclinedAndRemainInItsOwnersGraveyard() {
        Card topCard = new Plains();
        harness.setLibrary(player1, List.of(topCard));
        Card sovereignCard = addSovereign();

        destroySovereign();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId)
                .containsExactly(topCard.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getId)
                .contains(sovereignCard.getId());
    }

    @Test
    @DisplayName("Can be put on the bottom of an empty library")
    void mayBePutOnBottomOfAnEmptyLibrary() {
        harness.setLibrary(player1, List.of());
        Card sovereignCard = addSovereign();

        destroySovereign();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Bottom");

        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId)
                .containsExactly(sovereignCard.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).noneMatch(card -> card.getId().equals(sovereignCard.getId()));
    }

    @Test
    @DisplayName("Its controller makes the choice, but it goes to its owner's library")
    void controllerChoosesButCardReturnsToOwnersLibrary() {
        Card topCard = new Plains();
        harness.setLibrary(player2, List.of(topCard));
        Card sovereignCard = new ArashinSovereign();
        sovereignCard.setOwnerId(player2.getId());
        harness.addToBattlefield(player1, sovereignCard);

        destroySovereign();
        assertThat(gd.playerGraveyards.get(player2.getId())).extracting(Card::getId)
                .contains(sovereignCard.getId());
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Top");

        assertThat(gd.playerDecks.get(player2.getId())).extracting(Card::getId)
                .containsExactly(sovereignCard.getId(), topCard.getId());
        assertThat(gd.playerDecks.get(player1.getId())).noneMatch(card -> card.getId().equals(sovereignCard.getId()));
        assertThat(gd.playerGraveyards.get(player2.getId())).noneMatch(card -> card.getId().equals(sovereignCard.getId()));
    }

    @Test
    @DisplayName("Isn't put into the library if it left the graveyard before its death ability resolved")
    void doesNotMoveSourceThatIsNoLongerInGraveyard() {
        Card topCard = new Plains();
        harness.setLibrary(player1, List.of(topCard));
        Card sovereignCard = addSovereign();
        harness.setHand(player1, List.of(new WrathOfGod()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.castAndResolveSorcery(player1, 0, 0);

        gd.playerGraveyards.get(player1.getId()).removeIf(card -> card.getId().equals(sovereignCard.getId()));
        harness.setExile(player1, List.of(sovereignCard));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Top");

        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId)
                .containsExactly(topCard.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).noneMatch(card -> card.getId().equals(sovereignCard.getId()));
    }

    @Test
    @DisplayName("Stays in the graveyard if it left and returned there before its death ability resolved")
    void doesNotMoveSourceThatLeftGraveyardAndCameBack() {
        Card libraryCard = new Plains();
        harness.setLibrary(player1, List.of(libraryCard));
        Card sovereignCard = addSovereign();
        harness.addToBattlefield(player1, new DuskmantleHouseOfShadow());
        harness.setHand(player1, List.of(new WrathOfGod(), new Reclaim()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.castAndResolveSorcery(player1, 0, 0);
        assertThat(gd.stack).hasSize(1);

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player1, 0, sovereignCard.getId());
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId)
                .containsExactly(sovereignCard.getId(), libraryCard.getId());
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.activateAbility(player1, 0, 0, null, player1.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Arashin Sovereign");
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Top");

        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId)
                .containsExactly(libraryCard.getId());
        harness.assertInGraveyard(player1, "Arashin Sovereign");
    }

    @Test
    @DisplayName("A Clone that died as a copy of Arashin Sovereign may be put on top of its owner's library")
    void cloneOfSovereignMayBePutOnTopOfLibrary() {
        Card libraryCard = new Plains();
        harness.setLibrary(player1, List.of(libraryCard));
        harness.addToBattlefield(player2, new ArashinSovereign());
        Clone cloneCard = new Clone();
        harness.castFromHand(player1, cloneCard, "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, harness.getPermanentId(player2, "Arashin Sovereign"));
        findPermanent(player1, "Arashin Sovereign").setMarkedDamage(6);

        harness.runStateBasedActions();
        harness.assertInGraveyard(player1, "Clone");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Top");

        harness.assertNotInGraveyard(player1, "Clone");
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId)
                .containsExactly(cloneCard.getId(), libraryCard.getId());
        harness.assertOnBattlefield(player2, "Arashin Sovereign");
    }

    private Card addSovereign() {
        Permanent sovereign = harness.addToBattlefieldAndReturn(player1, new ArashinSovereign());
        return sovereign.getCard();
    }

    private void destroySovereign() {
        harness.setHand(player1, List.of(new WrathOfGod()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.castAndResolveSorcery(player1, 0, 0);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
    }
}
