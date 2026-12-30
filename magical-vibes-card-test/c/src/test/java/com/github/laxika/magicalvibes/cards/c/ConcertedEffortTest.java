package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.b.BorosRecruit;
import com.github.laxika.magicalvibes.cards.b.BorosSwiftblade;
import com.github.laxika.magicalvibes.cards.d.DesertNomads;
import com.github.laxika.magicalvibes.cards.d.DimirHouseGuard;
import com.github.laxika.magicalvibes.cards.g.GiverOfRunes;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GuardianOfTheGuildpact;
import com.github.laxika.magicalvibes.cards.m.Memnite;
import com.github.laxika.magicalvibes.cards.r.ReaverTitan;
import com.github.laxika.magicalvibes.cards.s.Sewerdreg;
import com.github.laxika.magicalvibes.cards.s.SiegeWurm;
import com.github.laxika.magicalvibes.cards.t.TrueNameNemesis;
import com.github.laxika.magicalvibes.cards.w.WeatherseedFaeries;
import com.github.laxika.magicalvibes.cards.g.GrayOgre;
import com.github.laxika.magicalvibes.cards.h.HaktosTheUnscarred;
import com.github.laxika.magicalvibes.cards.h.HarbingerOfSpring;
import com.github.laxika.magicalvibes.cards.k.KamiOfFalseHope;
import com.github.laxika.magicalvibes.cards.i.IsamaruHoundOfKonda;
import com.github.laxika.magicalvibes.cards.l.LavabrinkVenturer;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.t.TsaboTavoc;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.cards.e.EmptyShrineKannushi;
import com.github.laxika.magicalvibes.cards.v.VoiceOfAll;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ConcertedEffort.class, BorosRecruit.class, BorosSwiftblade.class, CourierHawk.class,
        SiegeWurm.class, WeatherseedFaeries.class, DesertNomads.class, GuardianOfTheGuildpact.class,
        DimirHouseGuard.class, Sewerdreg.class, ReaverTitan.class, GiverOfRunes.class, GrizzlyBears.class,
        Memnite.class, TrueNameNemesis.class, TsaboTavoc.class, IsamaruHoundOfKonda.class, LavabrinkVenturer.class,
        LlanowarElves.class, GrayOgre.class, HaktosTheUnscarred.class, EmptyShrineKannushi.class,
        VoiceOfAll.class, HarbingerOfSpring.class, KamiOfFalseHope.class})
class ConcertedEffortTest extends BaseCardTest {

    private void resolveUpkeepTrigger(Player activePlayer) {
        gd.turnNumber = 2;
        advanceToUpkeep(activePlayer);
        resolveAllTriggers();
    }

    @Test
    @DisplayName("Shares keywords present among creatures you control at upkeep")
    void sharesKeywords() {
        harness.addToBattlefield(player1, new ConcertedEffort());
        Permanent firstStrike = harness.addToBattlefieldAndReturn(player1, new BorosRecruit());
        Permanent doubleStrike = harness.addToBattlefieldAndReturn(player1, new BorosSwiftblade());
        Permanent flyingAndVigilance = harness.addToBattlefieldAndReturn(player1, new CourierHawk());
        Permanent trample = harness.addToBattlefieldAndReturn(player1, new SiegeWurm());

        resolveUpkeepTrigger(player1);

        assertThat(gqs.hasKeyword(gd, firstStrike, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, firstStrike, Keyword.DOUBLE_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, doubleStrike, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, trample, Keyword.VIGILANCE)).isTrue();
        assertThat(gqs.hasKeyword(gd, flyingAndVigilance, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("Shares protection abilities from creatures you control")
    void sharesProtection() {
        harness.addToBattlefield(player1, new ConcertedEffort());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new BorosRecruit());
        Permanent faeries = harness.addToBattlefieldAndReturn(player1, new WeatherseedFaeries());

        resolveUpkeepTrigger(player1);

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, bears, CardColor.RED)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, faeries, CardColor.RED)).isTrue();
    }

    @Test
    @DisplayName("Shared abilities wear off at end of turn")
    void sharedAbilitiesWearOffAtEndOfTurn() {
        harness.addToBattlefield(player1, new ConcertedEffort());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new BorosRecruit());
        harness.addToBattlefield(player1, new CourierHawk());

        resolveUpkeepTrigger(player1);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isTrue();

        harness.setHand(player1, List.of());
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.CLEANUP);

        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("Checks shared keywords when the upkeep trigger resolves")
    void checksSharedKeywordsAtResolution() {
        harness.addToBattlefield(player1, new ConcertedEffort());
        Permanent recruit = harness.addToBattlefieldAndReturn(player1, new BorosRecruit());

        advanceToUpkeep(player1);
        harness.addToBattlefield(player1, new CourierHawk());
        resolveAllTriggers();

        assertThat(gqs.hasKeyword(gd, recruit, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Triggers during each player's upkeep")
    void triggersDuringEachPlayersUpkeep() {
        harness.addToBattlefield(player1, new ConcertedEffort());
        Permanent recruit = harness.addToBattlefieldAndReturn(player1, new BorosRecruit());
        harness.addToBattlefield(player1, new CourierHawk());

        resolveUpkeepTrigger(player2);

        assertThat(gqs.hasKeyword(gd, recruit, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Shares desertwalk as a landwalk ability")
    void sharesDesertwalk() {
        harness.addToBattlefield(player1, new ConcertedEffort());
        Permanent desertwalker = harness.addToBattlefieldAndReturn(player1, new DesertNomads());
        Permanent recruit = harness.addToBattlefieldAndReturn(player1, new BorosRecruit());

        resolveUpkeepTrigger(player1);

        assertThat(gqs.hasKeyword(gd, recruit, Keyword.DESERTWALK)).isTrue();
        assertThat(gqs.hasKeyword(gd, desertwalker, Keyword.DESERTWALK)).isTrue();
    }

    @Test
    @DisplayName("Shares protection from monocolored sources")
    void sharesProtectionFromMonocolored() {
        harness.addToBattlefield(player1, new ConcertedEffort());
        Permanent guardian = harness.addToBattlefieldAndReturn(player1, new GuardianOfTheGuildpact());
        Permanent recruit = harness.addToBattlefieldAndReturn(player1, new BorosRecruit());

        resolveUpkeepTrigger(player1);

        assertThat(gqs.protectionRules().hasProtectionFromSource(gd, recruit, guardian)).isTrue();
    }

    @Test
    void sharesFearAndSwampwalk() {
        harness.addToBattlefield(player1, new ConcertedEffort());
        Permanent recruit = harness.addToBattlefieldAndReturn(player1, new BorosRecruit());
        harness.addToBattlefield(player1, new DimirHouseGuard());
        harness.addToBattlefield(player1, new Sewerdreg());

        resolveUpkeepTrigger(player1);

        assertThat(gqs.hasKeyword(gd, recruit, Keyword.FEAR)).isTrue();
        assertThat(gqs.hasKeyword(gd, recruit, Keyword.SWAMPWALK)).isTrue();
        assertThat(gqs.hasKeyword(gd, recruit, Keyword.ISLANDWALK)).isFalse();
    }

    @Test
    void doesNotShareOpponentsAbilitiesOrGrantToOpponents() {
        harness.addToBattlefield(player1, new ConcertedEffort());
        Permanent recruit = harness.addToBattlefieldAndReturn(player1, new BorosRecruit());
        Permanent opponentHawk = harness.addToBattlefieldAndReturn(player2, new CourierHawk());

        resolveUpkeepTrigger(player2);

        assertThat(gqs.hasKeyword(gd, recruit, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, opponentHawk, Keyword.FIRST_STRIKE)).isFalse();
    }

    @Test
    void creaturesEnteringAfterResolutionDoNotGainSharedAbilities() {
        harness.addToBattlefield(player1, new ConcertedEffort());
        harness.addToBattlefield(player1, new CourierHawk());
        harness.addToBattlefield(player1, new WeatherseedFaeries());

        resolveUpkeepTrigger(player1);
        Permanent recruit = harness.addToBattlefieldAndReturn(player1, new BorosRecruit());

        assertThat(gqs.hasKeyword(gd, recruit, Keyword.FLYING)).isFalse();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, recruit, CardColor.RED)).isFalse();
    }

    @Test
    void sharesProtectionFromLowManaValuesFromCrewedVehicle() {
        gd.turnNumber = 2;
        java.util.Set<TurnStep> stops = java.util.Set.of(
                TurnStep.PRECOMBAT_MAIN, TurnStep.POSTCOMBAT_MAIN, TurnStep.UPKEEP);
        gd.playerAutoStopSteps.put(player1.getId(), stops);
        gd.playerAutoStopSteps.put(player2.getId(), stops);
        harness.addToBattlefield(player1, new ConcertedEffort());
        Permanent titan = harness.addToBattlefieldAndReturn(player1, new ReaverTitan());
        Permanent wurm = harness.addToBattlefieldAndReturn(player1, new SiegeWurm());
        Permanent recruit = harness.addToBattlefieldAndReturn(player1, new BorosRecruit());
        Permanent hawk = harness.addToBattlefieldAndReturn(player2, new CourierHawk());
        Permanent opposingWurm = harness.addToBattlefieldAndReturn(player2, new SiegeWurm());

        advanceToUpkeep(player1);
        harness.activateAbility(player1, 1, null, null);
        harness.handlePermanentChosen(player1, wurm.getId());
        harness.handlePermanentChosen(player1, player1.getId());
        resolveAllTriggers();

        assertThat(gqs.isCreature(gd, titan)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFromSource(gd, titan, hawk)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFromSource(gd, recruit, hawk)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFromSource(gd, recruit, opposingWurm)).isFalse();
    }

    @Test
    @DisplayName("Shares protection from colorless")
    void sharesProtectionFromColorless() {
        harness.addToBattlefield(player1, new ConcertedEffort());
        addCreatureReady(player1, new GiverOfRunes());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent recruit = harness.addToBattlefieldAndReturn(player1, new BorosRecruit());
        Permanent memnite = harness.addToBattlefieldAndReturn(player2, new Memnite());

        gd.turnNumber = 2;
        advanceToUpkeep(player1);
        harness.activateAbility(player1, 1, null, bears.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "COLORLESS");
        resolveAllTriggers();

        assertThat(gqs.protectionRules().hasProtectionFromSource(gd, bears, memnite)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFromSource(gd, recruit, memnite)).isTrue();
    }

    @Test
    @DisplayName("Shares protection from a player")
    void sharesProtectionFromPlayer() {
        harness.setHand(player1, List.of(new TrueNameNemesis()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());

        harness.addToBattlefield(player1, new ConcertedEffort());
        Permanent recruit = harness.addToBattlefieldAndReturn(player1, new BorosRecruit());
        Permanent opponentBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent ownBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        resolveUpkeepTrigger(player1);

        assertThat(gqs.protectionRules().hasProtectionFromSource(gd, recruit, opponentBears)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFromSource(gd, recruit, ownBears)).isFalse();
    }

    @Test
    @DisplayName("Shares protection from matching permanents (legendary creatures)")
    void sharesProtectionFromLegendaryCreatures() {
        harness.addToBattlefield(player1, new ConcertedEffort());
        harness.addToBattlefield(player1, new TsaboTavoc());
        Permanent recruit = harness.addToBattlefieldAndReturn(player1, new BorosRecruit());
        Permanent isamaru = harness.addToBattlefieldAndReturn(player2, new IsamaruHoundOfKonda());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        resolveUpkeepTrigger(player1);

        assertThat(gqs.protectionRules().hasProtectionFromSource(gd, recruit, isamaru)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFromSource(gd, recruit, bears)).isFalse();
    }

    @Test
    @DisplayName("Shares Harbinger of Spring's protection from non-Spirit creatures")
    void sharesProtectionFromNonSpiritCreatures() {
        harness.addToBattlefield(player1, new ConcertedEffort());
        harness.addToBattlefield(player1, new HarbingerOfSpring());
        Permanent recruit = harness.addToBattlefieldAndReturn(player1, new BorosRecruit());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent kami = harness.addToBattlefieldAndReturn(player2, new KamiOfFalseHope());

        resolveUpkeepTrigger(player1);

        assertThat(gqs.protectionRules().hasProtectionFromSource(gd, recruit, bears)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFromSource(gd, recruit, kami)).isFalse();
    }

    @Test
    @DisplayName("Shares protection from each mana value of the chosen quality as that quality")
    void sharesProtectionFromChosenParity() {
        harness.castFromHand(player1, new LavabrinkVenturer(), "{2}{W}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "ODD");
        harness.addToBattlefield(player1, new ConcertedEffort());
        Permanent recruit = harness.addToBattlefieldAndReturn(player1, new BorosRecruit());
        Permanent elves = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        resolveUpkeepTrigger(player1);

        assertThat(gqs.protectionRules().hasProtectionFromSource(gd, recruit, elves)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFromSource(gd, recruit, bears)).isFalse();
    }

    @Test
    @DisplayName("Shares protection from each mana value other than the chosen number as those mana values")
    void sharesProtectionFromAllOtherManaValues() {
        harness.addToBattlefield(player1, new ConcertedEffort());
        Permanent haktos = harness.addToBattlefieldAndReturn(player1, new HaktosTheUnscarred());
        haktos.setChosenNumber(2);
        Permanent recruit = harness.addToBattlefieldAndReturn(player1, new BorosRecruit());
        recruit.setChosenNumber(3);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent ogre = harness.addToBattlefieldAndReturn(player2, new GrayOgre());

        resolveUpkeepTrigger(player1);

        assertThat(gqs.protectionRules().hasProtectionFromSource(gd, recruit, bears)).isFalse();
        assertThat(gqs.protectionRules().hasProtectionFromSource(gd, recruit, ogre)).isTrue();
    }

    @Test
    @DisplayName("Shares the colors among permanents you control that Kannushi has protection from")
    void sharesKannushiColors() {
        harness.addToBattlefield(player1, new ConcertedEffort());
        harness.addToBattlefield(player1, new EmptyShrineKannushi());
        harness.addToBattlefield(player1, new GrizzlyBears());
        Permanent memnite = harness.addToBattlefieldAndReturn(player1, new Memnite());

        resolveUpkeepTrigger(player1);

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, memnite, CardColor.GREEN)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, memnite, CardColor.WHITE)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, memnite, CardColor.BLUE)).isFalse();
    }

    @Test
    @DisplayName("Shares protection from the color chosen for Voice of All")
    void sharesChosenColor() {
        harness.addToBattlefield(player1, new ConcertedEffort());
        Permanent voice = harness.addToBattlefieldAndReturn(player1, new VoiceOfAll());
        voice.setChosenColor(CardColor.BLUE);
        Permanent memnite = harness.addToBattlefieldAndReturn(player1, new Memnite());

        resolveUpkeepTrigger(player1);

        assertThat(gqs.protectionRules().hasProtectionFrom(gd, memnite, CardColor.BLUE)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, memnite, CardColor.RED)).isFalse();
    }
}
