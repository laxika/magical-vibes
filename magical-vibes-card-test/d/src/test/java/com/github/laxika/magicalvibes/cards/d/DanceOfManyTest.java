package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.e.EsixFractalBloom;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JinnieFayJetmirsSecond;
import com.github.laxika.magicalvibes.cards.p.ParallelLives;
import com.github.laxika.magicalvibes.cards.p.PygmyRazorback;
import com.github.laxika.magicalvibes.cards.q.QueenAllenalOfRuadach;
import com.github.laxika.magicalvibes.cards.r.RayOfCommand;
import com.github.laxika.magicalvibes.cards.t.TurnToFrog;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({DanceOfMany.class, FountainOfYouth.class, GrizzlyBears.class, RayOfCommand.class, DoublingSeason.class,
        TurnToFrog.class, EsixFractalBloom.class, PygmyRazorback.class})
class DanceOfManyTest extends BaseCardTest {

    private void castDanceCopying(UUID targetId) {
        harness.setHand(player1, List.of(new DanceOfMany()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castEnchantment(player1, 0, targetId);
        resolveAllTriggers();
    }

    private Permanent tokenCopy(Player player) {
        return findPermanents(player, "Grizzly Bears").stream()
                .filter(p -> p.getCard().isToken())
                .findFirst().orElse(null);
    }

    private Permanent danceOfMany(Player player) {
        return findPermanents(player, "Dance of Many").stream()
                .findFirst().orElse(null);
    }

    @Test
    @DisplayName("ETB creates a token copy of the target nontoken creature")
    void etbCreatesTokenCopy() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");

        castDanceCopying(bearsId);

        Permanent token = tokenCopy(player1);
        assertThat(token).isNotNull();
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(2);
        assertThat(danceOfMany(player1)).isNotNull();
    }

    @Test
    @DisplayName("Removing the copied creature does not remove the token copy")
    void removingCopiedCreatureDoesNotRemoveTokenCopy() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        castDanceCopying(harness.getPermanentId(player2, "Grizzly Bears"));
        Permanent copiedCreature = findPermanent(player2, "Grizzly Bears");

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, copiedCreature));

        assertThat(tokenCopy(player1)).isNotNull();
        assertThat(danceOfMany(player1)).isNotNull();
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Cannot target a token creature")
    void cannotTargetTokenCreature() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        castDanceCopying(harness.getPermanentId(player2, "Grizzly Bears"));
        Permanent token = tokenCopy(player1);
        assertThat(token).isNotNull();

        harness.setHand(player1, List.of(new DanceOfMany()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, token.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("nontoken creature");
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNoncreature() {
        harness.addToBattlefield(player1, new FountainOfYouth());
        harness.setHand(player1, List.of(new DanceOfMany()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        UUID fountainId = harness.getPermanentId(player1, "Fountain of Youth");

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, fountainId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("nontoken creature");
    }

    @Test
    @DisplayName("A target that leaves before the ETB ability resolves produces no token")
    void targetLeavingBeforeEtbResolutionProducesNoToken() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new DanceOfMany()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castEnchantment(player1, 0, target.getId());
        harness.passBothPriorities();

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, target));
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(tokenCopy(player1)).isNull();
        assertThat(danceOfMany(player1)).isNotNull();
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("When the enchantment leaves the battlefield, the token is exiled")
    void enchantmentLeavingExilesToken() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        castDanceCopying(harness.getPermanentId(player2, "Grizzly Bears"));
        assertThat(tokenCopy(player1)).isNotNull();

        harness.inMutationScope(
                () -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, danceOfMany(player1)));
        harness.clearPriorityPassed();
        harness.passBothPriorities(); // resolve LTB trigger -> exile the token

        assertThat(tokenCopy(player1)).isNull();
    }

    @Test
    @DisplayName("A token Esix creates instead is the token: Dance of Many leaving exiles it")
    void esixSubstituteIsLinkedToDanceOfMany() {
        harness.addToBattlefield(player1, new EsixFractalBloom());
        Permanent razorback = harness.addToBattlefieldAndReturn(player1, new PygmyRazorback());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new DanceOfMany()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castEnchantment(player1, 0, harness.getPermanentId(player2, "Grizzly Bears"));
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, razorback.getId());
        Permanent substitute = findPermanents(player1, "Pygmy Razorback").stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst().orElseThrow();
        assertThat(tokenCopy(player1)).isNull();

        harness.inMutationScope(
                () -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, danceOfMany(player1)));
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(substitute).contains(razorback);
    }

    @Test
    @DisplayName("When the token leaves the battlefield, the enchantment is sacrificed")
    void tokenLeavingSacrificesEnchantment() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        castDanceCopying(harness.getPermanentId(player2, "Grizzly Bears"));
        Permanent token = tokenCopy(player1);
        assertThat(token).isNotNull();

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, token));
        harness.clearPriorityPassed();
        harness.passBothPriorities(); // resolve LTB trigger -> sacrifice the enchantment

        assertThat(danceOfMany(player1)).isNull();
        harness.assertInGraveyard(player1, "Dance of Many");
    }

    @Test
    @DisplayName("Declining to pay {U}{U} sacrifices the enchantment and exiles the token")
    void decliningUpkeepPaymentSacrificesEnchantmentAndExilesToken() {
        giveManaSource(player1);
        giveManaSource(player2);
        harness.addToBattlefield(player2, new GrizzlyBears());
        castDanceCopying(harness.getPermanentId(player2, "Grizzly Bears"));

        advanceToUpkeep(player1);
        harness.passBothPriorities(); // resolve upkeep trigger -> may-pay prompt
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false); // decline -> sacrifice enchantment
        harness.passBothPriorities(); // resolve LTB trigger -> exile the token

        assertThat(danceOfMany(player1)).isNull();
        assertThat(tokenCopy(player1)).isNull();
    }

    @Test
    @DisplayName("Paying {U}{U} keeps the enchantment and its token")
    void payingUpkeepKeepsEnchantmentAndToken() {
        giveManaSource(player1);
        giveManaSource(player2);
        harness.addToBattlefield(player2, new GrizzlyBears());
        castDanceCopying(harness.getPermanentId(player2, "Grizzly Bears"));

        advanceToUpkeep(player1);
        harness.passBothPriorities(); // resolve upkeep trigger -> may-pay prompt
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(danceOfMany(player1)).isNotNull();
        assertThat(tokenCopy(player1)).isNotNull();
    }

    @Test
    @DisplayName("Accepting the upkeep payment without enough mana sacrifices the enchantment")
    void acceptingUpkeepPaymentWithoutEnoughManaSacrificesEnchantment() {
        giveManaSource(player1);
        giveManaSource(player2);
        harness.addToBattlefield(player2, new GrizzlyBears());
        castDanceCopying(harness.getPermanentId(player2, "Grizzly Bears"));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(danceOfMany(player1)).isNull();
        assertThat(tokenCopy(player1)).isNull();
        harness.assertInGraveyard(player1, "Dance of Many");
    }

    @Test
    @DisplayName("Leaving before the ETB ability resolves still creates an unlinked token")
    void leavingBeforeEtbResolutionStillCreatesUnlinkedToken() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.setHand(player1, List.of(new DanceOfMany()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castEnchantment(player1, 0, bearsId);
        harness.passBothPriorities();

        Permanent dance = danceOfMany(player1);
        assertThat(dance).isNotNull();
        harness.inMutationScope(
                () -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, dance));
        harness.clearPriorityPassed();
        resolveAllTriggers();

        assertThat(tokenCopy(player1)).isNotNull();
        assertThat(danceOfMany(player1)).isNull();
    }

    @Test
    @DisplayName("Without a doubler, the token leaving sacrifices Dance and nothing else is exiled")
    void undoubledTokenLeavingSacrificesDanceOnly() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        castDanceCopying(harness.getPermanentId(player2, "Grizzly Bears"));
        assertThat(findPermanents(player1, "Grizzly Bears")).hasSize(1);

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, tokenCopy(player1)));
        harness.clearPriorityPassed();
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Dance of Many");
        assertThat(findPermanent(player2, "Grizzly Bears")).isNotNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Leaving exiles every token created by a doubled copy ability")
    void leavingExilesAllDoubledTokens() {
        harness.addToBattlefield(player1, new DoublingSeason());
        harness.addToBattlefield(player2, new GrizzlyBears());
        castDanceCopying(harness.getPermanentId(player2, "Grizzly Bears"));
        assertThat(findPermanents(player1, "Grizzly Bears")).hasSize(2);

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, danceOfMany(player1)));
        harness.clearPriorityPassed();
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Grizzly Bears")).isEmpty();
    }

    @Test
    @DisplayName("Either doubled token leaving sacrifices Dance and exiles the other token")
    void firstDoubledTokenLeavingExilesRemainingToken() {
        harness.addToBattlefield(player1, new DoublingSeason());
        harness.addToBattlefield(player2, new GrizzlyBears());
        castDanceCopying(harness.getPermanentId(player2, "Grizzly Bears"));
        List<Permanent> tokens = findPermanents(player1, "Grizzly Bears");
        assertThat(tokens).hasSize(2);

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, tokens.getFirst()));
        harness.clearPriorityPassed();
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Dance of Many");
        assertThat(findPermanents(player1, "Grizzly Bears")).isEmpty();
    }

    @Test
    @DisplayName("Dance controls its sacrifice trigger when an opponent controls the token")
    void tokenLeavingTriggerBelongsToEnchantmentController() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        castDanceCopying(harness.getPermanentId(player2, "Grizzly Bears"));
        Permanent token = tokenCopy(player1);
        harness.setHand(player2, List.of(new RayOfCommand()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);
        harness.castAndResolveInstant(player2, 0, token.getId());
        assertThat(tokenCopy(player2)).isNotNull();

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, token));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player1.getId());
        harness.clearPriorityPassed();
        resolveAllTriggers();
        harness.assertInGraveyard(player1, "Dance of Many");
    }

    @Test
    @CardUsed({QueenAllenalOfRuadach.class, ParallelLives.class})
    @DisplayName("The controller is asked to order Queen Allenal and Parallel Lives for the token copy")
    void controllerIsAskedToOrderTokenReplacements() {
        castDanceUnder(new QueenAllenalOfRuadach(), new ParallelLives());

        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.context()).isInstanceOf(ChoiceContext.ReplacementEffectOrder.class);
        assertThat(tokenCopy(player1)).isNull();
    }

    @Test
    @CardUsed({QueenAllenalOfRuadach.class, ParallelLives.class})
    @DisplayName("Applying Queen Allenal before Parallel Lives doubles the copy and the added Soldier")
    void queenFirstDoublesCopyAndSoldier() {
        castDanceUnder(new QueenAllenalOfRuadach(), new ParallelLives());

        chooseReplacement("Queen Allenal of Ruadach");

        assertThat(tokenCopies(player1)).hasSize(2);
        assertThat(findPermanents(player1, "Soldier")).hasSize(2);
    }

    @Test
    @CardUsed({QueenAllenalOfRuadach.class, ParallelLives.class})
    @DisplayName("Applying Parallel Lives before Queen Allenal adds one undoubled Soldier")
    void parallelLivesFirstAddsOneSoldier() {
        castDanceUnder(new QueenAllenalOfRuadach(), new ParallelLives());

        chooseReplacement("Parallel Lives");

        assertThat(tokenCopies(player1)).hasSize(2);
        assertThat(findPermanents(player1, "Soldier")).hasSize(1);
    }

    @Test
    @CardUsed({QueenAllenalOfRuadach.class, ParallelLives.class})
    @DisplayName("Leaving exiles the doubled copies and the added Soldiers")
    void leavingExilesCopiesAndAddedSoldiers() {
        castDanceUnder(new QueenAllenalOfRuadach(), new ParallelLives());
        chooseReplacement("Queen Allenal of Ruadach");
        resolveAllTriggers();

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, danceOfMany(player1)));
        harness.clearPriorityPassed();
        resolveAllTriggers();

        assertThat(tokenCopies(player1)).isEmpty();
        assertThat(findPermanents(player1, "Soldier")).isEmpty();
    }

    @Test
    @CardUsed(QueenAllenalOfRuadach.class)
    @DisplayName("The added Soldier leaving sacrifices Dance and exiles the copy")
    void addedSoldierLeavingSacrificesDance() {
        castDanceUnder(new QueenAllenalOfRuadach());
        assertThat(tokenCopies(player1)).hasSize(1);

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, findPermanent(player1, "Soldier")));
        harness.clearPriorityPassed();
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Dance of Many");
        assertThat(tokenCopies(player1)).isEmpty();
    }

    @Test
    @CardUsed(JinnieFayJetmirsSecond.class)
    @DisplayName("A Cat that replaces the copy is linked to Dance of Many")
    void jinnieFayCatIsLinkedToDance() {
        castDanceUnder(new JinnieFayJetmirsSecond());
        harness.handleListChoice(player1, "Cat");
        Permanent cat = findPermanent(player1, "Cat");
        assertThat(cat).isNotNull();
        assertThat(tokenCopy(player1)).isNull();

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, cat));
        harness.clearPriorityPassed();
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Dance of Many");
    }

    private void castDanceUnder(Card... replacements) {
        for (var replacement : replacements) {
            harness.addToBattlefield(player1, replacement);
        }
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new DanceOfMany()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castEnchantment(player1, 0, harness.getPermanentId(player2, "Grizzly Bears"));
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    private List<Permanent> tokenCopies(Player player) {
        return findPermanents(player, "Grizzly Bears").stream()
                .filter(p -> p.getCard().isToken())
                .toList();
    }

    private void chooseReplacement(String optionPrefix) {
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, choice.options().stream()
                .filter(option -> option.startsWith(optionPrefix)).findFirst().orElseThrow());
    }

    @Test
    @DisplayName("The sacrifice trigger is Dance of Many's own: the token losing all abilities doesn't stop it")
    void tokenLosingAbilitiesStillSacrificesDance() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        castDanceCopying(harness.getPermanentId(player2, "Grizzly Bears"));
        Permanent token = tokenCopy(player1);
        harness.setHand(player1, List.of(new TurnToFrog()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, token.getId());

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, token));
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(danceOfMany(player1)).isNull();
        harness.assertInGraveyard(player1, "Dance of Many");
    }
}
