package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DoublingSeason;
import com.github.laxika.magicalvibes.cards.e.ElvishVisionary;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArcaneArtisan.class, DoublingSeason.class, ElvishVisionary.class, Forest.class, GrizzlyBears.class,
        Unsummon.class})
class ArcaneArtisanTest extends BaseCardTest {

    @Test
    @DisplayName("Target player draws, exiles a creature card, and creates a token copy under their control")
    void targetPlayerDrawsAndCreatesCreatureCopy() {
        Permanent artisan = addCreatureReady(player1, new ArcaneArtisan());
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.setHand(player2, List.of(new Forest()));
        harness.setLibrary(player2, List.of(new GrizzlyBears()));

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ExileFromHandChoice.class))
                .isNotNull();
        harness.handleCardChosen(player2, 1);

        assertThat(gd.playerHands.get(player2.getId())).noneMatch(card -> card instanceof GrizzlyBears);
        Permanent token = findPermanents(player2, "Grizzly Bears").stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();
        assertThat(token.getCard().hasType(CardType.CREATURE)).isTrue();

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, artisan));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(token);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(token);
    }

    @Test
    @DisplayName("Exiling a noncreature card creates no token")
    void exilingNoncreatureCreatesNoToken() {
        addCreatureReady(player1, new ArcaneArtisan());
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.setHand(player2, List.of(new Forest()));
        harness.setLibrary(player2, List.of(new Forest()));

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();
        harness.handleCardChosen(player2, 0);

        assertThat(findPermanents(player2, "Forest")).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @CardUsed(ElvishVisionary.class)
    @DisplayName("A player with an empty hand exiles the card just drawn, and the token's enters ability triggers for them")
    void drawnCardIsExiledAndTokenEntersAbilityTriggers() {
        addCreatureReady(player1, new ArcaneArtisan());
        harness.setHand(player2, List.of());
        harness.setLibrary(player2, List.of(new ElvishVisionary(), new Forest()));

        activateTargetingPlayer2(0);
        harness.passBothPriorities();
        harness.handleCardChosen(player2, 0);
        resolveAllTriggers();

        assertThat(findPermanents(player2, "Elvish Visionary")).singleElement()
                .satisfies(token -> assertThat(token.getCard().isToken()).isTrue());
        assertThat(gd.playerHands.get(player2.getId())).singleElement().isInstanceOf(Forest.class);
    }

    @Test
    @CardUsed(Unsummon.class)
    @DisplayName("A token created after Arcane Artisan already left is still exiled at the next end step")
    void tokenCreatedAfterArtisanLeftIsExiled() {
        Permanent artisan = addCreatureReady(player1, new ArcaneArtisan());
        harness.setHand(player1, List.of(new Unsummon()));
        harness.setHand(player2, List.of());
        harness.setLibrary(player2, List.of(new GrizzlyBears()));

        activateTargetingPlayer2(0);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, artisan.getId());
        resolveAllTriggers();
        harness.assertNotOnBattlefield(player1, "Arcane Artisan");
        harness.handleCardChosen(player2, 0);

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        advanceThroughEndStepTrigger();
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @CardUsed(DoublingSeason.class)
    @DisplayName("Both tokens are exiled when the target player's Doubling Season doubled the creation")
    void doubledTokensAreBothExiled() {
        Permanent artisan = addCreatureReady(player1, new ArcaneArtisan());
        harness.addToBattlefield(player2, new DoublingSeason());
        harness.setHand(player2, List.of());
        harness.setLibrary(player2, List.of(new GrizzlyBears()));

        activateTargetingPlayer2(0);
        harness.passBothPriorities();
        harness.handleCardChosen(player2, 0);
        assertThat(findPermanents(player2, "Grizzly Bears")).hasSize(2);

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, artisan));
        resolveAllTriggers();
        advanceThroughEndStepTrigger();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @CardUsed(ElvishVisionary.class)
    @DisplayName("An Arcane Artisan that leaves exiles only the tokens it created, not another Artisan's or nontoken creatures")
    void eachArtisanExilesOnlyItsOwnTokens() {
        Permanent firstArtisan = addCreatureReady(player1, new ArcaneArtisan());
        addCreatureReady(player1, new ArcaneArtisan());
        Permanent nontokenBears = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player2, List.of());
        harness.setLibrary(player2, List.of(new GrizzlyBears(), new ElvishVisionary(), new Forest()));

        activateTargetingPlayer2(0);
        harness.passBothPriorities();
        harness.handleCardChosen(player2, 0);
        activateTargetingPlayer2(1);
        harness.passBothPriorities();
        harness.handleCardChosen(player2, 0);
        resolveAllTriggers();
        assertThat(findPermanents(player2, "Grizzly Bears")).hasSize(2);

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, firstArtisan));
        resolveAllTriggers();
        advanceThroughEndStepTrigger();

        assertThat(findPermanents(player2, "Grizzly Bears")).containsExactly(nontokenBears);
        harness.assertOnBattlefield(player2, "Elvish Visionary");
    }

    private void activateTargetingPlayer2(int artisanIndex) {
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, artisanIndex, null, player2.getId());
    }

    private void advanceThroughEndStepTrigger() {
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        resolveAllTriggers();
    }
}
