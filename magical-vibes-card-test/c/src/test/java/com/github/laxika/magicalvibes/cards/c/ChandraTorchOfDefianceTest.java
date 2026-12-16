package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.m.MorbidPlunder;
import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.b.BurstLightning;
import com.github.laxika.magicalvibes.cards.f.FieryIntervention;
import com.github.laxika.magicalvibes.cards.m.Millstone;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.d.DeathsDuet;
import com.github.laxika.magicalvibes.cards.g.GladecoverScout;
import com.github.laxika.magicalvibes.cards.g.GorillaWarCry;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HalvarGodOfBattle;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.p.PaladinEnVec;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import com.github.laxika.magicalvibes.cards.t.TeferiTimeRaveler;
import com.github.laxika.magicalvibes.cards.z.ZanarkandAncientMetropolis;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ChandraTorchOfDefiance.class, GorillaWarCry.class, GrizzlyBears.class, Plains.class, Shock.class, PaladinEnVec.class,
        GladecoverScout.class})
class ChandraTorchOfDefianceTest extends BaseCardTest {

    @Test
    @DisplayName("First +1 deals 2 damage when the exiled card is a land")
    void firstPlusOneDealsDamageForLand() {
        Permanent chandra = addReadyChandra(player1, 4);
        Card land = new Plains();
        gd.playerDecks.get(player1.getId()).addFirst(land);

        int lifeBefore = gd.playerLifeTotals.get(player2.getId());
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(land);
    }

    @Test
    @DisplayName("First +1 casts a nonland exiled card for its normal cost")
    void firstPlusOneCastsExiledCard() {
        Permanent chandra = addReadyChandra(player1, 4);
        Card shock = new Shock();
        gd.playerDecks.get(player1.getId()).addFirst(shock);
        harness.addMana(player1, ManaColor.RED, 1);

        int lifeBefore = gd.playerLifeTotals.get(player2.getId());
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(shock);
    }

    @Test
    @DisplayName("First +1's cast doesn't offer an opponent's hexproof creature as the exiled spell's target")
    void firstPlusOneCastDoesNotOfferHexproofCreature() {
        addReadyChandra(player1, 4);
        Permanent scout = harness.addToBattlefieldAndReturn(player2, new GladecoverScout());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        gd.playerDecks.get(player1.getId()).addFirst(new Shock());
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validIds()).contains(bears.getId(), player2.getId()).doesNotContain(scout.getId());
    }

    @Test
    @DisplayName("First +1 keeps an uncastable nonland card in exile and deals damage")
    void firstPlusOneKeepsUncastableCardExiled() {
        Permanent chandra = addReadyChandra(player1, 4);
        Card creature = new GrizzlyBears();
        gd.playerDecks.get(player1.getId()).addFirst(creature);

        int lifeBefore = gd.playerLifeTotals.get(player2.getId());
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(creature);
    }

    @Test
    @DisplayName("First +1 can't cast an exiled spell outside its own cast-only-during window and deals damage")
    void firstPlusOneHonoursExiledSpellsTimingRestriction() {
        addReadyChandra(player1, 4);
        Card warCry = new GorillaWarCry();
        harness.setLibrary(player1, List.of(warCry));
        harness.addMana(player1, ManaColor.RED, 2);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(warCry);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(2);
    }

    @Test
    @DisplayName("Second +1 adds two red mana")
    void secondPlusOneAddsTwoRedMana() {
        Permanent chandra = addReadyChandra(player1, 4);
        int manaBefore = gd.playerManaPools.get(player1.getId()).get(ManaColor.RED);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(manaBefore + 2);
    }

    @Test
    @DisplayName("Minus three deals four damage to a target creature")
    void minusThreeDamagesCreature() {
        Permanent chandra = addReadyChandra(player1, 4);
        Permanent bear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.activateAbility(player1, 0, 2, null, bear.getId());
        harness.passBothPriorities();

        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
        assertThat(bear.getMarkedDamage()).isEqualTo(4);
    }

    @Test
    @DisplayName("Minus seven creates an emblem that deals five damage on a spell cast")
    void minusSevenCreatesSpellCastDamageEmblem() {
        addReadyChandra(player1, 7);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.activateAbility(player1, 0, 3, null, null);
        harness.passBothPriorities();
        assertThat(gd.emblems).hasSize(1);

        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 7);
    }

    @Test
    @DisplayName("First +1 still deals damage with an empty library")
    void firstPlusOneDealsDamageWithEmptyLibrary() {
        addReadyChandra(player1, 4);
        harness.setLibrary(player1, List.of());
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
    }

    @Test
    @DisplayName("Declining an affordable exiled spell deals damage without spending mana")
    void firstPlusOneDeclinesAffordableSpell() {
        addReadyChandra(player1, 4);
        Card shock = new Shock();
        harness.setLibrary(player1, List.of(shock));
        harness.addMana(player1, ManaColor.RED, 1);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());
        int manaBefore = gd.playerManaPools.get(player1.getId()).get(ManaColor.RED);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(manaBefore);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(shock);
    }

    @Test
    @DisplayName("First +1 casts a creature during resolution and does not deal damage")
    void firstPlusOneCastsCreatureDuringResolution() {
        addReadyChandra(player1, 4);
        Card creature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(creature));
        harness.addMana(player1, ManaColor.GREEN, 2);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(creature);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
    }

    @Test
    @CardUsed({BonecrusherGiant.class})
    @DisplayName("First +1 lets an exiled creature card with an Adventure be cast as its Adventure, chosen by the caster")
    void firstPlusOneCastsAdventureOfChosenFace() {
        addReadyChandra(player1, 4);
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        Card giant = new BonecrusherGiant();
        harness.setLibrary(player1, List.of(giant));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.ColorChoice faces = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(faces).isNotNull();
        assertThat(faces.options()).containsExactly("Cast Bonecrusher Giant", "Cast Stomp");
        harness.handleListChoice(player1, "Cast Stomp");
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();

        assertThat(findPermanents(player2, "Grizzly Bears")).isEmpty();
        assertThat(findPermanents(player1, "Bonecrusher Giant")).isEmpty();
        assertThat(gd.findExiledCard(giant.getId())).isNotNull();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @CardUsed({HalvarGodOfBattle.class})
    @DisplayName("First +1 lets an exiled modal double-faced card be cast as its back face, chosen by the caster")
    void firstPlusOneCastsModalDoubleFacedBackFace() {
        addReadyChandra(player1, 4);
        Card halvar = new HalvarGodOfBattle();
        harness.setLibrary(player1, List.of(halvar));
        harness.addMana(player1, ManaColor.WHITE, 2);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(harness.optionLabels(player1))
                .containsExactly("Cast Halvar, God of Battle", "Cast Sword of the Realms");
        harness.handleListChoice(player1, "Cast Sword of the Realms");
        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getName()).isEqualTo("Sword of the Realms");
            assertThat(entry.getPhysicalCard()).isSameAs(halvar);
        });
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Sword of the Realms");
        harness.assertNotOnBattlefield(player1, "Halvar, God of Battle");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @CardUsed({ZanarkandAncientMetropolis.class})
    @DisplayName("First +1 casts an exiled land's Adventure for its mana cost and does not deal damage")
    void firstPlusOneCastsLandsAdventure() {
        addReadyChandra(player1, 4);
        Card zanarkand = new ZanarkandAncientMetropolis();
        harness.setLibrary(player1, List.of(zanarkand));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Hero")).hasSize(1);
        assertThat(findPermanents(player1, "Zanarkand, Ancient Metropolis")).isEmpty();
        assertThat(gd.findExiledCard(zanarkand.getId())).isNotNull();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @DisplayName("Mana-producing +1 uses the stack and cannot be activated twice in a turn")
    void secondPlusOneUsesStackAndLoyaltyLimit() {
        addReadyChandra(player1, 4);
        int manaBefore = gd.playerManaPools.get(player1.getId()).get(ManaColor.RED);

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(manaBefore);
        harness.passBothPriorities();
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Minus three cannot target a player")
    void minusThreeRejectsPlayerTarget() {
        Permanent chandra = addReadyChandra(player1, 4);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 2, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
    }

    @Test
    @DisplayName("Emblem damage is colorless and kills a creature with protection from red")
    void emblemDamageIgnoresProtectionFromRed() {
        addReadyChandra(player1, 7);
        Permanent paladin = harness.addToBattlefieldAndReturn(player2, new PaladinEnVec());
        harness.activateAbility(player1, 0, 3, null, null);
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.handlePermanentChosen(player1, paladin.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Paladin en-Vec");
        harness.assertInGraveyard(player2, "Paladin en-Vec");
    }

    @Test
    @DisplayName("Opponent spells do not trigger the emblem")
    void emblemDoesNotTriggerForOpponentSpell() {
        addReadyChandra(player1, 7);
        harness.activateAbility(player1, 0, 3, null, null);
        harness.passBothPriorities();
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore - 2);
    }

    @Test
    @CardUsed({MorbidPlunder.class, LlanowarElves.class})
    @DisplayName("First +1 casts an exiled multi graveyard-target spell, asking for its graveyard targets as it is cast")
    void firstPlusOneCastsGraveyardTargetSpellWithItsTargets() {
        addReadyChandra(player1, 4);
        Card bears = new GrizzlyBears();
        Card elves = new LlanowarElves();
        Card plunder = new MorbidPlunder();
        harness.setLibrary(player1, List.of(plunder));
        harness.setGraveyard(player1, List.of(bears, elves));
        harness.addMana(player1, ManaColor.BLACK, 3);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.maxCount()).isEqualTo(2);
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(bears.getId(), elves.getId());
        // Its targets are chosen before its mana cost is paid (CR 601.2c, 601.2h).
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(3);

        harness.handleMultipleCardsChosen(player1, List.of(bears.getId(), elves.getId()));
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Morbid Plunder"));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(bears, elves);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(plunder);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @CardUsed({MorbidPlunder.class})
    @DisplayName("First +1 casts an exiled \"up to\" graveyard-target spell with no target chosen, and deals no damage")
    void firstPlusOneCastsGraveyardTargetSpellWithNoTargetChosen() {
        Permanent chandra = addReadyChandra(player1, 4);
        Card bears = new GrizzlyBears();
        Card plunder = new MorbidPlunder();
        harness.setLibrary(player1, List.of(plunder));
        harness.setGraveyard(player1, List.of(bears));
        harness.addMana(player1, ManaColor.BLACK, 3);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(plunder.getId()));
        assertThat(gd.findExiledCard(plunder.getId())).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore);
        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyInAnyOrder(bears, plunder);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(bears);
    }

    @Test
    @CardUsed({MorbidPlunder.class})
    @DisplayName("First +1's exiled graveyard-target spell whose cost can't be paid once its targets are chosen isn't cast, and deals 2 damage")
    void firstPlusOneDealsDamageWhenGraveyardTargetSpellCannotBePaid() {
        addReadyChandra(player1, 4);
        Card bears = new GrizzlyBears();
        Card plunder = new MorbidPlunder();
        harness.setLibrary(player1, List.of(plunder));
        harness.setGraveyard(player1, List.of(bears));
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));

        assertThat(gd.stack).isEmpty();
        assertThat(gd.findExiledCard(plunder.getId())).isNotNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(bears);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @CardUsed({DeathsDuet.class})
    @DisplayName("First +1 can't cast an exiled spell needing more graveyard targets than there are: nothing is paid and it deals 2 damage")
    void firstPlusOneCannotCastSpellWithTooFewGraveyardTargets() {
        addReadyChandra(player1, 4);
        Card bears = new GrizzlyBears();
        Card duet = new DeathsDuet();
        harness.setLibrary(player1, List.of(duet));
        harness.setGraveyard(player1, List.of(bears));
        harness.addMana(player1, ManaColor.BLACK, 3);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.findExiledCard(duet.getId())).isNotNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(bears);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(3);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
    }

    @Test
    @CardUsed({FieryIntervention.class, Millstone.class})
    @DisplayName("First +1 casts an exiled modal spell with the mode its caster chooses")
    void firstPlusOneCastsModalSpellWithChosenMode() {
        addReadyChandra(player1, 4);
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        Permanent millstone = harness.addToBattlefieldAndReturn(player2, new Millstone());
        harness.setLibrary(player1, List.of(new FieryIntervention()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(harness.optionLabels(player1)).containsExactly(
                "Fiery Intervention deals 5 damage to target creature", "Destroy target artifact");
        harness.handleListChoice(player1, "Destroy target artifact");
        PendingInteraction.PermanentChoice targets =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(targets.validIds()).contains(millstone.getId()).doesNotContain(bears.getId());
        harness.handlePermanentChosen(player1, millstone.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Millstone");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @CardUsed({FieryIntervention.class})
    @DisplayName("First +1 doesn't ask for the mode of an exiled modal spell when only one mode has a legal target")
    void firstPlusOneTakesTheOnlyModeWithALegalTarget() {
        addReadyChandra(player1, 4);
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new FieryIntervention()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @CardUsed({BurstLightning.class})
    @DisplayName("First +1 offers an exiled spell's kicker when its caster can pay it, and casts the spell kicked")
    void firstPlusOneCastsExiledSpellKicked() {
        addReadyChandra(player1, 4);
        harness.setLibrary(player1, List.of(new BurstLightning()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(harness.optionLabels(player1))
                .containsExactly("Pay the kicker cost ({4})", "Don't pay the kicker cost");
        harness.handleListChoice(player1, "Pay the kicker cost ({4})");
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 4);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @CardUsed({BurstLightning.class})
    @DisplayName("First +1 casts an exiled spell unkicked without asking when its caster can't pay the kicker")
    void firstPlusOneDoesNotOfferAnUnpayableKicker() {
        addReadyChandra(player1, 4);
        harness.setLibrary(player1, List.of(new BurstLightning()));
        harness.addMana(player1, ManaColor.RED, 1);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
    }

    @Test
    @CardUsed({Blaze.class})
    @DisplayName("First +1 asks the X of an exiled X spell, up to what its caster's mana can pay, and casts it with that X")
    void firstPlusOneCastsExiledXSpellWithChosenX() {
        addReadyChandra(player1, 4);
        harness.setLibrary(player1, List.of(new Blaze()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.XValueChoice x = gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class);
        assertThat(x.maxValue()).isEqualTo(3);
        harness.handleXValueChosen(player1, 3);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 3);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @CardUsed({Mountain.class})
    @DisplayName("First +1 lets its caster tap mana for the exiled spell when the mana they have can't pay for it")
    void firstPlusOneLetsCasterTapManaToPay() {
        addReadyChandra(player1, 4);
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Card shock = new Shock();
        harness.setLibrary(player1, List.of(shock));
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());

        assertThat(harness.optionLabels(player1)).containsExactly("Pay", "Don't cast it");
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(mountain));
        harness.handleListChoice(player1, "Pay");
        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(shock));
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
        assertThat(gd.findExiledCard(shock.getId())).isNull();
        assertThat(mountain.isTapped()).isTrue();
    }

    @Test
    @CardUsed({Mountain.class})
    @DisplayName("First +1's exiled spell not paid for at the payment step isn't cast, stays exiled and deals 2 damage")
    void firstPlusOneDealsDamageWhenPaymentDeclined() {
        addReadyChandra(player1, 4);
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Card shock = new Shock();
        harness.setLibrary(player1, List.of(shock));
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handleListChoice(player1, "Don't cast it");

        assertThat(gd.stack).isEmpty();
        assertThat(gd.findExiledCard(shock.getId())).isNotNull();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
        assertThat(mountain.isTapped()).isFalse();
    }

    private Permanent addReadyChandra(Player player, int loyalty) {
        Permanent permanent = harness.addToBattlefieldAndReturn(player, new ChandraTorchOfDefiance());
        permanent.setCounterCount(CounterType.LOYALTY, loyalty);
        permanent.setSummoningSick(false);
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return permanent;
    }

    @Test
    @CardUsed({TeferiTimeRaveler.class})
    @DisplayName("Under an opponent's Teferi, Time Raveler the first +1 can't cast the exiled card and deals damage")
    void opponentsTeferiStopsTheFirstPlusOneCast() {
        addReadyChandra(player1, 4);
        harness.addToBattlefieldAndReturn(player2, new TeferiTimeRaveler()).setCounterCount(CounterType.LOYALTY, 4);
        Card creature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(creature));
        harness.addMana(player1, ManaColor.GREEN, 2);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(creature);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(2);
    }
}
