package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.c.ChampionsHelm;
import com.github.laxika.magicalvibes.cards.d.DoorkeeperThrull;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LightningGreaves;
import com.github.laxika.magicalvibes.cards.s.SwordOfBodyAndMind;
import com.github.laxika.magicalvibes.cards.s.SwordOfFeastAndFamine;
import com.github.laxika.magicalvibes.cards.s.SwordOfFireAndIce;
import com.github.laxika.magicalvibes.cards.s.SwordOfLightAndShadow;
import com.github.laxika.magicalvibes.cards.s.SwordOfWarAndPeace;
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

@CardUsed({
        DoorkeeperThrull.class, MasterpieceVault.class,
        ChampionsHelm.class,
        LightningGreaves.class,
        SwordOfBodyAndMind.class,
        SwordOfFeastAndFamine.class,
        SwordOfFireAndIce.class,
        SwordOfLightAndShadow.class,
        SwordOfWarAndPeace.class,
        GrizzlyBears.class
})
class MasterpieceVaultTest extends BaseCardTest {

    @Test
    @DisplayName("Sacrificing the Vault drafts an Equipment onto the battlefield and attaches it")
    void sacrificeDraftsAndAttachesEquipment() {
        Permanent vault = harness.addToBattlefieldAndReturn(player1, new MasterpieceVault());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Card selected = chooseDraftedCard();
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(selected.getId())
                        && permanent.getAttachedTo() != null
                        && permanent.getAttachedTo().equals(bears.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(vault.getCard().getId()));
    }

    @Test
    @DisplayName("The drafted Equipment attachment target can be declined")
    void canDeclineAttachmentTarget() {
        harness.addToBattlefield(player1, new MasterpieceVault());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Card selected = chooseDraftedCard();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(selected.getId())
                        && permanent.getAttachedTo() == null);
    }

    @Test
    @DisplayName("The Vault stays on the battlefield until its activated ability resolves")
    void sacrificeHappensOnResolution() {
        Permanent vault = harness.addToBattlefieldAndReturn(player1, new MasterpieceVault());
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(vault);
        harness.assertNotInGraveyard(player1, "Masterpiece Vault");
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.interaction.activeInteraction()).isNull();

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(vault);
        harness.assertInGraveyard(player1, "Masterpiece Vault");
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.interaction.activeInteraction()).isNull();

        harness.passBothPriorities();
        chooseDraftedCard();
    }

    @Test
    @DisplayName("Drafting works without creatures to attach the Equipment to")
    void draftsWithoutCreatures() {
        harness.addToBattlefield(player1, new MasterpieceVault());
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Card selected = chooseDraftedCard();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(selected.getId())
                        && permanent.getAttachedTo() == null);
    }

    @Test
    @DisplayName("Attachment targets only creatures its controller controls and uses the stack")
    void attachmentExcludesOpposingCreatures() {
        harness.addToBattlefield(player1, new MasterpieceVault());
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Card selected = chooseDraftedCard();
        PendingInteraction.MultiPermanentChoice choice = gd.interaction
                .activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).contains(ownCreature.getId())
                .doesNotContain(opposingCreature.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(ownCreature.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(selected.getId())
                        && permanent.getAttachedTo() == null);
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(selected.getId())
                        && ownCreature.getId().equals(permanent.getAttachedTo()));
    }

    @Test
    @DisplayName("Under Doorkeeper Thrull the drafted Equipment's entering doesn't trigger the attachment ability")
    void doorkeeperThrullStopsAttachmentAbility() {
        harness.addToBattlefield(player1, new MasterpieceVault());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new DoorkeeperThrull());
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();
        Card selected = chooseDraftedCard();

        harness.assertOnBattlefield(player1, selected.getName());
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    private Card chooseDraftedCard() {
        PendingInteraction.CardPick choice = gd.interaction
                .activeInteraction(PendingInteraction.CardPick.class);
        assertThat(choice).isNotNull();
        assertThat(choice.cards()).hasSize(3);
        assertThat(choice.cards()).extracting(Card::getName)
                .doesNotHaveDuplicates()
                .isSubsetOf("Champion's Helm", "Lightning Greaves", "Sword of Body and Mind",
                        "Sword of Feast and Famine", "Sword of Fire and Ice",
                        "Sword of Light and Shadow", "Sword of War and Peace");
        Card selected = choice.cards().getFirst();
        harness.handleMultipleCardsChosen(player1, List.of(selected.getId()));
        return selected;
    }
}
