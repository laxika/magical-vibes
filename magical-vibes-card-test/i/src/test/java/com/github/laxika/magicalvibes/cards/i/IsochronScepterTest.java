package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.ScarabFeast;
import com.github.laxika.magicalvibes.cards.a.AetherSpellbomb;
import com.github.laxika.magicalvibes.cards.g.GrabTheReins;
import com.github.laxika.magicalvibes.cards.p.Panharmonicon;
import com.github.laxika.magicalvibes.cards.s.Shatter;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({IsochronScepter.class, AetherSpellbomb.class, Shatter.class, GrabTheReins.class, Panharmonicon.class})
class IsochronScepterTest extends BaseCardTest {

    @Test
    @DisplayName("ETB can imprint an instant with mana value 2 or less")
    void etbImprintsEligibleInstant() {
        harness.setHand(player1, List.of(
                new IsochronScepter(), new AetherSpellbomb(), new Shatter(), new GrabTheReins()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        PendingInteraction.ImprintFromHandChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.ImprintFromHandChoice.class);
        assertThat(choice.validIndices()).containsExactly(1);
        harness.handleCardChosen(player1, 1);

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getName().equals("Shatter"));
        harness.assertInHand(player1, "Aether Spellbomb");
        harness.assertInHand(player1, "Grab the Reins");
        Permanent scepter = findPermanent(player1, "Isochron Scepter");
        assertThat(gd.getImprintedCard(scepter.getCard()).getName()).isEqualTo("Shatter");
    }

    @Test
    @DisplayName("Declining the ETB choice leaves the eligible instant in hand")
    void decliningEtbLeavesInstantInHand() {
        harness.setHand(player1, List.of(new IsochronScepter(), new Shatter()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, false);

        harness.assertInHand(player1, "Shatter");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        Permanent scepter = findPermanent(player1, "Isochron Scepter");
        assertThat(gd.getImprintedCard(scepter.getCard())).isNull();
    }

    @Test
    @DisplayName("Activation casts a copy of the imprinted card for no mana")
    void activationCastsCopy() {
        Permanent scepter = imprintShatterOnScepter();
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new AetherSpellbomb());

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, artifact.getId());

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Shatter") && entry.isCopy());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .filteredOn(card -> card.getName().equals("Shatter"))
                .hasSize(1);
        assertThat(gd.getImprintedCard(scepter.getCard())).isNotNull();
        assertThat(scepter.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.assertNotOnBattlefield(player1, "Aether Spellbomb");
    }

    @Test
    @DisplayName("Declining the activation's may-cast choice leaves the imprint available")
    void decliningActivationLeavesImprintAvailable() {
        Permanent scepter = imprintShatterOnScepter();

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .filteredOn(card -> card.getName().equals("Shatter"))
                .hasSize(1);
        assertThat(gd.getImprintedCard(scepter.getCard())).isNotNull();
        assertThat(scepter.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Activation without an imprint resolves without creating a copy")
    void activationWithoutImprintDoesNothing() {
        IsochronScepter scepterCard = new IsochronScepter();
        Permanent scepter = harness.addToBattlefieldAndReturn(player1, scepterCard);
        scepter.setSummoningSick(false);

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(scepter.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Accepting imprint with no eligible instant leaves the hand unchanged")
    void imprintWithNoEligibleCardsDoesNothing() {
        harness.setHand(player1, List.of(new IsochronScepter(), new AetherSpellbomb(), new GrabTheReins()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        harness.assertInHand(player1, "Aether Spellbomb");
        harness.assertInHand(player1, "Grab the Reins");
    }

    @Test
    @DisplayName("The imprint trigger can still exile a card after Scepter is destroyed")
    void imprintResolvesAfterSourceIsDestroyed() {
        harness.setHand(player1, List.of(new IsochronScepter(), new Shatter()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        Permanent scepter = findPermanent(player1, "Isochron Scepter");

        harness.setHand(player2, List.of(new Shatter()));
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, scepter.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Isochron Scepter");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ImprintFromHandChoice.class);
        harness.handleCardChosen(player1, 0);
        harness.assertNotInHand(player1, "Shatter");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getName().equals("Shatter"));
    }

    @Test
    @DisplayName("An activated ability still copies the imprint after Scepter is destroyed")
    void activationResolvesAfterSourceIsDestroyed() {
        Permanent scepter = imprintShatterOnScepter();
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new AetherSpellbomb());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, null);

        harness.setHand(player2, List.of(new Shatter()));
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, scepter.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Isochron Scepter");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, artifact.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Aether Spellbomb");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .filteredOn(card -> card.getName().equals("Shatter")).hasSize(1);
    }

    @Test
    @DisplayName("An imprint that leaves exile cannot be copied")
    void activationDoesNothingWhenImprintLeavesExile() {
        Permanent scepter = imprintShatterOnScepter();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, null);
        var imprintedCard = gd.getImprintedCard(scepter.getCard());
        gd.removeFromExile(imprintedCard.getId());
        harness.setHand(player1, List.of(imprintedCard));
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInHand(player1, "Shatter");
        assertThat(scepter.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A doubled imprint trigger allows copying both exiled cards")
    void activationCopiesEveryCardExiledByImprintTriggers() {
        harness.addToBattlefield(player1, new Panharmonicon());
        harness.setHand(player1, List.of(new IsochronScepter(), new Shatter(), new Shatter()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .filteredOn(card -> card.getName().equals("Shatter")).hasSize(2);

        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new AetherSpellbomb());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, artifact.getId());
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, artifact.getId());

        assertThat(gd.stack)
                .filteredOn(entry -> entry.getCard().getName().equals("Shatter") && entry.isCopy())
                .hasSize(2);
    }

    @Test
    @CardUsed({ScarabFeast.class, GrizzlyBears.class, LlanowarElves.class})
    @DisplayName("A copy of a graveyard-target instant cast without paying asks for its graveyard targets as it is cast")
    void copyOfGraveyardTargetInstantChoosesItsTargets() {
        IsochronScepter scepterCard = new IsochronScepter();
        ScarabFeast feast = new ScarabFeast();
        gd.setImprintedCard(scepterCard, feast);
        Permanent scepter = harness.addToBattlefieldAndReturn(player1, scepterCard);
        gd.exiledCards.add(new ExiledCardEntry(feast, player1.getId(), scepterCard.getId()));
        scepter.setSummoningSick(false);
        Card bears = new GrizzlyBears();
        Card elves = new LlanowarElves();
        harness.setGraveyard(player2, List.of(bears, elves));

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(bears.getId(), elves.getId());

        harness.handleMultipleCardsChosen(player1, List.of(bears.getId(), elves.getId()));
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Scarab Feast"));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.exiledCards.stream().map(entry -> entry.card().getId()))
                .contains(bears.getId(), elves.getId());
    }

    private Permanent imprintShatterOnScepter() {
        IsochronScepter scepterCard = new IsochronScepter();
        Shatter shatterCard = new Shatter();
        gd.setImprintedCard(scepterCard, shatterCard);
        Permanent scepter = harness.addToBattlefieldAndReturn(player1, scepterCard);
        gd.exiledCards.add(new ExiledCardEntry(shatterCard, player1.getId(), scepterCard.getId()));
        scepter.setSummoningSick(false);
        return scepter;
    }
}
