package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.a.AetherShockwave;
import com.github.laxika.magicalvibes.cards.c.CurtainOfLight;
import com.github.laxika.magicalvibes.cards.d.DosanTheFallingLeaf;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.IdeasUnbound;
import com.github.laxika.magicalvibes.cards.o.OppressiveWill;
import com.github.laxika.magicalvibes.cards.s.SpiritualVisit;
import com.github.laxika.magicalvibes.cards.t.ThrashThreat;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({KahoMinamoHistorian.class, SpiritualVisit.class, OppressiveWill.class,
        CurtainOfLight.class, AetherShockwave.class, IdeasUnbound.class, DosanTheFallingLeaf.class})
class KahoMinamoHistorianTest extends BaseCardTest {

    @Test
    @DisplayName("The enter-the-battlefield ability exiles up to three instant cards")
    void searchesForUpToThreeInstants() {
        SpiritualVisit firstVisit = new SpiritualVisit();
        OppressiveWill oppressiveWill = new OppressiveWill();
        CurtainOfLight curtainOfLight = new CurtainOfLight();
        AetherShockwave aetherShockwave = new AetherShockwave();
        IdeasUnbound ideasUnbound = new IdeasUnbound();
        harness.setLibrary(player1, List.of(firstVisit, oppressiveWill, curtainOfLight,
                aetherShockwave, ideasUnbound));
        harness.setHand(player1, List.of(new KahoMinamoHistorian()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        PendingInteraction.LibrarySearch search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).hasSize(4);
        assertThat(search.params().remainingCount()).isEqualTo(3);

        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 0);

        Permanent kaho = findPermanent(player1, "Kaho, Minamo Historian");
        assertThat(gd.getCardsExiledByPermanent(kaho.getId()))
                .containsExactlyInAnyOrder(firstVisit, oppressiveWill, curtainOfLight);
        assertThat(gd.playerDecks.get(player1.getId()))
                .containsExactlyInAnyOrder(aetherShockwave, ideasUnbound);
    }

    @Test
    @DisplayName("The enter-the-battlefield ability may stop after fewer than three instants")
    void mayStopSearchingBeforeThreeInstants() {
        SpiritualVisit visit = new SpiritualVisit();
        OppressiveWill oppressiveWill = new OppressiveWill();
        IdeasUnbound ideasUnbound = new IdeasUnbound();
        harness.setLibrary(player1, List.of(visit, oppressiveWill, ideasUnbound));
        harness.setHand(player1, List.of(new KahoMinamoHistorian()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        PendingInteraction.LibrarySearch search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().remainingCount()).isEqualTo(2);

        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, -1);

        Permanent kaho = findPermanent(player1, "Kaho, Minamo Historian");
        assertThat(gd.getCardsExiledByPermanent(kaho.getId())).containsExactly(visit);
        assertThat(gd.playerDecks.get(player1.getId()))
                .containsExactlyInAnyOrder(oppressiveWill, ideasUnbound);
    }

    @Test
    @DisplayName("The activated ability free-casts exactly one exiled instant with the chosen mana value")
    void castsOneExiledInstantWithExactManaValue() {
        Permanent kaho = harness.addToBattlefieldAndReturn(player1, new KahoMinamoHistorian());
        kaho.setSummoningSick(false);
        SpiritualVisit firstVisit = new SpiritualVisit();
        SpiritualVisit secondVisit = new SpiritualVisit();
        AetherShockwave wrongManaValue = new AetherShockwave();
        gd.addToExile(player1.getId(), firstVisit, kaho.getId());
        gd.addToExile(player1.getId(), secondVisit, kaho.getId());
        gd.addToExile(player1.getId(), wrongManaValue, kaho.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, 1, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Spirit");
        assertThat(gd.getCardsExiledByPermanent(kaho.getId()))
                .contains(secondVisit)
                .contains(wrongManaValue)
                .hasSize(2);
    }

    @Test
    @DisplayName("The activated ability does not offer an exiled spell with a different mana value")
    void doesNotOfferWrongManaValue() {
        Permanent kaho = harness.addToBattlefieldAndReturn(player1, new KahoMinamoHistorian());
        kaho.setSummoningSick(false);
        AetherShockwave wrongManaValue = new AetherShockwave();
        gd.addToExile(player1.getId(), wrongManaValue, kaho.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, 1, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.getCardsExiledByPermanent(kaho.getId())).containsExactly(wrongManaValue);
    }

    @Test
    @DisplayName("The activated ability may decline the free cast")
    void mayDeclineFreeCast() {
        Permanent kaho = harness.addToBattlefieldAndReturn(player1, new KahoMinamoHistorian());
        kaho.setSummoningSick(false);
        SpiritualVisit visit = new SpiritualVisit();
        gd.addToExile(player1.getId(), visit, kaho.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, 1, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertNotOnBattlefield(player1, "Spirit");
        assertThat(gd.getCardsExiledByPermanent(kaho.getId())).containsExactly(visit);
    }

    @Test
    @CardUsed(ThrashThreat.class)
    @DisplayName("A split card is cast only as the half whose mana value is X, not judged by its combined mana value")
    void castsOnlySplitHalfWithManaValueX() {
        Permanent kaho = harness.addToBattlefieldAndReturn(player1, new KahoMinamoHistorian());
        kaho.setSummoningSick(false);
        ThrashThreat thrashThreat = new ThrashThreat();
        gd.addToExile(player1.getId(), thrashThreat, kaho.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, 0, 4, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        // Thrash's mana value is 2, Threat's 4 and the whole card's 6 (CR 709.3a, 709.4).
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Threat — Create a 4/4 red and green Beast creature token with trample");
        harness.handleListChoice(player1, "Threat — Create a 4/4 red and green Beast creature token with trample");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Beast");
        assertThat(gd.getCardsExiledByPermanent(kaho.getId())).isEmpty();
    }

    @Test
    @CardUsed({ThrashThreat.class, GrizzlyBears.class})
    @DisplayName("A split card isn't cast as its half whose mana value isn't X")
    void doesNotCastSplitHalfWithOtherManaValue() {
        Permanent kaho = harness.addToBattlefieldAndReturn(player1, new KahoMinamoHistorian());
        kaho.setSummoningSick(false);
        harness.addToBattlefield(player2, new GrizzlyBears());
        ThrashThreat thrashThreat = new ThrashThreat();
        gd.addToExile(player1.getId(), thrashThreat, kaho.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 0, 2, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Thrash — Target creature you control deals damage equal to its power to target "
                        + "creature or planeswalker you don't control");
    }

    @Test
    @CardUsed(ThrashThreat.class)
    @DisplayName("A split card isn't offered for X equal to its combined mana value, which no half has")
    void doesNotOfferSplitCardForCombinedManaValue() {
        Permanent kaho = harness.addToBattlefieldAndReturn(player1, new KahoMinamoHistorian());
        kaho.setSummoningSick(false);
        ThrashThreat thrashThreat = new ThrashThreat();
        gd.addToExile(player1.getId(), thrashThreat, kaho.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.activateAbility(player1, 0, 0, 6, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.getCardsExiledByPermanent(kaho.getId())).containsExactly(thrashThreat);
    }

    @Test
    void maySearchForZeroInstants() {
        SpiritualVisit visit = new SpiritualVisit();
        harness.setLibrary(player1, List.of(visit));
        harness.setHand(player1, List.of(new KahoMinamoHistorian()));
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.handleCardChosen(player1, -1);

        Permanent kaho = findPermanent(player1, "Kaho, Minamo Historian");
        assertThat(gd.getCardsExiledByPermanent(kaho.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(visit);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    void cannotCastAnExiledSpellWithoutLegalTargets() {
        Permanent kaho = harness.addToBattlefieldAndReturn(player1, new KahoMinamoHistorian());
        kaho.setSummoningSick(false);
        OppressiveWill spell = new OppressiveWill();
        gd.addToExile(player1.getId(), spell, kaho.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, 0, 3, null);
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.getCardsExiledByPermanent(kaho.getId())).containsExactly(spell);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    void controllerCanCastAnExiledCardOwnedByAnotherPlayer() {
        Permanent kaho = harness.addToBattlefieldAndReturn(player2, new KahoMinamoHistorian());
        kaho.setSummoningSick(false);
        SpiritualVisit visit = new SpiritualVisit();
        gd.addToExile(player1.getId(), visit, kaho.getId());
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player2, 0, 0, 1, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Spirit");
        harness.assertInGraveyard(player1, "Spiritual Visit");
        harness.assertNotInGraveyard(player2, "Spiritual Visit");
        assertThat(gd.getCardsExiledByPermanent(kaho.getId())).isEmpty();
    }

    @Test
    void cannotCastAnUnlinkedExiledCard() {
        Permanent kaho = harness.addToBattlefieldAndReturn(player1, new KahoMinamoHistorian());
        kaho.setSummoningSick(false);
        SpiritualVisit visit = new SpiritualVisit();
        harness.setExile(player1, List.of(visit));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, 1, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(visit);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void cannotBypassDosansCastingRestrictionDuringOpponentsTurn() {
        Permanent kaho = harness.addToBattlefieldAndReturn(player1, new KahoMinamoHistorian());
        kaho.setSummoningSick(false);
        harness.addToBattlefield(player2, new DosanTheFallingLeaf());
        SpiritualVisit visit = new SpiritualVisit();
        gd.addToExile(player1.getId(), visit, kaho.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player1, 0, 0, 1, null);
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, true);
        }

        assertThat(gd.stack).isEmpty();
        assertThat(gd.getCardsExiledByPermanent(kaho.getId())).containsExactly(visit);
        harness.assertNotOnBattlefield(player1, "Spirit");
    }
}
