package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DismalFailure;
import com.github.laxika.magicalvibes.cards.d.DustElemental;
import com.github.laxika.magicalvibes.cards.g.GiantDustwasp;
import com.github.laxika.magicalvibes.cards.k.KavuPredator;
import com.github.laxika.magicalvibes.cards.p.PanopticProjektor;
import com.github.laxika.magicalvibes.cards.p.PiracyCharm;
import com.github.laxika.magicalvibes.cards.s.ShaperParasite;
import com.github.laxika.magicalvibes.cards.s.Sunlance;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DeckFormat;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AkromaAngelOfFury.class, AuramancersGuise.class, DismalFailure.class, DustElemental.class,
        GiantDustwasp.class, KavuPredator.class, PanopticProjektor.class, PiracyCharm.class, ShaperParasite.class,
        Sunlance.class})
class AkromaAngelOfFuryTest extends BaseCardTest {

    @Test
    @DisplayName("Cast face up, it resolves even when a counterspell targets it")
    void cannotBeCounteredByDismalFailure() {
        AkromaAngelOfFury akroma = new AkromaAngelOfFury();
        harness.setHand(player1, List.of(akroma));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.setHand(player2, List.of(new DismalFailure()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, akroma.getId());
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Akroma, Angel of Fury");
        harness.assertInGraveyard(player2, "Dismal Failure");
    }

    @Test
    @DisplayName("White and blue spells can't target it")
    void protectionFromWhiteAndBluePreventsTargeting() {
        Permanent akroma = harness.addToBattlefieldAndReturn(player2, new AkromaAngelOfFury());

        harness.setHand(player1, List.of(new PiracyCharm()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        assertThatThrownBy(() -> harness.castModalInstant(player1, 0, 0, List.of(akroma.getId())))
                .isInstanceOf(IllegalStateException.class);

        harness.setHand(player1, List.of(new Sunlance()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        assertThatThrownBy(() -> harness.castSorcery(player1, 0, akroma.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A creature without flying or reach can't block it")
    void flyingPreventsNonFlyingCreatureFromBlocking() {
        addCreatureReady(player1, new AkromaAngelOfFury());
        addCreatureReady(player2, new KavuPredator());

        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Combat damage beyond what is lethal to its blocker tramples over to the defending player")
    void trampleDealsExcessCombatDamageToDefendingPlayer() {
        harness.setLife(player2, 20);
        addCreatureReady(player1, new AkromaAngelOfFury());
        Permanent blocker = addCreatureReady(player2, new GiantDustwasp());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();
        harness.handleCombatDamageAssigned(player1, 0, Map.of(
                blocker.getId(), 3,
                player2.getId(), 3
        ));

        harness.assertLife(player2, 17);
        harness.assertOnBattlefield(player1, "Akroma, Angel of Fury");
        harness.assertInGraveyard(player2, "Giant Dustwasp");
    }

    @Test
    @DisplayName("The red ability gives +1/+0 that wears off at end of turn")
    void redAbilityBoostsPowerUntilEndOfTurn() {
        Permanent akroma = harness.addToBattlefieldAndReturn(player1, new AkromaAngelOfFury());
        int basePower = gqs.getEffectivePower(gd, akroma);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, akroma)).isEqualTo(basePower + 1);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, akroma)).isEqualTo(basePower);
    }

    @Test
    @DisplayName("Can be cast face down for three mana and turned face up for its morph cost")
    void canBeCastFaceDownAndTurnedFaceUpForMorphCost() {
        harness.setHand(player1, List.of(new AkromaAngelOfFury()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        resolveAllTriggers();

        Permanent akroma = findPermanent(player1, "Akroma, Angel of Fury");
        assertThat(akroma.isFaceDown()).isTrue();

        harness.addMana(player1, ManaColor.RED, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(akroma));
        harness.passBothPriorities();

        assertThat(akroma.isFaceDown()).isFalse();
    }

    @Test
    @DisplayName("Cast face down, it can be countered")
    void faceDownSpellCanBeCountered() {
        AkromaAngelOfFury akroma = new AkromaAngelOfFury();
        harness.setHand(player1, List.of(akroma));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.setHand(player2, List.of(new DismalFailure()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castCreatureWithMorph(player1, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, harness.stackIdOf(akroma));
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Akroma, Angel of Fury");
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A white creature with flying can't block it")
    void protectionFromWhitePreventsFlyingWhiteBlocker() {
        addCreatureReady(player1, new AkromaAngelOfFury());
        addCreatureReady(player2, new DustElemental());
        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The red ability can be activated repeatedly, adds up and doesn't tap it")
    void redAbilityCanBeActivatedRepeatedlyWithoutTapping() {
        Permanent akroma = harness.addToBattlefieldAndReturn(player1, new AkromaAngelOfFury());
        int basePower = gqs.getEffectivePower(gd, akroma);
        int baseToughness = gqs.getEffectiveToughness(gd, akroma);
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.activateAbility(player1, 0, null, null);
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, akroma)).isEqualTo(basePower + 2);
        assertThat(gqs.getEffectiveToughness(gd, akroma)).isEqualTo(baseToughness);
        assertThat(akroma.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Turning it face up in response to a white spell targeting it makes that spell do nothing")
    void turningFaceUpInResponseToSunlanceGainsProtectionImmediately() {
        harness.setHand(player1, List.of(new AkromaAngelOfFury()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        resolveAllTriggers();
        Permanent akroma = findPermanent(player1, "Akroma, Angel of Fury");

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Sunlance()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.castSorcery(player2, 0, akroma.getId());
        harness.passPriority(player2);
        harness.addMana(player1, ManaColor.RED, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        int stackSize = gd.stack.size();

        harness.turnFaceUp(player1, 0);

        assertThat(akroma.isFaceDown()).isFalse();
        assertThat(gd.stack).hasSize(stackSize);
        resolveAllTriggers();
        harness.assertOnBattlefield(player1, "Akroma, Angel of Fury");
        assertThat(akroma.getMarkedDamage()).isZero();
        harness.assertInGraveyard(player2, "Sunlance");
    }

    @Test
    @DisplayName("While face down, its red ability can't be activated")
    void faceDownHasNoRedAbility() {
        faceDown(player1, new AkromaAngelOfFury());
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("While face down, a creature without flying can block it")
    void faceDownCanBeBlockedByNonFlyingCreature() {
        faceDown(player1, new AkromaAngelOfFury());
        Permanent blocker = addCreatureReady(player2, new KavuPredator());
        declareAttackersAndPrepareBlockers(List.of(0));

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("A blue Aura attached while it was face down goes to the graveyard once it is turned face up")
    void turningFaceUpRemovesBlueAura() {
        Permanent akroma = faceDown(player1, new AkromaAngelOfFury());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new AuramancersGuise());
        aura.setAttachedTo(akroma.getId());
        harness.addMana(player1, ManaColor.RED, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.turnFaceUp(player1, 0);

        assertThat(akroma.isFaceDown()).isFalse();
        harness.assertNotOnBattlefield(player2, "Auramancer's Guise");
        harness.assertInGraveyard(player2, "Auramancer's Guise");
    }

    @Test
    @DisplayName("As a commander, casting it face down again costs the commander tax, but turning it face up doesn't")
    void commanderTaxAppliesToFaceDownCastOnly() {
        Card akroma = commanderInCommandZone();
        gd.commanderTaxByCardId.put(akroma.getId(), 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> castCommanderFaceDown(akroma)).isInstanceOf(IllegalStateException.class);

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        castCommanderFaceDown(akroma);
        resolveAllTriggers();

        Permanent permanent = findPermanent(player1, "Akroma, Angel of Fury");
        assertThat(permanent.isFaceDown()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();

        harness.addMana(player1, ManaColor.RED, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.turnFaceUp(player1, 0);

        assertThat(permanent.isFaceDown()).isFalse();
    }

    @Test
    @DisplayName("Combat damage it deals while face down counts as commander damage")
    void faceDownCombatDamageIsCommanderDamage() {
        Card akroma = new AkromaAngelOfFury();
        akroma.setOwnerId(player1.getId());
        gd.format = DeckFormat.COMMANDER;
        gd.makeCommander(player1.getId(), akroma);
        faceDown(player1, akroma);

        declareAttackers(List.of(0));
        resolveCombat();

        assertThat(gd.commanderDamageReceived.getOrDefault(player2.getId(), Map.of()))
                .containsEntry(akroma.getId(), 2);
    }

    @Test
    @DisplayName("Cast face down from the command zone, it uses up a discount for the next face-down creature spell")
    void faceDownCommanderCastUsesUpFaceDownDiscount() {
        harness.addToBattlefield(player1, new PanopticProjektor());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        Card akroma = commanderInCommandZone();
        harness.setHand(player1, List.of(new ShaperParasite()));

        castCommanderFaceDown(akroma);
        resolveAllTriggers();

        assertThat(findPermanent(player1, "Akroma, Angel of Fury").isFaceDown()).isTrue();
        assertThatThrownBy(() -> harness.castCreatureWithMorph(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    private Card commanderInCommandZone() {
        Card akroma = new AkromaAngelOfFury();
        akroma.setOwnerId(player1.getId());
        akroma.freeze();
        gd.format = DeckFormat.COMMANDER;
        gd.makeCommander(player1.getId(), akroma);
        gd.playerCommandZones.put(player1.getId(), new ArrayList<>(List.of(akroma)));
        return akroma;
    }

    private void castCommanderFaceDown(Card commander) {
        gs.castCommander(gd, player1, commander.getId(),
                () -> gs.playCard(gd, player1, CastRequest.forCard(0).castFaceDown(true).build()));
    }
}
