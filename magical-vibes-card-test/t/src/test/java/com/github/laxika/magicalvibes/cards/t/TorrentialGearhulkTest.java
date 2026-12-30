package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.b.BurstLightning;
import com.github.laxika.magicalvibes.cards.c.CounselOfTheSoratami;
import com.github.laxika.magicalvibes.cards.c.Cancel;
import com.github.laxika.magicalvibes.cards.f.FallingTimber;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.IncendiarySabotage;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.MemorysJourney;
import com.github.laxika.magicalvibes.cards.m.MeteorCrater;
import com.github.laxika.magicalvibes.cards.n.NoxiousRevival;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TorrentialGearhulk.class, Shock.class, CounselOfTheSoratami.class,
        GrizzlyBears.class, Cancel.class, IncendiarySabotage.class, FallingTimber.class, MeteorCrater.class})
class TorrentialGearhulkTest extends BaseCardTest {

    @Test
    @DisplayName("A kicker that adds a target is offered, and the kicked spell asks for its second target")
    void kickerThatAddsATargetAsksForTheSecondTarget() {
        FallingTimber fallingTimber = new FallingTimber();
        harness.setGraveyard(player1, List.of(fallingTimber));
        Permanent land = harness.addToBattlefieldAndReturn(player1, new MeteorCrater());
        Permanent firstBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent secondBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new TorrentialGearhulk()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(fallingTimber.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(harness.promptText(player1)).contains("kicker");
        harness.handleListChoice(player1, "Pay the kicker cost (sacrifice a land)");
        harness.handlePermanentChosen(player1, firstBears.getId());
        PendingInteraction.PermanentChoice secondTarget =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(secondTarget.validIds()).contains(secondBears.getId()).doesNotContain(firstBears.getId());
        // Its only land is sacrificed for the kicker unasked.
        harness.handlePermanentChosen(player1, secondBears.getId());

        StackEntry timber = gd.stack.getLast();
        assertThat(timber.getCard().getId()).isEqualTo(fallingTimber.getId());
        assertThat(timber.getTargetIds()).containsExactly(firstBears.getId(), secondBears.getId());
        assertThat(timber.isKicked()).isTrue();
        harness.assertInGraveyard(player1, "Meteor Crater");
    }

    @Test
    @CardUsed(BurstLightning.class)
    @DisplayName("The kicker of the instant it casts may be paid with mana spendable only on kicked spells")
    void kickerPaidWithManaForKickedSpells() {
        BurstLightning burstLightning = new BurstLightning();
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(burstLightning));
        harness.setHand(player1, List.of(new TorrentialGearhulk()));
        harness.addMana(player1, ManaColor.BLUE, 6);
        new ManaRestriction.KickedCosts().applyTo(gd.playerManaPools.get(player1.getId()), ManaColor.COLORLESS, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(burstLightning.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(harness.promptText(player1)).contains("kicker");
        harness.handleListChoice(player1, "Pay the kicker cost ({4})");
        harness.handlePermanentChosen(player1, bears.getId());

        StackEntry cast = gd.stack.getLast();
        assertThat(cast.getCard().getId()).isEqualTo(burstLightning.getId());
        assertThat(cast.isKicked()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @CardUsed(BurstLightning.class)
    @DisplayName("The kicker of the instant it casts isn't offered for mana spendable only on creature spells")
    void kickerNotOfferedForManaItCantSpend() {
        BurstLightning burstLightning = new BurstLightning();
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(burstLightning));
        harness.setHand(player1, List.of(new TorrentialGearhulk()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castCreature(player1, 0);
        new ManaRestriction.CreatureSpells().applyTo(gd.playerManaPools.get(player1.getId()), ManaColor.COLORLESS,
                4);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(burstLightning.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, bears.getId());

        StackEntry cast = gd.stack.getLast();
        assertThat(cast.getCard().getId()).isEqualTo(burstLightning.getId());
        assertThat(cast.isKicked()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(4);
    }

    @Test
    @CardUsed({NoxiousRevival.class, ThaliaGuardianOfThraben.class})
    @DisplayName("The tax on the instant it casts may be paid with mana spendable only on spells cast from a graveyard")
    void taxPaidWithManaForGraveyardSpells() {
        NoxiousRevival revival = new NoxiousRevival();
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(revival, bears));
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.setHand(player1, List.of(new TorrentialGearhulk()));
        harness.addMana(player1, ManaColor.BLUE, 6);
        new ManaRestriction.GraveyardSpells().applyTo(gd.playerManaPools.get(player1.getId()), ManaColor.COLORLESS,
                1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(revival.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));

        StackEntry cast = gd.stack.getLast();
        assertThat(cast.getCard().getId()).isEqualTo(revival.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("ETB targets only an instant from your graveyard")
    void etbTargetsOnlyAnInstantFromYourGraveyard() {
        Card instant = new Shock();
        Card sorcery = new CounselOfTheSoratami();
        Card opponentInstant = new Shock();
        harness.setGraveyard(player1, List.of(instant, sorcery));
        harness.setGraveyard(player2, List.of(opponentInstant));
        harness.setHand(player1, List.of(new TorrentialGearhulk()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactly(instant.getId());
    }

    @Test
    @CardUsed(NoxiousRevival.class)
    @DisplayName("An instant that targets a graveyard card can't target itself as it is cast from the graveyard")
    void graveyardTargetingInstantCannotTargetItself() {
        NoxiousRevival revival = new NoxiousRevival();
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(revival, bears));
        harness.setHand(player1, List.of(new TorrentialGearhulk()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(revival.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.MultiGraveyardChoice target =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(target.validCardIds()).contains(bears.getId()).doesNotContain(revival.getId());
    }

    @Test
    @CardUsed({NoxiousRevival.class, ThaliaGuardianOfThraben.class, Island.class})
    @DisplayName("A taxed instant that targets a graveyard card can't target itself while its tax waits for the target")
    void taxedGraveyardTargetingInstantCannotTargetItself() {
        NoxiousRevival revival = new NoxiousRevival();
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(revival, bears));
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Permanent island = harness.addToBattlefieldAndReturn(player1, new Island());
        harness.setHand(player1, List.of(new TorrentialGearhulk()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(revival.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.MultiGraveyardChoice target =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(target.validCardIds()).contains(bears.getId()).doesNotContain(revival.getId());
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(island));
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        StackEntry cast = gd.stack.getLast();
        assertThat(cast.getCard().getId()).isEqualTo(revival.getId());
        assertThat(cast.getTargetCardIds()).containsExactly(bears.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(revival);
    }

    @Test
    @CardUsed({MemorysJourney.class, ThaliaGuardianOfThraben.class, Island.class})
    @DisplayName("A taxed instant chooses its target player and its graveyard card targets before its payment is asked")
    void taxedInstantChoosesAllItsTargetsBeforeItsTax() {
        MemorysJourney journey = new MemorysJourney();
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(journey, bears));
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Permanent island = harness.addToBattlefieldAndReturn(player1, new Island());
        harness.setHand(player1, List.of(new TorrentialGearhulk()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(journey.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player1.getId());

        PendingInteraction.MultiGraveyardChoice cards =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(cards).isNotNull();
        assertThat(cards.validCardIds()).contains(bears.getId()).doesNotContain(journey.getId());
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(island));
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        StackEntry cast = gd.stack.getLast();
        assertThat(cast.getCard().getId()).isEqualTo(journey.getId());
        assertThat(cast.getTargetId()).isEqualTo(player1.getId());
        assertThat(cast.getTargetCardIds()).containsExactly(bears.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(journey);
    }

    @Test
    @CardUsed({MemorysJourney.class, ThaliaGuardianOfThraben.class, Island.class})
    @DisplayName("Not casting a taxed instant at its payment after its graveyard card targets leaves it in the graveyard")
    void decliningTheTaxAfterTheGraveyardTargetsLeavesTheInstantUncast() {
        MemorysJourney journey = new MemorysJourney();
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(journey, bears));
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.addToBattlefield(player1, new Island());
        harness.setHand(player1, List.of(new TorrentialGearhulk()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(journey.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player1.getId());
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(journey.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(journey, bears);
    }

    @Test
    @DisplayName("Casts the chosen instant for free and exiles it after resolution")
    void castsInstantForFreeAndExilesIt() {
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(shock));
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new TorrentialGearhulk()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(shock.getId()));
    }

    @Test
    void mayDeclineCastingAndLeaveInstantInGraveyard() {
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(shock));
        harness.setHand(player1, List.of(new TorrentialGearhulk()));
        harness.addMana(player1, ManaColor.BLUE, 6);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player1, "Shock");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void missingGraveyardTargetDoesNotOfferCasting() {
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(shock));
        harness.setHand(player1, List.of(new TorrentialGearhulk()));
        harness.addMana(player1, ManaColor.BLUE, 6);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));
        harness.setGraveyard(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Torrential Gearhulk");
    }

    @Test
    void canCastCounterspellTargetingSpellAlreadyOnStack() {
        Cancel cancel = new Cancel();
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(cancel));
        harness.setHand(player2, List.of(shock));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, player1.getId());
        harness.setHand(player1, List.of(new TorrentialGearhulk()));
        harness.addMana(player1, ManaColor.BLUE, 6);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(cancel.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, shock.getId());

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(cancel.getId()));
        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Shock");
        harness.assertLife(player1, 20);
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(cancel.getId()));
    }

    @Test
    void cannotPutSpellOnStackWithoutPayingMandatoryArtifactSacrifice() {
        IncendiarySabotage sabotage = new IncendiarySabotage();
        harness.setGraveyard(player1, List.of(sabotage));
        harness.setHand(player1, List.of(new TorrentialGearhulk()));
        harness.addMana(player1, ManaColor.BLUE, 6);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(sabotage.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        boolean sabotageOnStack = gd.stack.stream()
                .anyMatch(entry -> entry.getCard().getId().equals(sabotage.getId()));
        boolean gearhulkOnBattlefield = gd.playerBattlefields.get(player1.getId()).stream()
                .anyMatch(permanent -> permanent.getCard() instanceof TorrentialGearhulk);
        assertThat(sabotageOnStack && gearhulkOnBattlefield).isFalse();
    }
}
