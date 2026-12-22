package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DuskmantleHouseOfShadow;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.Reclaim;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.t.TormodsCrypt;
import com.github.laxika.magicalvibes.cards.w.WateryGrave;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AkutaBornOfAsh.class, GrizzlyBears.class, Swamp.class, Forest.class,
        WateryGrave.class, TormodsCrypt.class, Reclaim.class, DuskmantleHouseOfShadow.class})
class AkutaBornOfAshTest extends BaseCardTest {

    @Test
    @DisplayName("Equal hand sizes do not trigger Akuta's ability")
    void doesNotTriggerWithEqualHandSizes() {
        harness.setGraveyard(player1, List.of(new AkutaBornOfAsh()));
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setHand(player2, List.of(new GrizzlyBears()));

        advanceToUpkeep(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Akuta does not trigger during an opponent's upkeep")
    void doesNotTriggerDuringOpponentsUpkeep() {
        harness.setGraveyard(player1, List.of(new AkutaBornOfAsh()));
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.setHand(player2, List.of());
        harness.addToBattlefield(player1, new Swamp());

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Akuta, Born of Ash");
    }

    @Test
    @DisplayName("The sacrifice returns only the triggering Akuta and cannot use an opponent's Swamp")
    void returnsOnlySourceAndOffersOnlyControlledSwamps() {
        AkutaBornOfAsh akuta = new AkutaBornOfAsh();
        GrizzlyBears otherCard = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(akuta, otherCard));
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setHand(player2, List.of());
        Permanent swamp = harness.addToBattlefieldAndReturn(player1, new Swamp());
        Permanent secondSwamp = harness.addToBattlefieldAndReturn(player1, new Swamp());
        harness.addToBattlefield(player2, new Swamp());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                .containsExactlyInAnyOrder(swamp.getId(), secondSwamp.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(swamp.getId()));

        harness.assertOnBattlefield(player1, "Akuta, Born of Ash");
        harness.assertNotInGraveyard(player1, "Akuta, Born of Ash");
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Swamp");
        harness.assertOnBattlefield(player2, "Swamp");
    }

    @Test
    @DisplayName("Triggers from the graveyard when the controller has more cards in hand")
    void triggersWithMoreCardsInHand() {
        AkutaBornOfAsh akuta = new AkutaBornOfAsh();
        harness.setGraveyard(player1, List.of(akuta));
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addToBattlefield(player1, new Swamp());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
    }

    @Test
    @DisplayName("Does not trigger when the controller does not have more cards than each opponent")
    void doesNotTriggerWithoutHandAdvantage() {
        harness.setGraveyard(player1, List.of(new AkutaBornOfAsh()));
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setHand(player2, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addToBattlefield(player1, new Swamp());

        advanceToUpkeep(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
    }

    @Test
    @DisplayName("Rechecks the hand-size condition when the trigger resolves")
    void doesNotResolveAfterHandAdvantageIsLost() {
        harness.setGraveyard(player1, List.of(new AkutaBornOfAsh()));
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addToBattlefield(player1, new Swamp());

        advanceToUpkeep(player1);
        assertThat(gd.stack).hasSize(1);
        harness.setHand(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Swamp");
        harness.assertInGraveyard(player1, "Akuta, Born of Ash");

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.pendingMayAbilities).isEmpty();
    }

    @Test
    @DisplayName("Sacrificing a Swamp returns Akuta from the graveyard to the battlefield")
    void sacrificeSwampReturnsAkuta() {
        AkutaBornOfAsh akuta = new AkutaBornOfAsh();
        harness.setGraveyard(player1, List.of(akuta));
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.setHand(player2, List.of(new GrizzlyBears()));
        Permanent swamp = harness.addToBattlefieldAndReturn(player1, new Swamp());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(akuta.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getId().equals(swamp.getId()))
                .anyMatch(permanent -> permanent.getId().equals(forest.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(card -> card.getId().equals(akuta.getId()));
    }

    @Test
    @DisplayName("Returns Akuta as part of the resolving ability after the Swamp is chosen")
    void returnsAkutaWithoutSeparatePriorityWindow() {
        AkutaBornOfAsh akuta = new AkutaBornOfAsh();
        harness.setGraveyard(player1, List.of(akuta));
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.setHand(player2, List.of(new GrizzlyBears()));
        Permanent swamp = harness.addToBattlefieldAndReturn(player1, new Swamp());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(akuta.getId()))
                .noneMatch(permanent -> permanent.getId().equals(swamp.getId()));
    }

    @Test
    @DisplayName("Declining the optional sacrifice leaves Akuta in the graveyard")
    void decliningSacrificeLeavesAkutaInGraveyard() {
        AkutaBornOfAsh akuta = new AkutaBornOfAsh();
        harness.setGraveyard(player1, List.of(akuta));
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.setHand(player2, List.of(new GrizzlyBears()));
        Permanent swamp = harness.addToBattlefieldAndReturn(player1, new Swamp());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(akuta.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getId().equals(swamp.getId()));
    }

    @Test
    @DisplayName("A nonbasic land with the Swamp type can be sacrificed to return Akuta")
    void nonbasicSwampCanBeSacrificed() {
        harness.setGraveyard(player1, List.of(new AkutaBornOfAsh()));
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setHand(player2, List.of());
        harness.addToBattlefield(player1, new WateryGrave());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Watery Grave");
        harness.assertOnBattlefield(player1, "Akuta, Born of Ash");
    }

    @Test
    @DisplayName("If Akuta is exiled in response, a Swamp can still be sacrificed but Akuta doesn't return")
    void doesNotReturnIfExiledInResponse() {
        harness.setGraveyard(player1, List.of(new AkutaBornOfAsh()));
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setHand(player2, List.of());
        harness.addToBattlefield(player1, new TormodsCrypt());
        harness.addToBattlefield(player1, new Swamp());

        advanceToUpkeep(player1);
        harness.activateAbility(player1, 0, null, player1.getId());
        harness.passBothPriorities();
        harness.assertNotInGraveyard(player1, "Akuta, Born of Ash");
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Swamp");
        harness.assertNotOnBattlefield(player1, "Akuta, Born of Ash");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card instanceof AkutaBornOfAsh);
    }

    @Test
    @DisplayName("Doesn't return Akuta if it left the graveyard and came back before the trigger resolved")
    void doesNotReturnIfItLeftGraveyardAndCameBack() {
        AkutaBornOfAsh akuta = new AkutaBornOfAsh();
        harness.setGraveyard(player1, List.of(akuta));
        harness.setLibrary(player1, List.of());
        harness.setHand(player1, List.of(new Reclaim(), new GrizzlyBears()));
        harness.setHand(player2, List.of());
        harness.addToBattlefield(player1, new DuskmantleHouseOfShadow());
        harness.addToBattlefield(player1, new Swamp());

        advanceToUpkeep(player1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player1, 0, akuta.getId());
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(akuta);

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.activateAbility(player1, 0, 0, null, player1.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Akuta, Born of Ash");
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player1, "Swamp");
        harness.assertInGraveyard(player1, "Akuta, Born of Ash");
        harness.assertNotOnBattlefield(player1, "Akuta, Born of Ash");
    }

    @Test
    @DisplayName("Without a Swamp, the sacrifice isn't offered and Akuta stays in the graveyard")
    void acceptingWithoutSwampDoesNotReturnAkuta() {
        AkutaBornOfAsh akuta = new AkutaBornOfAsh();
        harness.setGraveyard(player1, List.of(akuta));
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.setHand(player2, List.of(new GrizzlyBears()));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(akuta.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().getId().equals(akuta.getId()));
    }
}
