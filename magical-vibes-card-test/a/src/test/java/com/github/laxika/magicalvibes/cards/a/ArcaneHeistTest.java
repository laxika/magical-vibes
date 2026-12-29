package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.c.Cancel;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.c.CounselOfTheSoratami;
import com.github.laxika.magicalvibes.cards.d.DeadlyDispute;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.t.Terror;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArcaneHeist.class, Shock.class, GrizzlyBears.class, DeadlyDispute.class, Terror.class,
        CounselOfTheSoratami.class, Cancel.class, Blaze.class})
class ArcaneHeistTest extends BaseCardTest {

    @Test
    @DisplayName("Casts an opponent's instant for free and exiles it")
    void castsOpponentsInstantForFreeAndExilesIt() {
        Shock shock = new Shock();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        ArcaneHeist heist = new ArcaneHeist();
        harness.setGraveyard(player2, List.of(shock));
        harness.setHand(player1, List.of(heist));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castAndResolveSorcery(player1, 0, shock.getId());
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
        assertThat(gd.getPlayerExiledCards(player2.getId())).extracting(Card::getId).contains(shock.getId());
        harness.assertInGraveyard(player1, "Arcane Heist");
    }

    @Test
    @DisplayName("Cipher casts another Arcane Heist copy after combat damage")
    void cipherCastsCopyAfterCombatDamage() {
        Shock firstShock = new Shock();
        Shock secondShock = new Shock();
        Permanent firstTarget = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent secondTarget = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        ArcaneHeist heist = new ArcaneHeist();
        harness.setGraveyard(player2, List.of(firstShock, secondShock));
        harness.setHand(player1, List.of(heist));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castAndResolveSorcery(player1, 0, firstShock.getId());
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, firstTarget.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, attacker.getId());

        assertThat(gd.getPlayerExiledCards(player1.getId())).extracting(Card::getId).contains(heist.getId());

        declareAttackers(List.of(0));
        resolveCombat();
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultipleCardsChosen(player1, List.of(secondShock.getId()));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, secondTarget.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player2.getId())).extracting(Card::getId)
                .containsExactlyInAnyOrder(firstShock.getId(), secondShock.getId());
    }

    @Test
    @DisplayName("Only an instant or sorcery in an opponent's graveyard can be targeted")
    void rejectsInvalidGraveyardTargets() {
        Card ownShock = new Shock();
        harness.setGraveyard(player1, List.of(ownShock));
        harness.setHand(player1, List.of(new ArcaneHeist()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, ownShock.getId()))
                .isInstanceOf(IllegalStateException.class);

        Card creature = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(creature));
        harness.setHand(player1, List.of(new ArcaneHeist()));

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Declining the stolen spell still allows cipher encoding")
    void decliningCastStillAllowsEncoding() {
        Shock shock = new Shock();
        ArcaneHeist heist = new ArcaneHeist();
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setGraveyard(player2, List.of(shock));
        harness.setHand(player1, List.of(heist));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castAndResolveSorcery(player1, 0, shock.getId());
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, creature.getId());

        harness.assertInGraveyard(player2, "Shock");
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).extracting(Card::getId).contains(heist.getId());
        harness.assertNotInGraveyard(player1, "Arcane Heist");
    }

    @Test
    @DisplayName("An illegal graveyard target prevents cipher encoding")
    void removedTargetPreventsEncoding() {
        Shock shock = new Shock();
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setGraveyard(player2, List.of(shock));
        harness.setHand(player1, List.of(new ArcaneHeist()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castSorcery(player1, 0, shock.getId());
        harness.setGraveyard(player2, List.of());
        gd.addToExile(player2.getId(), shock);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Arcane Heist");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A spell that cannot be cast for lack of targets stays in the graveyard")
    void uncastableSpellStaysInGraveyard() {
        Terror terror = new Terror();
        harness.setGraveyard(player2, List.of(terror));
        harness.setHand(player1, List.of(new ArcaneHeist()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castAndResolveSorcery(player1, 0, terror.getId());
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player2, "Terror");
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Waiving the mana cost does not waive mandatory sacrifice costs")
    void cannotCastWithoutPayingMandatorySacrifice() {
        DeadlyDispute dispute = new DeadlyDispute();
        harness.setGraveyard(player2, List.of(dispute));
        harness.setHand(player1, List.of(new ArcaneHeist()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castAndResolveSorcery(player1, 0, dispute.getId());
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInGraveyard(player2, "Deadly Dispute");
        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(dispute.getId()));
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Casts a nontargeted sorcery for free under the Heist controller's control")
    void castsOpponentsSorceryForFree() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        Shock firstDraw = new Shock();
        Shock secondDraw = new Shock();
        harness.setLibrary(player1, List.of(firstDraw, secondDraw));
        harness.setGraveyard(player2, List.of(counsel));
        harness.setHand(player1, List.of(new ArcaneHeist()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castAndResolveSorcery(player1, 0, counsel.getId());
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId)
                .containsExactlyInAnyOrder(firstDraw.getId(), secondDraw.getId());
        assertThat(gd.getPlayerExiledCards(player2.getId())).extracting(Card::getId).contains(counsel.getId());
        harness.assertNotInGraveyard(player2, "Counsel of the Soratami");
        harness.assertInGraveyard(player1, "Arcane Heist");
    }

    @Test
    @DisplayName("The stolen spell is exiled instead of going to its owner's graveyard when it is countered")
    void counteredStolenSpellIsExiled() {
        Shock shock = new Shock();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player2, List.of(shock));
        harness.setHand(player1, List.of(new ArcaneHeist()));
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.setHand(player2, List.of(new Cancel()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castAndResolveSorcery(player1, 0, shock.getId());
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, target.getId());
        harness.handleMayAbilityChosen(player1, false);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, shock.getId());

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
        assertThat(gd.getPlayerExiledCards(player2.getId())).extracting(Card::getId).containsExactly(shock.getId());
        harness.assertNotInGraveyard(player2, "Shock");
        harness.assertInGraveyard(player2, "Cancel");
    }

    @Test
    @DisplayName("X is 0 for a stolen spell with X in its mana cost")
    void stolenSpellHasXOfZero() {
        Blaze blaze = new Blaze();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player2, List.of(blaze));
        harness.setHand(player1, List.of(new ArcaneHeist()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castAndResolveSorcery(player1, 0, blaze.getId());
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, target.getId());
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
        assertThat(target.getMarkedDamage()).isZero();
        assertThat(gd.getPlayerExiledCards(player2.getId())).extracting(Card::getId).containsExactly(blaze.getId());
    }

    @Test
    @DisplayName("Cipher can't encode on an opponent's creature")
    void cannotEncodeOnOpponentsCreature() {
        Shock shock = new Shock();
        ArcaneHeist heist = new ArcaneHeist();
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player2, List.of(shock));
        harness.setHand(player1, List.of(heist));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castAndResolveSorcery(player1, 0, shock.getId());
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player1, true);

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, opponentCreature.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.handlePermanentChosen(player1, ownCreature.getId());
        assertThat(gd.getPlayerExiledCards(player1.getId())).extracting(Card::getId).containsExactly(heist.getId());
    }

    @Test
    @DisplayName("A cipher copy with no card to target can't be cast and ceases to exist")
    void cipherCopyWithoutTargetCeasesToExist() {
        Shock shock = new Shock();
        ArcaneHeist heist = new ArcaneHeist();
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        harness.setGraveyard(player2, List.of(shock));
        harness.setHand(player1, List.of(heist));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castAndResolveSorcery(player1, 0, shock.getId());
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, attacker.getId());
        harness.setGraveyard(player2, List.of());

        declareAttackers(List.of(0));
        resolveCombat();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).extracting(Card::getId).containsExactly(heist.getId());
    }
}
