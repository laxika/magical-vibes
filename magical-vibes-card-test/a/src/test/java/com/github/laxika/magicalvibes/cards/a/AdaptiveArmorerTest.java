package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BlackKnight;
import com.github.laxika.magicalvibes.cards.c.CloudsteelKirin;
import com.github.laxika.magicalvibes.cards.c.CitizensCrowbar;
import com.github.laxika.magicalvibes.cards.c.ConquerorsFlail;
import com.github.laxika.magicalvibes.cards.d.DoorkeeperThrull;
import com.github.laxika.magicalvibes.cards.f.Fireshrieker;
import com.github.laxika.magicalvibes.cards.f.FishingPole;
import com.github.laxika.magicalvibes.cards.k.KrovodHaunch;
import com.github.laxika.magicalvibes.cards.l.LeechGauntlet;
import com.github.laxika.magicalvibes.cards.l.LionSash;
import com.github.laxika.magicalvibes.cards.m.MaceOfTheValiant;
import com.github.laxika.magicalvibes.cards.m.MarchOfTheMachines;
import com.github.laxika.magicalvibes.cards.m.MaulOfTheSkyclaves;
import com.github.laxika.magicalvibes.cards.s.ShieldOfTheRealm;
import com.github.laxika.magicalvibes.cards.s.SigiledSwordOfValeron;
import com.github.laxika.magicalvibes.cards.t.ThranPowerSuit;
import com.github.laxika.magicalvibes.cards.t.ThunderLasso;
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

@CardUsed({AdaptiveArmorer.class, AmorphousAxe.class, BlackKnight.class, CitizensCrowbar.class, CloudsteelKirin.class,
        ConquerorsFlail.class, DoorkeeperThrull.class, Fireshrieker.class, FishingPole.class, KrovodHaunch.class,
        LeechGauntlet.class, LionSash.class, MaceOfTheValiant.class, MarchOfTheMachines.class, MaulOfTheSkyclaves.class,
        ShieldOfTheRealm.class, SigiledSwordOfValeron.class, ThranPowerSuit.class,
        ThunderLasso.class})
class AdaptiveArmorerTest extends BaseCardTest {

    @Test
    @DisplayName("ETB drafts an Equipment onto the battlefield and attaches it to a creature you control")
    void draftsAndAttachesEquipment() {
        Permanent target = addCreatureReady(player1, new AdaptiveArmorer());

        castAndResolveArmorer();

        PendingInteraction.SpellbookDraftChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.SpellbookDraftChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.cards()).hasSize(3);
        Card selected = selectEquipment(choice);

        harness.handleMultipleCardsChosen(player1, List.of(selected.getId()));
        resolveAttachments(target);

        Permanent drafted = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(selected.getId()))
                .findFirst().orElseThrow();
        assertThat(drafted.getAttachedTo()).isEqualTo(target.getId());
    }

    @Test
    @DisplayName("The attachment target is restricted to creatures you control")
    void attachmentTargetMustBeControlledCreature() {
        Permanent ownCreature = addCreatureReady(player1, new AdaptiveArmorer());
        Permanent opponentCreature = addCreatureReady(player2, new AdaptiveArmorer());

        castAndResolveArmorer();

        PendingInteraction.SpellbookDraftChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.SpellbookDraftChoice.class);
        Card selected = selectEquipment(choice);
        harness.handleMultipleCardsChosen(player1, List.of(selected.getId()));

        PendingInteraction.PermanentChoice targetChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        Permanent armorer = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof AdaptiveArmorer
                        && !permanent.getId().equals(ownCreature.getId()))
                .findFirst().orElseThrow();
        assertThat(targetChoice.validPermanentIds())
                .contains(ownCreature.getId(), armorer.getId())
                .doesNotContain(opponentCreature.getId());

        resolveAttachments(ownCreature);
    }

    @Test
    @DisplayName("The draft and attachment still resolve after the Armorer leaves the battlefield")
    void triggerResolvesWithoutArmorer() {
        Permanent target = addCreatureReady(player1, new AdaptiveArmorer());
        harness.castFromHand(player1, new AdaptiveArmorer(), "{2}{W}{W}");
        harness.passBothPriorities();
        Permanent source = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> !permanent.getId().equals(target.getId()))
                .findFirst().orElseThrow();
        gd.playerBattlefields.get(player1.getId()).remove(source);
        resolveAllTriggers();

        PendingInteraction.SpellbookDraftChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.SpellbookDraftChoice.class);
        Card selected = selectEquipment(choice);
        harness.handleMultipleCardsChosen(player1, List.of(selected.getId()));
        resolveAttachments(target);

        Permanent drafted = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(selected.getId()))
                .findFirst().orElseThrow();
        assertThat(drafted.getAttachedTo()).isEqualTo(target.getId());
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A drafted Equipment is on the battlefield before the attachment ability resolves")
    void attachmentUsesTheStack() {
        Permanent target = addCreatureReady(player1, new AdaptiveArmorer());
        castAndResolveArmorer();
        PendingInteraction.SpellbookDraftChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.SpellbookDraftChoice.class);
        Card selected = selectEquipment(choice);
        harness.handleMultipleCardsChosen(player1, List.of(selected.getId()));

        Permanent drafted = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(selected.getId()))
                .findFirst().orElseThrow();
        assertThat(drafted.getAttachedTo()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        resolveAttachments(target);
        assertThat(drafted.getAttachedTo()).isEqualTo(target.getId());
    }

    @Test
    @DisplayName("The two spellbook cards not drafted go nowhere: none is left in exile")
    void undraftedCardsAreNotExiled() {
        Permanent target = addCreatureReady(player1, new AdaptiveArmorer());
        castAndResolveArmorer();
        List<Card> offered = gd.interaction.activeInteraction(PendingInteraction.SpellbookDraftChoice.class).cards();
        Card selected = offered.stream().filter(card -> !(card instanceof CitizensCrowbar)).findFirst().orElseThrow();

        harness.handleMultipleCardsChosen(player1, List.of(selected.getId()));
        resolveAttachments(target);

        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    private Card selectEquipment(PendingInteraction.SpellbookDraftChoice choice) {
        return choice.cards().stream()
                .filter(card -> !(card instanceof CitizensCrowbar))
                .findFirst().orElseThrow();
    }

    @Test
    @DisplayName("A drafted Equipment creature cannot attach to itself")
    void equipmentCannotAttachToItself() {
        harness.addToBattlefield(player1, new MarchOfTheMachines());
        castAndResolveArmorer();
        PendingInteraction.SpellbookDraftChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.SpellbookDraftChoice.class);
        Card selected = selectEquipment(choice);
        harness.handleMultipleCardsChosen(player1, List.of(selected.getId()));
        Permanent drafted = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(selected.getId()))
                .findFirst().orElseThrow();

        assertThat(gqs.isCreature(gd, drafted)).isTrue();
        resolveAttachments(drafted);

        assertThat(drafted.getAttachedTo()).isNull();
        assertThat(gameLogContains(selected.getName() + " is now attached to " + selected.getName()))
                .isFalse();
    }

    @Test
    @DisplayName("The attachment ability is the white Armorer's, so it can't target a creature with protection from white")
    void attachmentCannotTargetCreatureWithProtectionFromWhite() {
        Permanent legalTarget = addCreatureReady(player1, new AdaptiveArmorer());
        Permanent knight = addCreatureReady(player1, new BlackKnight());
        castAndResolveArmorer();
        PendingInteraction.SpellbookDraftChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.SpellbookDraftChoice.class);
        harness.handleMultipleCardsChosen(player1, List.of(selectEquipment(choice).getId()));

        PendingInteraction.PermanentChoice targetChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(targetChoice.validPermanentIds())
                .contains(legalTarget.getId())
                .doesNotContain(knight.getId());
    }

    @Test
    @DisplayName("Doorkeeper Thrull flashed in response to the draft trigger stops the attachment ability from triggering")
    void doorkeeperThrullStopsAttachmentAbility() {
        addCreatureReady(player1, new AdaptiveArmorer());
        harness.setHand(player2, List.of(new DoorkeeperThrull()));
        harness.addMana(player2, ManaColor.WHITE, 2);

        harness.withAutoStop(gd.currentStep, () -> {
            harness.castFromHand(player1, new AdaptiveArmorer(), "{2}{W}{W}");
            harness.passBothPriorities();
            assertThat(gd.stack).hasSize(1);
            harness.castCreature(player2, 0);
            resolveAllTriggers();
            harness.assertOnBattlefield(player2, "Doorkeeper Thrull");

            PendingInteraction.SpellbookDraftChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.SpellbookDraftChoice.class);
            Card selected = selectEquipment(choice);
            harness.handleMultipleCardsChosen(player1, List.of(selected.getId()));

            harness.assertOnBattlefield(player1, selected.getName());
            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
            assertThat(gd.stack).isEmpty();
        });
    }

    private void resolveAttachments(Permanent target) {
        harness.withAutoStop(gd.currentStep, () -> {
            while (gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class) != null
                    || !gd.stack.isEmpty()) {
                if (gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class) != null) {
                    harness.handlePermanentChosen(player1, target.getId());
                }
                resolveAllTriggers();
            }
        });
    }

    private void castAndResolveArmorer() {
        harness.withAutoStop(gd.currentStep, () -> {
            harness.castFromHand(player1, new AdaptiveArmorer(), "{2}{W}{W}");
            resolveAllTriggers();
        });
    }
}
