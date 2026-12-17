package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.a.AltarsReap;
import com.github.laxika.magicalvibes.cards.a.AshnodsAltar;
import com.github.laxika.magicalvibes.cards.b.BoseijuWhoSheltersAll;
import com.github.laxika.magicalvibes.cards.b.BoneSplinters;
import com.github.laxika.magicalvibes.cards.c.CounselOfTheSoratami;
import com.github.laxika.magicalvibes.cards.f.FinaleOfPromise;
import com.github.laxika.magicalvibes.cards.f.FodderLaunch;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.k.KrrikSonOfYawgmoth;
import com.github.laxika.magicalvibes.cards.m.MemorysJourney;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.n.NorthStar;
import com.github.laxika.magicalvibes.cards.r.RaiseDead;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SkirkProspector;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.t.TaxTaker;
import com.github.laxika.magicalvibes.cards.t.Thoughtbind;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({HelmutZemoMastermind.class, CounselOfTheSoratami.class, GrizzlyBears.class, Shock.class})
class HelmutZemoMastermindTest extends BaseCardTest {

    @Test
    @DisplayName("Targets only instants and sorceries within its power")
    void targetsCardsWithinPower() {
        Permanent helmut = addReadyHelmut();
        Card shock = new Shock();
        Card counsel = new CounselOfTheSoratami();
        Card creature = new GrizzlyBears();
        PermanentGrants.setPowerBoost(gd, helmut, 2);
        harness.setGraveyard(player1, List.of(shock, counsel, creature));
        harness.setGraveyard(player2, List.of(new Shock()));

        declareAttack();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactly(shock.getId(), counsel.getId());
    }

    @Test
    @DisplayName("Casts the chosen card with mana payment, exiles it, and puts a counter on Helmut")
    void castsChosenCardAndPutsCounterOnHelmut() {
        Permanent helmut = addReadyHelmut();
        PermanentGrants.setPowerBoost(gd, helmut, 2);
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        int handSizeBefore = gd.playerHands.get(player1.getId()).size();
        harness.setGraveyard(player1, List.of(counsel));

        declareAttack();
        harness.handleMultipleCardsChosen(player1, List.of(counsel.getId()));
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(helmut.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeBefore + 2);
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(counsel.getId()));
    }

    @Test
    @DisplayName("Uses the attacker's power when checking the graveyard target")
    void targetMustStillFitPowerOnResolution() {
        Permanent helmut = addReadyHelmut();
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        PermanentGrants.setPowerBoost(gd, helmut, 2);
        harness.setGraveyard(player1, List.of(counsel));

        declareAttack();
        harness.handleMultipleCardsChosen(player1, List.of(counsel.getId()));
        PermanentGrants.setPowerBoost(gd, helmut, 0);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(counsel.getId()));
    }

    @Test
    @DisplayName("Cannot cast the chosen spell without enough mana")
    void cannotCastWithoutMana() {
        Permanent helmut = addReadyHelmut();
        PermanentGrants.setPowerBoost(gd, helmut, 1);
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setGraveyard(player1, List.of(counsel));

        declareAttack();
        harness.handleMultipleCardsChosen(player1, List.of(counsel.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(counsel);
        assertThat(gd.stack).isEmpty();
        assertThat(helmut.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Declining the cast leaves the card in the graveyard and adds no counter")
    void decliningCastAddsNoCounter() {
        Permanent helmut = addReadyHelmut();
        PermanentGrants.setPowerBoost(gd, helmut, 1);
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setGraveyard(player1, List.of(counsel));

        declareAttack();
        harness.handleMultipleCardsChosen(player1, List.of(counsel.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(counsel);
        assertThat(gd.stack).isEmpty();
        assertThat(helmut.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("The counter is placed during the attack ability's resolution")
    void counterIsPlacedBeforePlayersReceivePriority() {
        Permanent helmut = addReadyHelmut();
        PermanentGrants.setPowerBoost(gd, helmut, 1);
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setGraveyard(player1, List.of(counsel));

        declareAttack();
        harness.handleMultipleCardsChosen(player1, List.of(counsel.getId()));
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(helmut.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(counsel);
    }

    @Test
    @CardUsed({MemorysJourney.class, GrizzlyBears.class})
    @DisplayName("A spell that pauses for its graveyard card targets still puts the counter on Helmut once cast")
    void spellPausedForGraveyardTargetsStillPutsCounterOnHelmut() {
        Permanent helmut = addReadyHelmut();
        MemorysJourney journey = new MemorysJourney();
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(journey, bears));

        declareAttack();
        harness.handleMultipleCardsChosen(player1, List.of(journey.getId()));
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player1.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNotNull();
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));

        assertThat(helmut.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(journey);
        assertThat(gd.stack.getFirst().getTargetCardIds()).containsExactly(bears.getId());
    }

    @Test
    @CardUsed({MemorysJourney.class, GrizzlyBears.class})
    @DisplayName("A spell cast for its mana cost pays its mana only after its graveyard card targets are chosen")
    void paidSpellPaysItsManaAfterItsGraveyardCardTargets() {
        addReadyHelmut();
        MemorysJourney journey = new MemorysJourney();
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(journey, bears));

        declareAttack();
        harness.handleMultipleCardsChosen(player1, List.of(journey.getId()));
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player1.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNotNull();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(2);
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));

        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(journey);
    }

    @Test
    @CardUsed({MemorysJourney.class, GrizzlyBears.class})
    @DisplayName("A spell whose mana can't be paid once its graveyard card targets are chosen stays in the graveyard")
    void paidSpellWithoutManaAfterItsGraveyardCardTargetsStaysInGraveyard() {
        Permanent helmut = addReadyHelmut();
        MemorysJourney journey = new MemorysJourney();
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(journey, bears));

        declareAttack();
        harness.handleMultipleCardsChosen(player1, List.of(journey.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player1.getId());
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(journey, bears);
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(journey);
        assertThat(helmut.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.pausedGraveyardCasts).isEmpty();
    }

    @Test
    @CardUsed({MemorysJourney.class, GrizzlyBears.class, Island.class})
    @DisplayName("A spell cast for its mana cost may tap lands for mana after its graveyard card targets are chosen")
    void paidSpellMayTapLandsForManaAfterItsGraveyardCardTargets() {
        Permanent helmut = addReadyHelmut();
        Permanent firstIsland = harness.addToBattlefieldAndReturn(player1, new Island());
        Permanent secondIsland = harness.addToBattlefieldAndReturn(player1, new Island());
        MemorysJourney journey = new MemorysJourney();
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(journey, bears));

        declareAttack();
        harness.handleMultipleCardsChosen(player1, List.of(journey.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player1.getId());
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(firstIsland));
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(secondIsland));
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(journey);
        assertThat(gd.stack.getFirst().getTargetCardIds()).containsExactly(bears.getId());
        assertThat(helmut.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @CardUsed({MemorysJourney.class, GrizzlyBears.class, Island.class})
    @DisplayName("Not casting at the payment step after its graveyard card targets leaves the spell in the graveyard")
    void decliningToPayAfterGraveyardCardTargetsLeavesTheSpellInTheGraveyard() {
        Permanent helmut = addReadyHelmut();
        harness.addToBattlefield(player1, new Island());
        harness.addToBattlefield(player1, new Island());
        MemorysJourney journey = new MemorysJourney();
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(journey, bears));

        declareAttack();
        harness.handleMultipleCardsChosen(player1, List.of(journey.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player1.getId());
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(journey, bears);
        assertThat(helmut.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.pausedGraveyardCasts).isEmpty();
    }

    @Test
    @CardUsed({Island.class})
    @DisplayName("An untargeted spell cast for its mana cost may tap lands for its mana")
    void untargetedPaidSpellMayTapLandsForItsMana() {
        Permanent helmut = addReadyHelmut();
        PermanentGrants.setPowerBoost(gd, helmut, 2);
        List<Permanent> islands = List.of(harness.addToBattlefieldAndReturn(player1, new Island()),
                harness.addToBattlefieldAndReturn(player1, new Island()),
                harness.addToBattlefieldAndReturn(player1, new Island()));
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setGraveyard(player1, List.of(counsel));

        declareAttack();
        harness.handleMultipleCardsChosen(player1, List.of(counsel.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        for (Permanent island : islands) {
            harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(island));
        }
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(counsel);
        assertThat(helmut.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @CardUsed({RaiseDead.class, GrizzlyBears.class, Swamp.class})
    @DisplayName("A spell targeting a graveyard card may tap a land for its mana once that target is chosen")
    void spellTargetingAGraveyardCardMayTapALandForItsManaOnceItsTargetIsChosen() {
        addReadyHelmut();
        Permanent swamp = harness.addToBattlefieldAndReturn(player1, new Swamp());
        RaiseDead raiseDead = new RaiseDead();
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(raiseDead, bears));

        declareAttack();
        harness.handleMultipleCardsChosen(player1, List.of(raiseDead.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(swamp));
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(raiseDead);
    }

    @Test
    @CardUsed({BoneSplinters.class, AshnodsAltar.class, Swamp.class})
    @DisplayName("A spell whose additional cost a mana ability made unpayable isn't cast and stays in the graveyard")
    void spellWhoseAdditionalCostAManaAbilityMadeUnpayableIsNotCast() {
        addReadyHelmut();
        harness.addToBattlefield(player1, new AshnodsAltar());
        Permanent swamp = harness.addToBattlefieldAndReturn(player1, new Swamp());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        BoneSplinters splinters = new BoneSplinters();
        harness.setGraveyard(player1, List.of(splinters));

        declareAttack();
        harness.handleMultipleCardsChosen(player1, List.of(splinters.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());
        harness.handlePermanentChosen(player1, gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)
                .validPermanentIds().getFirst());
        harness.activateAbility(player1, 1, null, null);
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(swamp));
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(splinters);
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(splinters);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(bears);
        assertThat(gd.pausedGraveyardCasts).isEmpty();
    }

    @Test
    @CardUsed({BoneSplinters.class, AshnodsAltar.class, Swamp.class, ThaliaGuardianOfThraben.class, TaxTaker.class})
    @DisplayName("A tax paid for a spell that then can't be cast triggers nothing")
    void taxPaidForAnAbandonedCastTriggersNothing() {
        addReadyHelmut();
        harness.addToBattlefield(player1, new AshnodsAltar());
        Permanent swamp = harness.addToBattlefieldAndReturn(player1, new Swamp());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.addToBattlefield(player2, new TaxTaker());
        BoneSplinters splinters = new BoneSplinters();
        harness.setGraveyard(player1, List.of(splinters));

        declareAttack();
        harness.handleMultipleCardsChosen(player1, List.of(splinters.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());
        harness.handlePermanentChosen(player1, gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)
                .validPermanentIds().getFirst());
        harness.activateAbility(player1, 1, null, null);
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(swamp));
        harness.handleListChoice(player1, CastAnnouncer.PAY);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(splinters);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getCard().getName().equals("Treasure"));
    }

    @Test
    @CardUsed({AltarsReap.class, AshnodsAltar.class, BoseijuWhoSheltersAll.class, Swamp.class, Thoughtbind.class})
    @DisplayName("Mana that makes a spell uncounterable, paid for a cast that is then undone, doesn't protect a later cast")
    void uncounterableManaPaidForAnAbandonedCastDoesNotProtectALaterCast() {
        Permanent helmut = addReadyHelmut();
        PermanentGrants.setPowerBoost(gd, helmut, 2);
        Permanent altar = harness.addToBattlefieldAndReturn(player1, new AshnodsAltar());
        Permanent boseiju = harness.addToBattlefieldAndReturn(player1, new BoseijuWhoSheltersAll());
        Permanent swamp = harness.addToBattlefieldAndReturn(player1, new Swamp());
        AltarsReap reap = new AltarsReap();
        harness.setGraveyard(player1, List.of(reap));

        declareAttack();
        harness.handleMultipleCardsChosen(player1, List.of(reap.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)
                .validPermanentIds().getFirst());
        List<Permanent> battlefield = gd.playerBattlefields.get(player1.getId());
        harness.activateAbility(player1, battlefield.indexOf(altar), null, null);
        harness.activateAbility(player1, battlefield.indexOf(boseiju), null, null);
        harness.tapPermanent(player1, battlefield.indexOf(swamp));
        harness.handleListChoice(player1, CastAnnouncer.PAY);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(reap);

        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setGraveyard(player1, List.of());
        harness.setHand(player1, List.of(reap));
        harness.setHand(player2, List.of(new Thoughtbind()));
        harness.addMana(player2, ManaColor.BLUE, 3);
        gd.playerManaPools.put(player1.getId(), new ManaPool());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.ensurePriority(player1);
        harness.castInstantWithSacrifice(player1, 0, null, bears.getId());
        harness.ensurePriority(player2);
        harness.castInstant(player2, 0, reap.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(reap);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @CardUsed({FodderLaunch.class, KrrikSonOfYawgmoth.class, SkirkProspector.class, Mountain.class, Swamp.class})
    @DisplayName("Life paid for a spell's black mana is given back when the spell then can't be cast")
    void lifePaidForAnAbandonedCastIsGivenBack() {
        Permanent helmut = addReadyHelmut();
        PermanentGrants.setPowerBoost(gd, helmut, 2);
        harness.addToBattlefield(player1, new KrrikSonOfYawgmoth());
        Permanent prospector = harness.addToBattlefieldAndReturn(player1, new SkirkProspector());
        Permanent firstMountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Permanent secondMountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        harness.addToBattlefield(player1, new Swamp());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        FodderLaunch launch = new FodderLaunch();
        harness.setGraveyard(player1, List.of(launch));

        declareAttack();
        harness.handleMultipleCardsChosen(player1, List.of(launch.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());
        harness.handlePermanentChosen(player1, prospector.getId());
        List<Permanent> battlefield = gd.playerBattlefields.get(player1.getId());
        harness.tapPermanent(player1, battlefield.indexOf(firstMountain));
        harness.tapPermanent(player1, battlefield.indexOf(secondMountain));
        harness.activateAbility(player1, battlefield.indexOf(prospector), null, null);
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(launch);
        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(bears);
    }

    @Test
    @CardUsed({BoneSplinters.class, AshnodsAltar.class, Forest.class, Swamp.class, NorthStar.class,
            FinaleOfPromise.class})
    @DisplayName("A spell that then can't be cast doesn't use up a permission to spend mana as though any type")
    void anyTypePermissionUsedByAnAbandonedCastIsNotUsedUpLater() {
        addReadyHelmut();
        Permanent altar = harness.addToBattlefieldAndReturn(player1, new AshnodsAltar());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.addToBattlefield(player1, new Swamp());
        harness.addToBattlefield(player1, new NorthStar());
        harness.addToBattlefield(player1, new NorthStar());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        BoneSplinters splinters = new BoneSplinters();
        FinaleOfPromise finale = new FinaleOfPromise();
        harness.setGraveyard(player1, List.of(splinters));
        harness.setHand(player1, List.of(finale));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.COLORLESS, 8);
        List<Permanent> battlefield = gd.playerBattlefields.get(player1.getId());
        harness.activateAbility(player1, battlefield.size() - 2, 0, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, battlefield.size() - 1, 0, null, null);
        harness.passBothPriorities();

        declareAttack();
        harness.handleMultipleCardsChosen(player1, List.of(splinters.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, target.getId());
        harness.handlePermanentChosen(player1, gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)
                .validPermanentIds().getFirst());
        harness.activateAbility(player1, battlefield.indexOf(altar), null, null);
        harness.tapPermanent(player1, battlefield.indexOf(forest));
        harness.handleListChoice(player1, CastAnnouncer.PAY);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(splinters);

        Permanent sacrificed = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        gd.playerManaPools.put(player1.getId(), new ManaPool());
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castSorcery(player1, 0, 1, List.of(splinters.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, target.getId());
        harness.handlePermanentChosen(player1, sacrificed.getId());

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == splinters);
        assertThat(gd.hasPendingAnyManaTypeForNextSpellThisTurn(player1.getId())).isTrue();
    }

    @Test
    @CardUsed({FodderLaunch.class, KrrikSonOfYawgmoth.class, SkirkProspector.class, Mountain.class})
    @DisplayName("A spell whose black mana only K'rrik's life payment covers still asks for its mana")
    void blackManaPayableOnlyWithLifeIsAskedFor() {
        Permanent helmut = addReadyHelmut();
        PermanentGrants.setPowerBoost(gd, helmut, 2);
        harness.addToBattlefield(player1, new KrrikSonOfYawgmoth());
        Permanent prospector = harness.addToBattlefieldAndReturn(player1, new SkirkProspector());
        List<Permanent> mountains = List.of(harness.addToBattlefieldAndReturn(player1, new Mountain()),
                harness.addToBattlefieldAndReturn(player1, new Mountain()),
                harness.addToBattlefieldAndReturn(player1, new Mountain()));
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        FodderLaunch launch = new FodderLaunch();
        harness.setGraveyard(player1, List.of(launch));

        declareAttack();
        harness.handleMultipleCardsChosen(player1, List.of(launch.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());
        harness.handlePermanentChosen(player1, prospector.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        List<Permanent> battlefield = gd.playerBattlefields.get(player1.getId());
        mountains.forEach(mountain -> harness.tapPermanent(player1, battlefield.indexOf(mountain)));
        harness.handleListChoice(player1, CastAnnouncer.PAY);
        if (gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class) != null) {
            harness.handlePermanentChosen(player1, prospector.getId());
        }

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == launch);
        assertThat(gd.getLife(player1.getId())).isEqualTo(18);
    }

    @Test
    @CardUsed({BoneSplinters.class, Forest.class, NorthStar.class})
    @DisplayName("A spell whose mana only North Star's any-type permission covers still asks for its mana")
    void manaPayableOnlyWithAnyTypePermissionIsAskedFor() {
        addReadyHelmut();
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent northStar = harness.addToBattlefieldAndReturn(player1, new NorthStar());
        Permanent sacrificed = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        BoneSplinters splinters = new BoneSplinters();
        harness.setGraveyard(player1, List.of(splinters));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(northStar), 0, null,
                null);
        harness.passBothPriorities();

        declareAttack();
        harness.handleMultipleCardsChosen(player1, List.of(splinters.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, target.getId());
        harness.handlePermanentChosen(player1, sacrificed.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(forest));
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == splinters);
    }

    private Permanent addReadyHelmut() {
        Permanent helmut = harness.addToBattlefieldAndReturn(player1, new HelmutZemoMastermind());
        helmut.setSummoningSick(false);
        return helmut;
    }

    private void declareAttack() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player1, List.of(0));
    }
}
