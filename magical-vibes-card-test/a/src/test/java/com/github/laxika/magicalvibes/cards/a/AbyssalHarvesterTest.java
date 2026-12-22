package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BearCub;
import com.github.laxika.magicalvibes.cards.b.BurglarRat;
import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.d.DazzlingAngel;
import com.github.laxika.magicalvibes.cards.d.DreadwingScavenger;
import com.github.laxika.magicalvibes.cards.e.EmpyreanEagle;
import com.github.laxika.magicalvibes.cards.i.InspiringOverseer;
import com.github.laxika.magicalvibes.cards.p.ParallelLives;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.q.QueenAllenalOfRuadach;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({QueenAllenalOfRuadach.class, ParallelLives.class, AbyssalHarvester.class, BearCub.class, Plains.class,
        DazzlingAngel.class, EmpyreanEagle.class, DreadwingScavenger.class, InspiringOverseer.class, BurglarRat.class,
        Clone.class})
class AbyssalHarvesterTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles a creature put into a graveyard this turn and creates a Nightmare copy")
    void createsNightmareCopyAndExilesOtherNightmares() {
        Permanent harvester = harness.addToBattlefieldAndReturn(player1, new AbyssalHarvester());
        harvester.setSummoningSick(false);
        Permanent dyingCreature = harness.addToBattlefieldAndReturn(player2, new BearCub());
        Card oldNightmare = token("Old Nightmare", CardSubtype.NIGHTMARE);
        Card zombieToken = token("Zombie", CardSubtype.ZOMBIE);
        harness.addToBattlefield(player1, oldNightmare);
        harness.addToBattlefield(player1, zombieToken);

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, dyingCreature));

        int harvesterIndex = gd.playerBattlefields.get(player1.getId()).indexOf(harvester);
        harness.activateAbilityWithGraveyardTargets(player1, harvesterIndex, 0, List.of(dyingCreature.getCard().getId()));
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(card -> card.getId().equals(dyingCreature.getCard().getId()));
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().getId().equals(oldNightmare.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().isToken()
                        && permanent.getCard().getSubtypes().contains(CardSubtype.NIGHTMARE)
                        && permanent.getCard().getSubtypes().contains(CardSubtype.BEAR));
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(zombieToken.getId()));
    }

    @Test
    @DisplayName("Rejects a creature card that was not put into a graveyard this turn")
    void rejectsCardNotPutIntoGraveyardThisTurn() {
        Permanent harvester = harness.addToBattlefieldAndReturn(player1, new AbyssalHarvester());
        harvester.setSummoningSick(false);
        BearCub bears = new BearCub();
        harness.setGraveyard(player2, List.of(bears));

        int harvesterIndex = gd.playerBattlefields.get(player1.getId()).indexOf(harvester);
        assertThatThrownBy(() -> harness.activateAbilityWithGraveyardTargets(
                player1, harvesterIndex, 0, List.of(bears.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("put into a graveyard this turn");
    }

    @Test
    @DisplayName("Rejects a noncreature card even when it was put into a graveyard this turn")
    void rejectsNoncreatureCard() {
        Permanent harvester = harness.addToBattlefieldAndReturn(player1, new AbyssalHarvester());
        harvester.setSummoningSick(false);
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Plains());
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, land));

        int harvesterIndex = gd.playerBattlefields.get(player1.getId()).indexOf(harvester);
        assertThatThrownBy(() -> harness.activateAbilityWithGraveyardTargets(
                player1, harvesterIndex, 0, List.of(land.getCard().getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("creature card");
    }

    @Test
    @DisplayName("Does nothing, keeping existing Nightmare tokens, when the target has left the graveyard")
    void unavailableTargetDoesNotExileExistingNightmares() {
        Permanent harvester = harness.addToBattlefieldAndReturn(player1, new AbyssalHarvester());
        harvester.setSummoningSick(false);
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BearCub());
        Card nightmare = token("Old Nightmare", CardSubtype.NIGHTMARE);
        harness.addToBattlefield(player1, nightmare);
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, creature));

        harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(creature.getCard().getId()));
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removeCardFromGraveyardByIdForExile(gd, creature.getCard().getId()));
        harness.setExile(player2, List.of(creature.getCard()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .extracting(permanent -> permanent.getCard().getId())
                .containsExactly(nightmare.getId());
    }

    @Test
    @DisplayName("Resolves after Abyssal Harvester has left and keeps an opponent's Nightmare tokens")
    void resolvesAfterHarvesterLeavesAndPreservesOpponentsNightmares() {
        Permanent harvester = harness.addToBattlefieldAndReturn(player1, new AbyssalHarvester());
        harvester.setSummoningSick(false);
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new BearCub());
        Card opposingNightmare = token("Opposing Nightmare", CardSubtype.NIGHTMARE);
        harness.addToBattlefield(player2, opposingNightmare);
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, creature));

        harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(creature.getCard().getId()));
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, harvester));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).singleElement()
                .satisfies(permanent -> {
                    assertThat(permanent.getCard().isToken()).isTrue();
                    assertThat(permanent.getCard().getSubtypes()).contains(CardSubtype.NIGHTMARE, CardSubtype.BEAR);
                });
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(opposingNightmare.getId()));
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(creature.getCard().getId()));
    }

    @Test
    @DisplayName("The copy has the copied creature's triggered ability")
    void copiedCreatureRetainsItsTriggeredAbility() {
        Permanent harvester = harness.addToBattlefieldAndReturn(player1, new AbyssalHarvester());
        harvester.setSummoningSick(false);
        Permanent angel = harness.addToBattlefieldAndReturn(player2, new DazzlingAngel());
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, angel));
        harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(angel.getCard().getId()));
        harness.passBothPriorities();

        harness.enterBattlefieldAndReturn(player1, new BearCub());
        harness.passBothPriorities();

        harness.assertLife(player1, 21);
    }

    @Test
    @DisplayName("The copy of a multicolored creature has all of its colors")
    void copiedMulticoloredCreatureRetainsAllItsColors() {
        Permanent harvester = harness.addToBattlefieldAndReturn(player1, new AbyssalHarvester());
        harvester.setSummoningSick(false);
        Permanent eagle = harness.addToBattlefieldAndReturn(player2, new EmpyreanEagle());
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, eagle));

        harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(eagle.getCard().getId()));
        harness.passBothPriorities();

        Permanent copy = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken()).findFirst().orElseThrow();
        assertThat(harness.getGameQueryService().getEffectiveColors(gd, copy))
                .containsExactlyInAnyOrder(CardColor.WHITE, CardColor.BLUE);
    }

    @Test
    @DisplayName("The controller orders Queen Allenal and Parallel Lives before the copy is created and other Nightmares are exiled")
    void asksControllerToOrderTokenReplacementsBeforeExiling() {
        Card oldNightmare = activateWithQueenAndParallelLives();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context())
                .isInstanceOf(ChoiceContext.ReplacementEffectOrder.class);
        assertThat(tokensNamed("Bear Cub")).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(oldNightmare.getId()));
    }

    @Test
    @DisplayName("Queen Allenal first doubles the Soldier; both Nightmare copies stay and the old Nightmare is exiled")
    void queenFirstKeepsBothCopiesAndExilesOtherNightmares() {
        Card oldNightmare = activateWithQueenAndParallelLives();

        chooseReplacement("Queen Allenal of Ruadach");

        assertThat(tokensNamed("Bear Cub")).hasSize(2)
                .allSatisfy(copy -> assertThat(copy.getCard().getSubtypes())
                        .contains(CardSubtype.NIGHTMARE, CardSubtype.BEAR));
        assertThat(tokensNamed("Soldier")).hasSize(2);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().getId().equals(oldNightmare.getId()));
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Parallel Lives first doubles the copy and Queen Allenal adds one Soldier")
    void parallelLivesFirstAddsOneSoldier() {
        Card oldNightmare = activateWithQueenAndParallelLives();

        chooseReplacement("Parallel Lives");

        assertThat(tokensNamed("Bear Cub")).hasSize(2);
        assertThat(tokensNamed("Soldier")).hasSize(1);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().getId().equals(oldNightmare.getId()));
    }

    @Test
    @DisplayName("A second activation exiles the Nightmare copy made by the first one")
    void secondActivationExilesFirstCopy() {
        for (int i = 0; i < 2; i++) {
            harness.addToBattlefieldAndReturn(player1, new AbyssalHarvester()).setSummoningSick(false);
        }
        Card bear = putIntoGraveyardFromBattlefield(new BearCub());
        Card angel = putIntoGraveyardFromBattlefield(new DazzlingAngel());

        harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(bear.getId()));
        harness.passBothPriorities();
        assertThat(tokensNamed("Bear Cub")).hasSize(1);

        harness.activateAbilityWithGraveyardTargets(player1, 1, 0, List.of(angel.getId()));
        harness.passBothPriorities();

        assertThat(tokensNamed("Bear Cub")).isEmpty();
        assertThat(tokensNamed("Dazzling Angel")).hasSize(1);
    }

    @Test
    @DisplayName("A nontoken Nightmare you control is not exiled")
    void keepsNontokenNightmare() {
        harness.addToBattlefieldAndReturn(player1, new AbyssalHarvester()).setSummoningSick(false);
        harness.addToBattlefield(player1, new DreadwingScavenger());
        Card bear = putIntoGraveyardFromBattlefield(new BearCub());

        harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(bear.getId()));
        harness.passBothPriorities();

        assertThat(tokensNamed("Bear Cub")).hasSize(1);
        harness.assertOnBattlefield(player1, "Dreadwing Scavenger");
    }

    @Test
    @DisplayName("The copy's own enters ability triggers for the player who created the token")
    void copyTriggersItsEntersAbility() {
        harness.addToBattlefieldAndReturn(player1, new AbyssalHarvester()).setSummoningSick(false);
        Card overseer = putIntoGraveyardFromBattlefield(new InspiringOverseer());
        Card drawn = new BearCub();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(drawn));

        harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(overseer.getId()));
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertLife(player1, 21);
        harness.assertLife(player2, 20);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
    }

    @Test
    @DisplayName("Can target a creature card that was discarded this turn")
    void copiesCreatureCardDiscardedThisTurn() {
        harness.addToBattlefieldAndReturn(player1, new AbyssalHarvester()).setSummoningSick(false);
        Card discarded = new BearCub();
        harness.setHand(player2, List.of(discarded));
        harness.enterBattlefieldAndReturn(player1, new BurglarRat());
        resolveAllTriggers();
        harness.handleCardChosen(player2, 0);

        harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(discarded.getId()));
        harness.passBothPriorities();

        assertThat(tokensNamed("Bear Cub")).hasSize(1);
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(card -> card.getId().equals(discarded.getId()));
    }

    @Test
    @DisplayName("A copied Clone chooses what to copy before the other Nightmares are exiled, and is not exiled itself")
    void copiedCloneChoosesBeforeOtherNightmaresAreExiled() {
        harness.addToBattlefieldAndReturn(player1, new AbyssalHarvester()).setSummoningSick(false);
        Card oldNightmare = token("Old Nightmare", CardSubtype.NIGHTMARE);
        Permanent oldNightmarePermanent = harness.addToBattlefieldAndReturn(player1, oldNightmare);
        Card clone = putIntoGraveyardFromBattlefield(new Clone());

        harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(clone.getId()));
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(oldNightmarePermanent);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, oldNightmarePermanent.getId());

        assertThat(tokensNamed("Old Nightmare")).singleElement()
                .satisfies(copy -> assertThat(copy.getId()).isNotEqualTo(oldNightmarePermanent.getId()));
    }

    private Card putIntoGraveyardFromBattlefield(Card card) {
        Permanent permanent = harness.addToBattlefieldAndReturn(player2, card);
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, permanent));
        return card;
    }

    private Card activateWithQueenAndParallelLives() {
        harness.addToBattlefield(player1, new QueenAllenalOfRuadach());
        harness.addToBattlefield(player1, new ParallelLives());
        Permanent harvester = harness.addToBattlefieldAndReturn(player1, new AbyssalHarvester());
        harvester.setSummoningSick(false);
        Card oldNightmare = token("Old Nightmare", CardSubtype.NIGHTMARE);
        harness.addToBattlefield(player1, oldNightmare);
        Permanent dyingCreature = harness.addToBattlefieldAndReturn(player2, new BearCub());
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, dyingCreature));

        int harvesterIndex = gd.playerBattlefields.get(player1.getId()).indexOf(harvester);
        harness.activateAbilityWithGraveyardTargets(player1, harvesterIndex, 0,
                List.of(dyingCreature.getCard().getId()));
        harness.passBothPriorities();
        return oldNightmare;
    }

    private void chooseReplacement(String optionPrefix) {
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.context()).isInstanceOf(ChoiceContext.ReplacementEffectOrder.class);
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        harness.handleListChoice(player1, choice.options().stream()
                .filter(option -> option.startsWith(optionPrefix)).findFirst().orElseThrow());
    }

    private List<Permanent> tokensNamed(String name) {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken() && permanent.getCard().getName().equals(name))
                .toList();
    }

    private Card token(String name, CardSubtype subtype) {
        Card token = new Card();
        token.setName(name);
        token.setToken(true);
        token.setType(CardType.CREATURE);
        token.setColor(CardColor.BLACK);
        token.setColors(List.of(CardColor.BLACK));
        token.setSubtypes(List.of(subtype));
        token.setPower(1);
        token.setToughness(1);
        return token;
    }
}
