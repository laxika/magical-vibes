package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.t.TropicalIsland;
import com.github.laxika.magicalvibes.cards.m.ManaFlare;
import com.github.laxika.magicalvibes.cards.c.CrystalVein;
import com.github.laxika.magicalvibes.cards.d.DryadArbor;
import com.github.laxika.magicalvibes.cards.e.ElvishMystic;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.m.MagusOfTheCoffers;
import com.github.laxika.magicalvibes.cards.p.Piracy;
import com.github.laxika.magicalvibes.cards.r.RoamingThrone;
import com.github.laxika.magicalvibes.cards.t.TurnToFrog;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BadgermoleCub.class, CrystalVein.class, DryadArbor.class, ElvishMystic.class, Forest.class,
        MagusOfTheCoffers.class, Piracy.class, RoamingThrone.class, TurnToFrog.class, ManaFlare.class, TropicalIsland.class})
class BadgermoleCubTest extends BaseCardTest {

    @Test
    @DisplayName("Enters by earthbending a land you control")
    void earthbendsLandOnEntry() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        castBadgermoleCub(land.getId());

        assertThat(gqs.isLand(gd, land)).isTrue();
        assertThat(gqs.isCreature(gd, land)).isTrue();
        assertThat(gqs.getEffectivePower(gd, land)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, land)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, land, Keyword.HASTE)).isTrue();
        assertThat(land.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Adds an additional green mana when you tap a creature for mana")
    void creatureTapProducesAdditionalGreen() {
        harness.addToBattlefield(player1, new BadgermoleCub());
        Permanent mystic = harness.addToBattlefieldAndReturn(player1, new ElvishMystic());
        mystic.setSummoningSick(false);

        harness.tapPermanent(player1, 1);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(2);
    }

    @Test
    @DisplayName("Its triggered mana ability triggers an additional time under a Roaming Throne naming Badger (CR 605.4, 603.2d)")
    void roamingThroneMakesTheManaAbilityTriggerAnAdditionalTime() {
        Permanent throne = harness.addToBattlefieldAndReturn(player1, new RoamingThrone());
        throne.setChosenSubtype(CardSubtype.BADGER);
        harness.addToBattlefield(player1, new BadgermoleCub());
        Permanent mystic = harness.addToBattlefieldAndReturn(player1, new ElvishMystic());
        mystic.setSummoningSick(false);

        harness.tapPermanent(player1, 2);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(3);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot earthbend a land controlled by an opponent")
    void cannotTargetOpponentsLand() {
        Permanent ownLand = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent opponentLand = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.castFromHand(player1, new BadgermoleCub(), "{1}{G}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(ownLand.getId())
                .doesNotContain(opponentLand.getId());
    }

    @Test
    @DisplayName("An earthbended land can be tapped at once and adds an additional green mana without using the stack")
    void earthbendedLandProducesBonusManaImmediately() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        castBadgermoleCub(land.getId());

        harness.tapPermanent(player1, 0);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(2);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Tapping a land that isn't a creature adds no additional mana")
    void ordinaryLandDoesNotProduceBonusMana() {
        harness.addToBattlefield(player1, new BadgermoleCub());
        harness.addToBattlefield(player1, new Forest());

        harness.tapPermanent(player1, 1);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("An opponent tapping their creature for mana adds no additional mana for either player")
    void opponentsCreatureDoesNotProduceBonusMana() {
        harness.addToBattlefield(player1, new BadgermoleCub());
        Permanent mystic = harness.addToBattlefieldAndReturn(player2, new ElvishMystic());
        mystic.setSummoningSick(false);

        harness.tapPermanent(player2, 0);

        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
    }

    @Test
    @DisplayName("Each Badgermole Cub adds its own additional green mana")
    void multipleCubsEachProduceBonusMana() {
        harness.addToBattlefield(player1, new BadgermoleCub());
        harness.addToBattlefield(player1, new BadgermoleCub());
        Permanent mystic = harness.addToBattlefieldAndReturn(player1, new ElvishMystic());
        mystic.setSummoningSick(false);

        harness.tapPermanent(player1, 2);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(3);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An earthbended land that dies returns to the battlefield tapped as an ordinary land")
    void earthbendedLandReturnsTappedAfterDying() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        castBadgermoleCub(land.getId());

        harness.inMutationScope(() -> harness.getPermanentRemovalService().destroyPermanentToGraveyard(gd, land));
        harness.assertInGraveyard(player1, "Forest");
        harness.passBothPriorities();

        assertReturnedLand(land);
    }

    @Test
    @DisplayName("An earthbended land that is exiled returns to the battlefield tapped as an ordinary land")
    void earthbendedLandReturnsTappedAfterExile() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        castBadgermoleCub(land.getId());

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToExile(gd, land));
        harness.assertNotOnBattlefield(player1, "Forest");
        harness.passBothPriorities();

        assertReturnedLand(land);
    }

    @Test
    @DisplayName("A Badgermole Cub that lost its abilities adds no additional mana")
    void cubWithNoAbilitiesDoesNotProduceBonusMana() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        castBadgermoleCub(land.getId());
        Permanent cub = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard() instanceof BadgermoleCub).findFirst().orElseThrow();
        turnToFrog(cub.getId());

        harness.tapPermanent(player1, 0);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("An earthbended land that lost its abilities still returns when it dies")
    void earthbendReturnSurvivesLandLosingAbilities() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        castBadgermoleCub(land.getId());
        turnToFrog(land.getId());

        harness.inMutationScope(() -> harness.getPermanentRemovalService().destroyPermanentToGraveyard(gd, land));
        harness.passBothPriorities();

        assertReturnedLand(land);
    }

    @Test
    @DisplayName("Earthbending a land that is already earthbended adds another counter to a 0/0 land creature")
    void earthbendsTheSameLandTwice() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        castBadgermoleCub(land.getId());
        castBadgermoleCub(land.getId());

        assertThat(land.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, land)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, land)).isEqualTo(2);
    }

    @Test
    @DisplayName("Tapping and sacrificing an earthbended land for mana adds an additional green mana")
    void sacrificedEarthbendedLandProducesBonusMana() {
        Permanent vein = harness.addToBattlefieldAndReturn(player1, new CrystalVein());
        castBadgermoleCub(vein.getId());

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("A creature's mana ability that produces no mana adds no additional green mana")
    void creatureProducingNoManaAddsNoBonusMana() {
        harness.addToBattlefield(player1, new BadgermoleCub());
        addCreatureReady(player1, new MagusOfTheCoffers());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 1, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
    }

    @Test
    @DisplayName("Tapping an opponent's land creature for mana through Piracy adds an additional green mana")
    void opponentsLandCreatureTappedThroughPiracyProducesBonusMana() {
        harness.addToBattlefield(player1, new BadgermoleCub());
        Permanent arbor = addCreatureReady(player2, new DryadArbor());
        harness.castFromHand(player1, new Piracy(), "{U}{U}");
        harness.passBothPriorities();

        harness.tapForeignLandForMana(player1, arbor.getId());

        assertThat(arbor.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(2);
    }

    private void turnToFrog(UUID targetId) {
        harness.setHand(player1, List.of(new TurnToFrog()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, targetId);
    }

    private void assertReturnedLand(Permanent original) {
        Permanent returned = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().getId().equals(original.getCard().getId()))
                .findFirst().orElseThrow();
        assertThat(returned.getId()).isNotEqualTo(original.getId());
        assertThat(returned.isTapped()).isTrue();
        assertThat(gqs.isCreature(gd, returned)).isFalse();
        assertThat(returned.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.assertNotInGraveyard(player1, "Forest");
    }

    private void castBadgermoleCub(UUID targetId) {
        harness.castFromHand(player1, new BadgermoleCub(), "{1}{G}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, targetId);
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Its green mana isn't mana the land creature produced: Mana Flare adds only the land's type")
    void additionalManaIsNotProducedByTheTappedLand() {
        Permanent vein = harness.addToBattlefieldAndReturn(player1, new CrystalVein());
        castBadgermoleCub(vein.getId());
        harness.addToBattlefield(player1, new ManaFlare());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("A land creature tapped for mana of a chosen color adds the additional green mana once the color is chosen")
    void waitsForTheColorOfTheTappedCreaturesMana() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new TropicalIsland());
        castBadgermoleCub(land.getId());

        harness.tapPermanent(player1, 0);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        harness.handleListChoice(player1, "BLUE");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }
}
