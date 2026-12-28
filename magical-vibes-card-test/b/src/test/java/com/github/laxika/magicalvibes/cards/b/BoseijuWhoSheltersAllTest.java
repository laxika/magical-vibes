package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.c.Contamination;
import com.github.laxika.magicalvibes.cards.c.CounselOfTheSoratami;
import com.github.laxika.magicalvibes.cards.c.Counterspell;
import com.github.laxika.magicalvibes.cards.d.DrippingTongueZubera;
import com.github.laxika.magicalvibes.cards.e.ElectrosBolt;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HarvestMage;
import com.github.laxika.magicalvibes.cards.m.ManaReflection;
import com.github.laxika.magicalvibes.cards.m.Mossdog;
import com.github.laxika.magicalvibes.cards.r.RadicalIdea;
import com.github.laxika.magicalvibes.cards.t.TheirNumberIsLegion;
import com.github.laxika.magicalvibes.cards.t.ThinkTwice;
import com.github.laxika.magicalvibes.cards.t.Thoughtbind;
import com.github.laxika.magicalvibes.cards.u.Unsubstantiate;
import com.github.laxika.magicalvibes.cards.y.YamabushisFlame;
import com.github.laxika.magicalvibes.cards.y.YawgmothsWill;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaRider;
import com.github.laxika.magicalvibes.model.ManaUnit;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LibraryHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.ManaPools;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BoseijuWhoSheltersAll.class, CounselOfTheSoratami.class, DrippingTongueZubera.class,
        Thoughtbind.class, YamabushisFlame.class, ManaReflection.class, Contamination.class,
        HarvestMage.class, Mossdog.class, Unsubstantiate.class})
class BoseijuWhoSheltersAllTest extends BaseCardTest {

    private void addBoseiju(int count) {
        for (int i = 0; i < count; i++) {
            harness.addToBattlefield(player1, new BoseijuWhoSheltersAll());
        }
    }

    @Test
    @DisplayName("Boseiju enters the battlefield tapped")
    void entersTapped() {
        harness.setHand(player1, List.of(new BoseijuWhoSheltersAll()));

        harness.playLand(player1, 0);

        assertThat(findPermanent(player1, "Boseiju, Who Shelters All").isTapped()).isTrue();
    }

    @Test
    @DisplayName("Activating taps Boseiju, pays 2 life and adds {C}")
    void activatingAddsColorlessAndPaysLife() {
        addBoseiju(1);
        harness.setLife(player1, 20);

        harness.activateAbility(player1, 0, null, null);

        Permanent boseiju = findPermanent(player1, "Boseiju, Who Shelters All");
        assertThat(boseiju.isTapped()).isTrue();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
        assertThat(gd.stack).isEmpty();

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.get(ManaColor.COLORLESS)).isEqualTo(1);
        assertThat(ManaPools.riderManaTotal(pool, new ManaRider.CantBeCountered(true))).isEqualTo(1);
    }

    @Test
    @DisplayName("A sorcery paid for with Boseiju's mana can't be countered")
    void sorceryPaidWithBoseijuManaCannotBeCountered() {
        addBoseiju(1);
        harness.activateAbility(player1, 0, null, null);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.setLibrary(player1, List.of(new DrippingTongueZubera(), new DrippingTongueZubera()));
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setHand(player1, List.of(counsel));

        harness.setHand(player2, List.of(new Thoughtbind()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.forceActivePlayer(player1);
        harness.castSorcery(player1, 0, 0);

        harness.ensurePriority(player2);
        harness.castInstant(player2, 0, counsel.getId());

        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Thoughtbind");
        harness.assertInGraveyard(player1, "Counsel of the Soratami");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The same sorcery paid for with ordinary mana is countered")
    void sorceryPaidWithOrdinaryManaIsCountered() {
        harness.setLibrary(player1, List.of(new DrippingTongueZubera(), new DrippingTongueZubera()));
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();

        harness.setHand(player2, List.of(new Thoughtbind()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.forceActivePlayer(player1);
        harness.castFromHand(player1, counsel, "{2}{U}");

        harness.ensurePriority(player2);
        harness.castInstant(player2, 0, counsel.getId());

        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Counsel of the Soratami");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An instant paid for with Boseiju's mana can't be countered")
    void instantPaidWithBoseijuManaCannotBeCountered() {
        addBoseiju(1);
        harness.activateAbility(player1, 0, null, null);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setLife(player2, 20);

        YamabushisFlame flame = new YamabushisFlame();
        harness.setHand(player1, List.of(flame));

        harness.setHand(player2, List.of(new Thoughtbind()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.forceActivePlayer(player1);
        harness.castInstant(player1, 0, player2.getId());

        harness.ensurePriority(player2);
        harness.castInstant(player2, 0, flame.getId());

        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
        harness.assertInGraveyard(player2, "Thoughtbind");
        harness.assertInGraveyard(player1, "Yamabushi's Flame");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Boseiju's mana spent on a creature spell leaves that spell counterable")
    void creatureSpellPaidWithBoseijuManaIsStillCounterable() {
        addBoseiju(1);
        harness.activateAbility(player1, 0, null, null);
        harness.addMana(player1, ManaColor.GREEN, 1);

        DrippingTongueZubera zubera = new DrippingTongueZubera();
        harness.setHand(player1, List.of(zubera));

        harness.setHand(player2, List.of(new Thoughtbind()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.forceActivePlayer(player1);
        harness.castCreature(player1, 0);

        harness.ensurePriority(player2);
        harness.castInstant(player2, 0, zubera.getId());

        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Thoughtbind");
        harness.assertInGraveyard(player1, "Dripping-Tongue Zubera");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Boseiju cannot activate when its controller has less than two life")
    void cannotPayLifeCostWithOneLife() {
        addBoseiju(1);
        harness.setLife(player1, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertLife(player1, 1);
        assertThat(findPermanent(player1, "Boseiju, Who Shelters All").isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A tapped Boseiju cannot activate again")
    void cannotActivateTwiceWithoutUntapping() {
        addBoseiju(1);
        harness.setLife(player1, 20);
        harness.activateAbility(player1, 0, null, null);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertLife(player1, 18);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Boseiju mana spent on a creature does not protect a later sorcery")
    void protectionDoesNotCarryOverAfterManaIsSpent() {
        addBoseiju(1);
        harness.activateAbility(player1, 0, null, null);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.setHand(player1, List.of(new DrippingTongueZubera()));
        harness.forceActivePlayer(player1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.setLibrary(player1, List.of(new DrippingTongueZubera(), new DrippingTongueZubera()));
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.castFromHand(player1, counsel, "{2}{U}");
        harness.setHand(player2, List.of(new Thoughtbind()));
        harness.addMana(player2, ManaColor.BLUE, 3);
        harness.ensurePriority(player2);
        harness.castInstant(player2, 0, counsel.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Counsel of the Soratami");
        harness.assertInGraveyard(player2, "Thoughtbind");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed({BoseijuWhoSheltersAll.class, ManaReflection.class})
    @DisplayName("Mana Reflection doubles Boseiju mana and preserves its rider")
    void manaReflectionDoublesManaWithItsRider() {
        addBoseiju(1);
        harness.addToBattlefield(player1, new ManaReflection());
        harness.setLife(player1, 20);

        harness.activateAbility(player1, 0, null, null);

        harness.assertLife(player1, 18);
        assertThat(findPermanent(player1, "Boseiju, Who Shelters All").isTapped()).isTrue();
        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.get(ManaColor.COLORLESS)).isEqualTo(2);
        assertThat(ManaPools.riderManaTotal(pool, new ManaRider.CantBeCountered(true))).isEqualTo(2);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Under Contamination Boseiju's mana becomes {B} and a sorcery paid with it still can't be countered")
    void riderSurvivesALandManaTypeReplacement() {
        addBoseiju(1);
        harness.addToBattlefield(player1, new Contamination());

        harness.activateAbility(player1, 0, null, null);

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(pool.get(ManaColor.COLORLESS)).isZero();
        assertThat(ManaPools.riderManaTotal(pool, new ManaRider.CantBeCountered(true))).isEqualTo(1);

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.setLibrary(player1, List.of(new DrippingTongueZubera(), new DrippingTongueZubera()));
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setHand(player1, List.of(counsel));
        harness.setHand(player2, List.of(new Thoughtbind()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.forceActivePlayer(player1);
        harness.castSorcery(player1, 0, 0);
        harness.ensurePriority(player2);
        harness.castInstant(player2, 0, counsel.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Thoughtbind");
        harness.assertInGraveyard(player1, "Counsel of the Soratami");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Under Contamination only the {B} Boseiju makes carries its rider, not {B} already in the pool")
    void replacedManaRiderLeavesManaAlreadyInThePoolAlone() {
        addBoseiju(1);
        harness.addToBattlefield(player1, new Contamination());
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.activateAbility(player1, 0, null, null);

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.get(ManaColor.BLACK)).isEqualTo(3);
        assertThat(ManaPools.riderMana(pool, new ManaRider.CantBeCountered(true), ManaColor.BLACK)).isEqualTo(1);
        assertThat(pool.getUnits()).containsEntry(ManaUnit.plain(ManaColor.BLACK), 2);
    }

    @Test
    @DisplayName("Under Harvest Mage only the mana of the chosen color Boseiju makes carries its rider")
    void chosenColorRiderLeavesManaAlreadyInThePoolAlone() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        addBoseiju(1);
        Permanent mage = harness.addToBattlefieldAndReturn(player1, new HarvestMage());
        mage.setSummoningSick(false);
        harness.setHand(player1, List.of(new Mossdog()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.activateAbility(player1, 1, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.handleListChoice(player1, "BLUE");

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.get(ManaColor.BLUE)).isEqualTo(3);
        assertThat(ManaPools.riderMana(pool, new ManaRider.CantBeCountered(true), ManaColor.BLUE)).isEqualTo(1);
        assertThat(pool.getUnits()).containsEntry(ManaUnit.plain(ManaColor.BLUE), 2);
    }

    @Test
    @DisplayName("Under Harvest Mage Boseiju's mana becomes the chosen color and keeps its can't-be-countered rider")
    void riderSurvivesAReplacementThatAsksForTheColor() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        addBoseiju(1);
        Permanent mage = harness.addToBattlefieldAndReturn(player1, new HarvestMage());
        mage.setSummoningSick(false);
        harness.setHand(player1, List.of(new Mossdog()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.activateAbility(player1, 1, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        harness.activateAbility(player1, 0, null, null);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNotNull();
        harness.handleListChoice(player1, "BLUE");

        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(pool.get(ManaColor.COLORLESS)).isZero();
        assertThat(ManaPools.riderManaTotal(pool, new ManaRider.CantBeCountered(true))).isEqualTo(1);
    }

    @Test
    @CardUsed({ThinkTwice.class, GrizzlyBears.class})
    @DisplayName("A flashback spell paid for with Boseiju's mana can't be countered")
    void flashbackPaidWithBoseijuManaCannotBeCountered() {
        addBoseiju(1);
        harness.activateAbility(player1, 0, null, null);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        ThinkTwice thinkTwice = new ThinkTwice();
        harness.setGraveyard(player1, List.of(thinkTwice));
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setHand(player2, List.of(new Thoughtbind()));
        harness.addMana(player2, ManaColor.BLUE, 3);
        harness.forceActivePlayer(player1);

        harness.castFlashback(player1, 0);
        harness.ensurePriority(player2);
        harness.castInstant(player2, 0, thinkTwice.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Thoughtbind");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @CardUsed({RadicalIdea.class, GrizzlyBears.class})
    @DisplayName("A jump-start spell paid for with Boseiju's mana can't be countered")
    void jumpStartPaidWithBoseijuManaCannotBeCountered() {
        addBoseiju(1);
        harness.activateAbility(player1, 0, null, null);
        harness.addMana(player1, ManaColor.BLUE, 1);
        RadicalIdea radicalIdea = new RadicalIdea();
        harness.setGraveyard(player1, List.of(radicalIdea));
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setHand(player2, List.of(new Thoughtbind()));
        harness.addMana(player2, ManaColor.BLUE, 3);
        harness.forceActivePlayer(player1);

        harness.castJumpStart(player1, 0, 0);
        harness.ensurePriority(player2);
        harness.castInstant(player2, 0, radicalIdea.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Thoughtbind");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(radicalIdea);
    }

    @Test
    @CardUsed({ElectrosBolt.class, Counterspell.class, GrizzlyBears.class})
    @DisplayName("A mayhem spell paid for with Boseiju's mana can't be countered")
    void mayhemPaidWithBoseijuManaCannotBeCountered() {
        addBoseiju(1);
        harness.activateAbility(player1, 0, null, null);
        harness.addMana(player1, ManaColor.RED, 1);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        ElectrosBolt bolt = new ElectrosBolt();
        harness.setGraveyard(player1, List.of(bolt));
        LibraryHistoryFixtures.discardedCard(gd, player1.getId(), bolt);
        harness.setHand(player2, List.of(new Counterspell()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castFromGraveyardTargeting(player1, 0, bears.getId());
        harness.ensurePriority(player2);
        harness.castInstant(player2, 0, bolt.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Counterspell");
    }

    @Test
    @CardUsed({TheirNumberIsLegion.class, Counterspell.class})
    @DisplayName("A sorcery cast from the graveyard through its own permission, paid for with Boseiju's mana, can't be countered")
    void graveyardCastSorceryPaidWithBoseijuManaCannotBeCountered() {
        addBoseiju(1);
        harness.activateAbility(player1, 0, null, null);
        harness.addMana(player1, ManaColor.BLACK, 4);
        TheirNumberIsLegion legion = new TheirNumberIsLegion();
        harness.setGraveyard(player1, List.of(legion));
        harness.setHand(player2, List.of(new Counterspell()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).xValue(1).build());
        harness.ensurePriority(player2);
        harness.castInstant(player2, 0, legion.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player2, "Counterspell");
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getName().equals("Necron Warrior"));
    }

    @Test
    @CardUsed({YawgmothsWill.class, CounselOfTheSoratami.class, DrippingTongueZubera.class, Counterspell.class})
    @DisplayName("A sorcery cast from the graveyard through Yawgmoth's Will, paid for with Boseiju's mana, can't be countered")
    void playPermissionCastPaidWithBoseijuManaCannotBeCountered() {
        addBoseiju(1);
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setGraveyard(player1, List.of(counsel));
        harness.setHand(player1, List.of(new YawgmothsWill()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.activateAbility(player1, 0, null, null);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.setLibrary(player1, List.of(new DrippingTongueZubera(), new DrippingTongueZubera()));
        harness.setHand(player2, List.of(new Counterspell()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        gs.playFlashbackSpell(gd, player1, CastRequest.forCard(counsel.getId()).build());
        harness.ensurePriority(player2);
        harness.castInstant(player2, 0, counsel.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Counterspell");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A sorcery returned to hand and cast again with other mana can be countered (CR 400.7)")
    void sorceryCastAgainWithOtherManaCanBeCountered() {
        addBoseiju(1);
        harness.activateAbility(player1, 0, null, null);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        harness.setHand(player1, List.of(counsel));
        harness.setHand(player2, List.of(new Unsubstantiate(), new Thoughtbind()));
        harness.addMana(player2, ManaColor.BLUE, 5);
        harness.forceActivePlayer(player1);
        harness.castSorcery(player1, 0, 0);
        assertThat(gqs.isUncounterable(gd, counsel)).isTrue();
        harness.ensurePriority(player2);
        harness.castAndResolveInstant(player2, 0, counsel.getId());
        assertThat(gd.playerHands.get(player1.getId())).contains(counsel);

        harness.ensurePriority(player1);
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.castSorcery(player1, 0, 0);
        assertThat(gqs.isUncounterable(gd, counsel)).isFalse();
        harness.ensurePriority(player2);
        harness.castAndResolveInstant(player2, 0, counsel.getId());

        harness.assertInGraveyard(player1, "Counsel of the Soratami");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }
}
