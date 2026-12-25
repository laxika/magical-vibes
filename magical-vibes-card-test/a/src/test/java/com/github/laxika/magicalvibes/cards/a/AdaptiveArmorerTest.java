package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BlackKnight;
import com.github.laxika.magicalvibes.cards.c.CitizensCrowbar;
import com.github.laxika.magicalvibes.cards.d.DoorkeeperThrull;
import com.github.laxika.magicalvibes.cards.f.Fireshrieker;
import com.github.laxika.magicalvibes.cards.m.MaceOfTheValiant;
import com.github.laxika.magicalvibes.cards.m.MarchOfTheMachines;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AdaptiveArmorer.class, BlackKnight.class, CitizensCrowbar.class,
        DoorkeeperThrull.class, Fireshrieker.class, MaceOfTheValiant.class, MarchOfTheMachines.class})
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

        Permanent drafted = draft(new Fireshrieker());
        resolveAttachments(target);

        assertThat(drafted.getAttachedTo()).isEqualTo(target.getId());
    }

    @Test
    @DisplayName("The attachment target is restricted to creatures you control")
    void attachmentTargetMustBeControlledCreature() {
        Permanent ownCreature = addCreatureReady(player1, new AdaptiveArmorer());
        Permanent opponentCreature = addCreatureReady(player2, new AdaptiveArmorer());

        castAndResolveArmorer();

        draft(new Fireshrieker());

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

        Permanent drafted = draft(new Fireshrieker());
        resolveAttachments(target);

        assertThat(drafted.getAttachedTo()).isEqualTo(target.getId());
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A drafted Equipment is on the battlefield before the attachment ability resolves")
    void attachmentUsesTheStack() {
        Permanent target = addCreatureReady(player1, new AdaptiveArmorer());
        castAndResolveArmorer();
        Permanent drafted = draft(new Fireshrieker());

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
        Card selected = new Fireshrieker();
        harness.offerFromSpellbook(selected, new CitizensCrowbar(), new MaceOfTheValiant());

        harness.handleMultipleCardsChosen(player1, List.of(selected.getId()));
        resolveAttachments(target);

        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    /** Drafts {@code equipment}, offered alone, and returns the permanent it is put onto the battlefield as. */
    private Permanent draft(Card equipment) {
        harness.offerFromSpellbook(equipment);
        harness.handleMultipleCardsChosen(player1, List.of(equipment.getId()));
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(equipment.getId()))
                .findFirst().orElseThrow();
    }

    @Test
    @DisplayName("A drafted Equipment creature cannot attach to itself")
    void equipmentCannotAttachToItself() {
        harness.addToBattlefield(player1, new MarchOfTheMachines());
        castAndResolveArmorer();
        Permanent drafted = draft(new Fireshrieker());

        assertThat(gqs.isCreature(gd, drafted)).isTrue();
        resolveAttachments(drafted);

        assertThat(drafted.getAttachedTo()).isNull();
        assertThat(gameLogContains("Fireshrieker is now attached to Fireshrieker"))
                .isFalse();
    }

    static Stream<Named<Supplier<Card>>> colorlessAndWhiteEquipment() {
        return Stream.of(Named.of("a colorless Equipment", Fireshrieker::new),
                Named.of("a white Equipment", MaceOfTheValiant::new));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("colorlessAndWhiteEquipment")
    @DisplayName("The attachment ability is the white Armorer's, whichever Equipment is drafted: it can't target a creature with protection from white")
    void attachmentCannotTargetCreatureWithProtectionFromWhite(Supplier<Card> equipment) {
        Permanent legalTarget = addCreatureReady(player1, new AdaptiveArmorer());
        Permanent knight = addCreatureReady(player1, new BlackKnight());
        castAndResolveArmorer();
        Permanent drafted = draft(equipment.get());

        PendingInteraction.PermanentChoice targetChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(targetChoice.validPermanentIds())
                .contains(legalTarget.getId())
                .doesNotContain(knight.getId());
        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, knight.getId()))
                .isInstanceOf(IllegalStateException.class);

        resolveAttachments(legalTarget);
        assertThat(drafted.getAttachedTo()).isEqualTo(legalTarget.getId());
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

            draft(new Fireshrieker());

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
