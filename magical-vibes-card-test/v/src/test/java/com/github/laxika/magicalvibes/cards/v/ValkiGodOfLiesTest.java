package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.c.CemeteryProwler;
import com.github.laxika.magicalvibes.cards.c.CircuDimirLobotomist;
import com.github.laxika.magicalvibes.cards.d.DeathMaskDuplicant;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GelatinousCube;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MaskedVandal;
import com.github.laxika.magicalvibes.cards.k.KohTheFaceStealer;
import com.github.laxika.magicalvibes.cards.l.LumberingBattlement;
import com.github.laxika.magicalvibes.cards.m.MirrorGolem;
import com.github.laxika.magicalvibes.cards.p.ProdigalPyromancer;
import com.github.laxika.magicalvibes.cards.m.MyrWelder;
import com.github.laxika.magicalvibes.cards.r.RonaDiscipleOfGix;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.t.TibaltCosmicImpostor;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Emblem;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.event.GameEventEnvelope;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.ArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ValkiGodOfLies.class, TibaltCosmicImpostor.class, Forest.class, GrizzlyBears.class, MaskedVandal.class,
        MyrWelder.class, RonaDiscipleOfGix.class, DeathMaskDuplicant.class, SerraAngel.class,
        CircuDimirLobotomist.class, MirrorGolem.class, CemeteryProwler.class, KohTheFaceStealer.class,
        ProdigalPyromancer.class, LumberingBattlement.class, VeteranSurvivor.class, VoidMaw.class, GelatinousCube.class,
        VoltaicVisionary.class})
class ValkiGodOfLiesTest extends BaseCardTest {

    @Test
    @DisplayName("Enters, reveals the opponent's hand and exiles the chosen creature card until Valki leaves")
    void entersAndExilesAnOpponentCreatureUntilValkiLeaves() {
        GrizzlyBears creature = new GrizzlyBears();
        MaskedVandal otherCreature = new MaskedVandal();
        Forest nonCreature = new Forest();
        harness.setHand(player1, List.of(new ValkiGodOfLies()));
        harness.setHand(player2, List.of(creature, otherCreature, nonCreature));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));

        Permanent valki = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(gd.getCardsExiledByPermanent(valki.getId())).containsExactly(creature);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(otherCreature, nonCreature);

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, valki));

        assertThat(gd.playerHands.get(player2.getId())).containsExactly(otherCreature, nonCreature, creature);
        assertThat(gd.getCardsExiledByPermanent(valki.getId())).isEmpty();
    }

    @Test
    @DisplayName("Exiles nothing when the opponent revealed no creature card")
    void exilesNothingWithoutACreatureCard() {
        Forest nonCreature = new Forest();
        harness.setHand(player1, List.of(new ValkiGodOfLies()));
        harness.setHand(player2, List.of(nonCreature));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent valki = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(gd.getCardsExiledByPermanent(valki.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(nonCreature);
    }

    @Test
    @DisplayName("Becomes a copy of an exiled creature card with mana value X")
    void becomesACopyOfAQualifyingExiledCreature() {
        Permanent valki = harness.addToBattlefieldAndReturn(player1, new ValkiGodOfLies());
        GrizzlyBears exiledCreature = new GrizzlyBears();
        gd.addToExile(player2.getId(), exiledCreature, valki.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        int valkiIndex = gd.playerBattlefields.get(player1.getId()).indexOf(valki);
        harness.activateAbility(player1, valkiIndex, 0, 2, null);
        harness.passBothPriorities();

        assertThat(valki.getCard().getName()).isEqualTo(exiledCreature.getName());
        assertThat(gqs.getEffectivePower(gd, valki)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, valki)).isEqualTo(2);
    }

    @Test
    @DisplayName("As a copy of Myr Welder, borrows nothing from the card its own enter ability exiled")
    void copyOfMyrWelderBorrowsNothingFromValkisOwnExile() {
        MyrWelder welderCard = new MyrWelder();
        harness.setHand(player1, List.of(new ValkiGodOfLies()));
        harness.setHand(player2, List.of(welderCard));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        Permanent valki = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(gd.getCardsExiledByPermanent(valki.getId())).containsExactly(welderCard);

        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.activateAbility(player1, 0, 0, 3, null);
        harness.passBothPriorities();

        assertThat(valki.getCard().getName()).isEqualTo("Myr Welder");
        assertThat(gqs.computeStaticBonus(gd, valki).grantedActivatedAbilities()).isEmpty();
    }

    @Test
    @DisplayName("As a copy of Rona, can't cast the card Valki's own enter ability exiled")
    void copyOfRonaCantCastTheCardValkisOwnAbilityExiled() {
        RonaDiscipleOfGix ronaCard = new RonaDiscipleOfGix();
        Permanent valki = castValkiExilingTheOpponentsOnly(ronaCard);

        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.activateAbility(player1, 0, 0, 3, null);
        harness.passBothPriorities();
        assertThat(valki.getCard().getName()).isEqualTo("Rona, Disciple of Gix");

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        assertThatThrownBy(() -> harness.castFromExile(player1, ronaCard.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(ronaCard.getId())).isNotNull();
    }

    @Test
    @DisplayName("As a copy of Rona, can cast a card its copied Rona ability exiled")
    void copyOfRonaCastsTheCardItsCopiedAbilityExiled() {
        RonaDiscipleOfGix ronaCard = new RonaDiscipleOfGix();
        GrizzlyBears top = new GrizzlyBears();
        harness.setLibrary(player1, List.of(top));
        Permanent valki = castValkiExilingTheOpponentsOnly(ronaCard);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.activateAbility(player1, 0, 0, 3, null);
        harness.passBothPriorities();
        valki.setSummoningSick(false);

        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castFromExile(player1, top.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("An activation that resolves after Valki became a copy still copies the card Valki exiled")
    void activationResolvingAfterValkiBecameACopyStillFindsValkisExile() {
        MaskedVandal creature = new MaskedVandal();
        Permanent valki = castValkiExilingTheOpponentsOnly(creature);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, 0, 2, null);
        harness.activateAbility(player1, 0, 0, 2, null);
        harness.passBothPriorities();
        assertThat(valki.getCard().getName()).isEqualTo("Masked Vandal");
        harness.passBothPriorities();

        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)
                .filter(line -> line.contains("becomes a copy of Masked Vandal"))).hasSize(2);
    }

    @Test
    @DisplayName("As a copy of Death-Mask Duplicant, doesn't gain the keywords of a creature card Valki's own ability exiled")
    void copyOfDuplicantGainsNoKeywordsFromValkisOwnExile() {
        Permanent valki = harness.addToBattlefieldAndReturn(player1, new ValkiGodOfLies());
        gd.addToExile(player2.getId(), new DeathMaskDuplicant(), valki.getId());
        gd.addToExile(player2.getId(), new SerraAngel(), valki.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        harness.activateAbility(player1, 0, 0, 7, null);
        harness.passBothPriorities();

        assertThat(valki.getCard().getName()).isEqualTo("Death-Mask Duplicant");
        assertThat(gqs.computeStaticBonus(gd, valki).keywords()).doesNotContain(Keyword.FLYING);
    }

    @Test
    @DisplayName("As a copy of Death-Mask Duplicant, gains the keywords of a creature card its copied ability exiled")
    void copyOfDuplicantGainsKeywordsFromItsCopiedAbilitysExile() {
        Permanent valki = harness.addToBattlefieldAndReturn(player1, new ValkiGodOfLies());
        gd.addToExile(player2.getId(), new DeathMaskDuplicant(), valki.getId());
        SerraAngel angel = new SerraAngel();
        harness.setGraveyard(player1, List.of(angel));
        harness.addMana(player1, ManaColor.COLORLESS, 8);
        harness.activateAbility(player1, 0, 0, 7, null);
        harness.passBothPriorities();

        harness.activateAbility(player1, 0, 0, null, angel.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();

        assertThat(gqs.computeStaticBonus(gd, valki).keywords()).contains(Keyword.FLYING);
    }

    @Test
    @DisplayName("As a copy of Circu, doesn't stop opponents casting spells named like a card Valki's own ability exiled")
    void copyOfCircuDoesNotForbidTheNameOfValkisOwnExile() {
        Permanent valki = harness.addToBattlefieldAndReturn(player1, new ValkiGodOfLies());
        gd.addToExile(player2.getId(), new CircuDimirLobotomist(), valki.getId());
        gd.addToExile(player2.getId(), new GrizzlyBears(), valki.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbility(player1, 0, 0, 4, null);
        harness.passBothPriorities();
        assertThat(valki.getCard().getName()).isEqualTo("Circu, Dimir Lobotomist");

        harness.forceActivePlayer(player2);
        harness.forceStep(com.github.laxika.magicalvibes.model.TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.castCreature(player2, 0);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("As a copy of Mirror Golem, has no protection from the card types of a card Valki's own ability exiled")
    void copyOfMirrorGolemHasNoProtectionFromValkisOwnExile() {
        Permanent valki = harness.addToBattlefieldAndReturn(player1, new ValkiGodOfLies());
        gd.addToExile(player2.getId(), new MirrorGolem(), valki.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.activateAbility(player1, 0, 0, 6, null);
        harness.passBothPriorities();
        assertThat(valki.getCard().getName()).isEqualTo("Mirror Golem");

        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        assertThat(gqs.protectionRules().hasProtectionFromSourceCardTypes(gd, valki, bears)).isFalse();
    }

    @Test
    @DisplayName("As a copy of Cemetery Prowler, doesn't reduce costs for the card types of a card Valki's own ability exiled")
    void copyOfCemeteryProwlerGivesNoReductionFromValkisOwnExile() {
        Permanent valki = harness.addToBattlefieldAndReturn(player1, new ValkiGodOfLies());
        gd.addToExile(player2.getId(), new CemeteryProwler(), valki.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.activateAbility(player1, 0, 0, 3, null);
        harness.passBothPriorities();
        assertThat(valki.getCard().getName()).isEqualTo("Cemetery Prowler");

        harness.forceStep(com.github.laxika.magicalvibes.model.TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.castCreature(player1, 0)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("As a copy of Koh, can't choose a creature card Valki's own ability exiled")
    void copyOfKohCannotChooseValkisOwnExile() {
        Permanent valki = harness.addToBattlefieldAndReturn(player1, new ValkiGodOfLies());
        gd.addToExile(player2.getId(), new KohTheFaceStealer(), valki.getId());
        ProdigalPyromancer pyromancer = new ProdigalPyromancer();
        gd.addToExile(player2.getId(), pyromancer, valki.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.activateAbility(player1, 0, 0, 6, null);
        harness.passBothPriorities();
        assertThat(valki.getCard().getName()).isEqualTo("Koh, the Face Stealer");

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.CardPick) {
            harness.handleMultipleCardsChosen(player1, List.of(pyromancer.getId()));
        }

        assertThat(gqs.computeStaticBonus(gd, valki).grantedActivatedAbilities()).isEmpty();
    }

    @Test
    @DisplayName("As a copy of Lumbering Battlement, doesn't count the cards Valki's own ability exiled")
    void copyOfLumberingBattlementCountsNoneOfValkisExiles() {
        Permanent valki = harness.addToBattlefieldAndReturn(player1, new ValkiGodOfLies());
        gd.addToExile(player2.getId(), new LumberingBattlement(), valki.getId());
        gd.addToExile(player2.getId(), new GrizzlyBears(), valki.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.activateAbility(player1, 0, 0, 5, null);
        harness.passBothPriorities();
        assertThat(valki.getCard().getName()).isEqualTo("Lumbering Battlement");

        assertThat(gqs.getEffectivePower(gd, valki)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, valki)).isEqualTo(5);
    }

    @Test
    @DisplayName("As a copy of Veteran Survivor, the cards Valki's own ability exiled don't meet its threshold")
    void copyOfVeteranSurvivorIgnoresValkisExilesForItsThreshold() {
        Permanent valki = harness.addToBattlefieldAndReturn(player1, new ValkiGodOfLies());
        gd.addToExile(player2.getId(), new VeteranSurvivor(), valki.getId());
        gd.addToExile(player2.getId(), new GrizzlyBears(), valki.getId());
        gd.addToExile(player2.getId(), new GrizzlyBears(), valki.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, 0, 1, null);
        harness.passBothPriorities();
        assertThat(valki.getCard().getName()).isEqualTo("Veteran Survivor");

        assertThat(gqs.hasKeyword(gd, valki, Keyword.HEXPROOF)).isFalse();
        assertThat(gqs.getEffectivePower(gd, valki)).isEqualTo(2);
    }

    @Test
    @DisplayName("As a copy of Void Maw, can't put a card Valki's own ability exiled into the graveyard as its cost")
    void copyOfVoidMawCannotPayWithValkisOwnExile() {
        Permanent valki = harness.addToBattlefieldAndReturn(player1, new ValkiGodOfLies());
        gd.addToExile(player2.getId(), new VoidMaw(), valki.getId());
        GrizzlyBears bears = new GrizzlyBears();
        gd.addToExile(player2.getId(), bears, valki.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.activateAbility(player1, 0, 0, 6, null);
        harness.passBothPriorities();
        assertThat(valki.getCard().getName()).isEqualTo("Void Maw");

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, bears.getId(), Zone.EXILE))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(bears.getId())).isNotNull();
    }

    @Test
    @DisplayName("As a copy of Gelatinous Cube, can't target a card Valki's own ability exiled")
    void copyOfGelatinousCubeCannotTargetValkisOwnExile() {
        Permanent valki = harness.addToBattlefieldAndReturn(player1, new ValkiGodOfLies());
        gd.addToExile(player2.getId(), new GelatinousCube(), valki.getId());
        GrizzlyBears bears = new GrizzlyBears();
        gd.addToExile(player2.getId(), bears, valki.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbility(player1, 0, 0, 4, null);
        harness.passBothPriorities();
        assertThat(valki.getCard().getName()).isEqualTo("Gelatinous Cube");

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLACK, 1);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, 2, bears.getId(), Zone.EXILE))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(bears.getId())).isNotNull();
    }

    @Test
    @DisplayName("As a copy of Voltaic Visionary, casting a card Valki's own ability exiled doesn't trigger it")
    void copyOfVoltaicVisionaryDoesNotTriggerOnValkisOwnExile() {
        Permanent valki = harness.addToBattlefieldAndReturn(player1, new ValkiGodOfLies());
        VoltaicVisionary visionary = new VoltaicVisionary();
        gd.addToExile(player2.getId(), visionary, valki.getId());
        GrizzlyBears bears = new GrizzlyBears();
        gd.addToExile(player2.getId(), bears, valki.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, 0, 2, null);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(visionary.getId()));
        assertThat(valki.getCard().getName()).isEqualTo("Voltaic Visionary");

        gd.grantExilePlayPermission(bears.getId(), player1.getId(), com.github.laxika.magicalvibes.model.effect.Duration.UNTIL_END_OF_TURN);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castFromExile(player1, bears.getId());

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Tibalt creates the play-permission emblem and tracks each card it exiles from libraries")
    void TibaltCreatesThePlayPermissionEmblemAndTracksEachLibraryCard() {
        harness.setHand(player1, List.of(new ValkiGodOfLies()));
        Forest playerOneTop = new Forest();
        GrizzlyBears playerTwoTop = new GrizzlyBears();
        harness.setLibrary(player1, List.of(playerOneTop));
        harness.setLibrary(player2, List.of(playerTwoTop));
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castCreature(player1, 0, 1);
        harness.passBothPriorities();

        Permanent tibalt = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(gd.emblems).hasSize(1);
        Emblem emblem = gd.emblems.getFirst();
        assertThat(emblem.controllerId()).isEqualTo(player1.getId());
        assertThat(emblem.staticEffects()).hasSize(1);

        int tibaltIndex = gd.playerBattlefields.get(player1.getId()).indexOf(tibalt);
        harness.activateAbility(player1, tibaltIndex, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.getCardsExiledByPermanent(tibalt.getId()))
                .containsExactly(playerOneTop, playerTwoTop);
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, tibalt));

        harness.forceActivePlayer(player1);
        harness.forceStep(com.github.laxika.magicalvibes.model.TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castFromExile(player1, playerTwoTop.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, playerTwoTop.getName());
    }

    @Test
    @DisplayName("Tibalt's emblem exists as soon as the spell resolves")
    void tibaltEmblemExistsAsSoonAsTheSpellResolves() {
        harness.setHand(player1, List.of(new ValkiGodOfLies()));
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castCreature(player1, 0, 1);
        harness.passBothPriorities();

        assertThat(gd.emblems).hasSize(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A card Tibalt's -3 exiled can be cast after Tibalt leaves")
    void tibaltMinusThreeAllowsCastingTheExiledCreatureAfterTibaltLeaves() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new MaskedVandal());
        castTibaltFromHand();
        Permanent tibalt = gd.playerBattlefields.get(player1.getId()).getFirst();

        harness.activateAbility(player1, 0, 1, null, target.getId());
        harness.passBothPriorities();
        assertThat(gd.findExiledCard(target.getCard().getId())).isNotNull();
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, tibalt));

        harness.addMana(player1, ManaColor.RED, 2);
        harness.castFromExile(player1, target.getCard().getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Masked Vandal");
    }

    @Test
    @DisplayName("Cards Tibalt's -8 exiled from both graveyards can be cast after he dies")
    void tibaltUltimateAllowsCastingCardsFromBothGraveyardsAfterHeDies() {
        castTibaltFromHand();
        Permanent tibalt = gd.playerBattlefields.get(player1.getId()).getFirst();
        tibalt.setCounterCount(CounterType.LOYALTY, 8);
        MaskedVandal ownCard = new MaskedVandal();
        MaskedVandal opponentCard = new MaskedVandal();
        harness.setGraveyard(player1, List.of(ownCard));
        harness.setGraveyard(player2, List.of(opponentCard));

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Tibalt, Cosmic Impostor");
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.findExiledCard(ownCard.getId())).isNotNull();
        assertThat(gd.findExiledCard(opponentCard.getId())).isNotNull();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(3);

        harness.addMana(player1, ManaColor.RED, 1);
        harness.castFromExile(player1, opponentCard.getId());
        harness.passBothPriorities();
        harness.castFromExile(player1, ownCard.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Becoming a copy of the exiled creature is logged")
    void copyIsLogged() {
        Permanent valki = harness.addToBattlefieldAndReturn(player1, new ValkiGodOfLies());
        gd.addToExile(player2.getId(), new GrizzlyBears(), valki.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(valki), 0, 2, null);
        harness.passBothPriorities();

        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                .anyMatch(line -> line.contains("Valki, God of Lies becomes a copy of Grizzly Bears"));
    }

    @Test
    @DisplayName("A card exiled with Valki by an ability it has as a copy is not one Valki's ability can copy")
    void cardExiledUnderAnAbilityLinkIsNotCopied() {
        Permanent valki = harness.addToBattlefieldAndReturn(player1, new ValkiGodOfLies());
        GrizzlyBears linked = new GrizzlyBears();
        gd.addToExile(player2.getId(), linked, valki.getId());
        gd.exiledCards.replaceAll(exiled -> exiled.card() == linked ? exiled.withAbilityLink("gained") : exiled);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(valki), 0, 2, null);
        harness.passBothPriorities();

        assertThat(valki.getCard().getName()).isEqualTo("Valki, God of Lies");
    }

    @Test
    @DisplayName("Choosing between qualifying cards copies one without moving either out of exile")
    void choosingBetweenQualifyingCardsCopiesWithoutMovingEitherOutOfExile() {
        Permanent valki = harness.addToBattlefieldAndReturn(player1, new ValkiGodOfLies());
        MaskedVandal first = new MaskedVandal();
        MaskedVandal second = new MaskedVandal();
        gd.addToExile(player2.getId(), first, valki.getId());
        gd.addToExile(player2.getId(), second, valki.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 0, 2, null);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(second.getId()));

        assertThat(valki.getCard().getName()).isEqualTo("Masked Vandal");
        assertThat(gqs.getEffectivePower(gd, valki)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, valki)).isEqualTo(3);
        assertThat(gd.getCardsExiledByPermanent(valki.getId())).containsExactly(first, second);
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(valki);
    }

    @Test
    @DisplayName("Activating with the wrong mana value copies nothing")
    void activatingWithTheWrongManaValueDoesNotCopyTheExiledCreature() {
        Permanent valki = harness.addToBattlefieldAndReturn(player1, new ValkiGodOfLies());
        MaskedVandal creature = new MaskedVandal();
        gd.addToExile(player2.getId(), creature, valki.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, 1, null);
        harness.passBothPriorities();

        assertThat(valki.getCard().getName()).isEqualTo("Valki, God of Lies");
        assertThat(gd.getCardsExiledByPermanent(valki.getId())).containsExactly(creature);
    }

    @Test
    @DisplayName("The exiled creature returns to its owner's hand when Valki leaves even as a copy of it")
    void exiledCreatureReturnsEvenAfterValkiBecomesItsCopy() {
        MaskedVandal creature = new MaskedVandal();
        harness.setHand(player1, List.of(new ValkiGodOfLies()));
        harness.setHand(player2, List.of(creature));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        Permanent valki = gd.playerBattlefields.get(player1.getId()).getFirst();

        harness.activateAbility(player1, 0, 0, 2, null);
        harness.passBothPriorities();
        assertThat(valki.getCard().getName()).isEqualTo("Masked Vandal");
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, valki));

        assertThat(gd.playerHands.get(player2.getId())).containsExactly(creature);
        harness.assertInHand(player1, "Valki, God of Lies");
    }

    @Test
    @DisplayName("Leaving before its enter ability resolves still reveals the hand but exiles nothing")
    void leavingBeforeTheEnterTriggerResolvesStillRevealsTheOpponentsHand() throws Exception {
        MaskedVandal creature = new MaskedVandal();
        harness.setHand(player1, List.of(new ValkiGodOfLies()));
        harness.setHand(player2, List.of(creature));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        Permanent valki = gd.playerBattlefields.get(player1.getId()).getFirst();
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, valki));

        List<GameEventEnvelope> events = new ArrayList<>();
        try (AutoCloseable ignored = harness.subscribeToGameEvents(batch -> events.addAll(batch.events()))) {
            harness.passBothPriorities();
        }

        assertThat(events)
                .filteredOn(event -> event.fact() instanceof GameEventFact.PrivateReveal reveal
                        && reveal.subjectPlayerId().equals(player2.getId())
                        && reveal.zone() == GameEventFact.RevealZone.HAND)
                .anySatisfy(event -> {
                    GameEventFact.PrivateReveal reveal = (GameEventFact.PrivateReveal) event.fact();
                    assertThat(reveal.cards()).extracting(GameEventFact.CardSnapshot::name)
                            .containsExactly("Masked Vandal");
                    assertThat(event.audience().playerIds())
                            .containsExactlyInAnyOrder(player1.getId(), player2.getId());
                });
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(creature);
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    private Permanent castValkiExilingTheOpponentsOnly(Card creature) {
        harness.setHand(player1, List.of(new ValkiGodOfLies()));
        harness.setHand(player2, List.of(creature));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        Permanent valki = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(gd.getCardsExiledByPermanent(valki.getId())).containsExactly(creature);
        return valki;
    }

    private void castTibaltFromHand() {
        harness.setHand(player1, List.of(new ValkiGodOfLies()));
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castCreature(player1, 0, 1);
        harness.passBothPriorities();
    }
}
