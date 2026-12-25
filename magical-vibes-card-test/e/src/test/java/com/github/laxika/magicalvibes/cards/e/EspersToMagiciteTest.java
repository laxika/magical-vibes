package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.d.DivineVisitation;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SoulWarden;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({EspersToMagicite.class, GrizzlyBears.class, Plains.class, Shock.class, DivineVisitation.class, SoulWarden.class})
class EspersToMagiciteTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles each opponent's graveyard and copies the targeted creature card as an artifact")
    void exilesOpponentsGraveyardsAndCopiesTargetedCreatureAsArtifact() {
        GrizzlyBears bears = new GrizzlyBears();
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(new Plains()));
        harness.setGraveyard(player2, List.of(bears, shock));

        castEspersToMagicite();

        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
        harness.passBothPriorities();

        Permanent token = findPermanent(player1, "Grizzly Bears");
        assertThat(token.getCard().isToken()).isTrue();
        assertThat(gqs.isArtifact(gd, token)).isTrue();
        assertThat(gqs.isCreature(gd, token)).isFalse();
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(bears, shock);
    }

    @Test
    @DisplayName("The artifact copy loses the creature types of the card type it lost")
    void artifactCopyLosesCreatureTypes() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(bears));

        castEspersToMagicite();
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
        harness.passBothPriorities();

        Permanent token = findPermanent(player1, "Grizzly Bears");
        assertThat(token.getCard().getSubtypes()).doesNotContain(CardSubtype.BEAR);
    }

    @Test
    @DisplayName("Offers only creature cards exiled this way, not cards already in exile or left in your graveyard")
    void offersOnlyCreatureCardsExiledThisWay() {
        GrizzlyBears exiledThisWay = new GrizzlyBears();
        GrizzlyBears alreadyExiled = new GrizzlyBears();
        GrizzlyBears ownBears = new GrizzlyBears();
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(ownBears));
        harness.setGraveyard(player2, List.of(exiledThisWay, shock));
        harness.setExile(player2, List.of(alreadyExiled));

        castEspersToMagicite();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validCardIds())
                .contains(exiledThisWay.getId())
                .doesNotContain(alreadyExiled.getId(), ownBears.getId(), shock.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(ownBears);
    }

    @Test
    @DisplayName("Can't be pointed at a creature card that was already in exile")
    void rejectsCreatureCardAlreadyInExile() {
        GrizzlyBears exiledThisWay = new GrizzlyBears();
        GrizzlyBears alreadyExiled = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(exiledThisWay));
        harness.setExile(player2, List.of(alreadyExiled));

        castEspersToMagicite();

        assertThatThrownBy(
                () -> harness.handleMultiplePermanentsChosen(player1, List.of(alreadyExiled.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The reflexive ability goes on the stack with its target, and players may respond before the copy")
    void reflexiveAbilityUsesTheStack() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(bears));

        castEspersToMagicite();
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(bears.getId());
        assertThat(findPermanents(player1, "Grizzly Bears")).isEmpty();

        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Grizzly Bears")).hasSize(1);
    }

    @Test
    @DisplayName("May choose no target, creating no token")
    void mayDeclineTheTarget() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(bears));

        castEspersToMagicite();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Grizzly Bears")).isEmpty();
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(bears);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Creates no token when no creature card was exiled")
    void noncreatureGraveyardCreatesNoToken() {
        Shock shock = new Shock();
        Plains plains = new Plains();
        harness.setGraveyard(player2, List.of(shock, plains));

        castEspersToMagicite();
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(shock, plains);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Nothing triggers when opponents' graveyards are empty")
    void emptyOpponentGraveyardTriggersNothing() {
        GrizzlyBears ownBears = new GrizzlyBears();
        GrizzlyBears previouslyExiledBears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(ownBears));
        harness.setExile(player2, List.of(previouslyExiledBears));

        castEspersToMagicite();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(ownBears);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Artifact copies are not replaced by Divine Visitation")
    void artifactCopyDoesNotUseCreatureTokenReplacement() {
        harness.addToBattlefield(player1, new DivineVisitation());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(bears));

        castEspersToMagicite();
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Angel")).isEmpty();
        Permanent token = findPermanent(player1, "Grizzly Bears");
        assertThat(gqs.isArtifact(gd, token)).isTrue();
        assertThat(gqs.isCreature(gd, token)).isFalse();
    }

    @Test
    @DisplayName("Artifact copies retain the copied card's triggered abilities")
    void artifactCopyRetainsTriggeredAbility() {
        SoulWarden warden = new SoulWarden();
        harness.setGraveyard(player2, List.of(warden));
        harness.setLife(player1, 20);

        castEspersToMagicite();
        harness.handleMultiplePermanentsChosen(player1, List.of(warden.getId()));
        harness.passBothPriorities();

        Permanent token = findPermanent(player1, "Soul Warden");
        assertThat(gqs.isArtifact(gd, token)).isTrue();
        assertThat(gqs.isCreature(gd, token)).isFalse();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);

        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(21);
    }

    private void castEspersToMagicite() {
        harness.castFromHand(player1, new EspersToMagicite(), "{3}{B}");
        harness.passBothPriorities();
    }
}
