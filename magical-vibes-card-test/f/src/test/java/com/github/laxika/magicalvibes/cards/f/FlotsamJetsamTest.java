package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.b.BoneShards;
import com.github.laxika.magicalvibes.cards.c.CounselOfTheSoratami;
import com.github.laxika.magicalvibes.cards.d.Deduce;
import com.github.laxika.magicalvibes.cards.d.DemandAnswers;
import com.github.laxika.magicalvibes.cards.d.DuskMangler;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({FlotsamJetsam.class, CounselOfTheSoratami.class, Island.class, Deduce.class, DemandAnswers.class,
        BoneShards.class, GrizzlyBears.class, DuskMangler.class})
class FlotsamJetsamTest extends BaseCardTest {

    @Test
    @DisplayName("Flotsam mills three cards and creates a Clue")
    void flotsamMillsAndInvestigates() {
        Island first = new Island();
        Island second = new Island();
        Island third = new Island();
        harness.setLibrary(player1, List.of(first, second, third));
        harness.setHand(player1, List.of(new FlotsamJetsam()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castModalInstant(player1, 0, 0, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId()))
                .contains(first, second, third)
                .hasSize(4);
        assertThat(findPermanents(player1, "Clue")).hasSize(1);
    }

    @Test
    @DisplayName("Jetsam mills each opponent and casts one opponent-graveyard spell for free")
    void jetsamMillsAndCastsFromOpponentGraveyard() {
        CounselOfTheSoratami counsel = new CounselOfTheSoratami();
        Island first = new Island();
        Island second = new Island();
        Island third = new Island();
        harness.setGraveyard(player2, List.of(counsel));
        harness.setLibrary(player2, List.of(first, second, third));
        harness.setLibrary(player1, List.of(new Island(), new Island()));
        harness.setHand(player1, List.of(new FlotsamJetsam()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castModalInstant(player1, 0, 1, List.of());
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(first, second, third);
        assertThat(gd.findExiledCard(counsel.getId()).card()).isSameAs(counsel);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    void flotsamInvestigatesWithAnEmptyLibrary() {
        harness.setLibrary(player1, List.of());
        harness.setHand(player1, List.of(new FlotsamJetsam()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castModalInstant(player1, 0, 0, List.of());
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Clue")).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
    }

    @Test
    void jetsamCannotBeCastDuringCombat() {
        harness.setHand(player1, List.of(new FlotsamJetsam()));
        harness.addMana(player1, ManaColor.BLUE, 6);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        assertThatThrownBy(() -> harness.castModalSorcery(player1, 0, 1, List.of()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Jetsam on the stack has only its own name, type and mana value")
    void jetsamOnTheStackHasOnlyItsOwnCharacteristics() {
        harness.setHand(player1, List.of(new FlotsamJetsam()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castModalSorcery(player1, 0, 1, List.of());

        assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Jetsam");
        assertThat(gd.stack.getLast().getCard().hasType(CardType.SORCERY)).isTrue();
        assertThat(gd.stack.getLast().getCard().hasType(CardType.INSTANT)).isFalse();
        assertThat(gd.spellManaValueOf(gd.stack.getLast())).isEqualTo(6);
    }

    @Test
    void jetsamCanCastANewlyMilledSpell() {
        Deduce deduce = new Deduce();
        Island first = new Island();
        Island second = new Island();
        harness.setLibrary(player2, List.of(deduce, first, second));
        harness.setLibrary(player1, List.of(new Island(), new Island()));
        harness.setHand(player1, List.of(new FlotsamJetsam()));
        harness.addMana(player1, ManaColor.BLACK, 6);

        harness.castModalSorcery(player1, 0, 1, List.of());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(first, second);
        assertThat(gd.findExiledCard(deduce.getId()).card()).isSameAs(deduce);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(findPermanents(player1, "Clue")).hasSize(1);
    }

    @Test
    void jetsamMayDeclineCasting() {
        Deduce deduce = new Deduce();
        harness.setGraveyard(player2, List.of(deduce));
        harness.setLibrary(player2, List.of());
        harness.setHand(player1, List.of(new FlotsamJetsam()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castModalSorcery(player1, 0, 1, List.of());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(deduce);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(findPermanents(player1, "Clue")).isEmpty();
    }

    @Test
    void jetsamCannotCastWithoutPayingMandatoryAdditionalCost() {
        DemandAnswers demand = new DemandAnswers();
        harness.setGraveyard(player2, List.of(demand));
        harness.setLibrary(player2, List.of());
        harness.setLibrary(player1, List.of(new Island(), new Island(), new Island()));
        harness.setHand(player1, List.of(new FlotsamJetsam()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castModalSorcery(player1, 0, 1, List.of());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(demand);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Jetsam doesn't cast Bone Shards with its sacrifice-or-discard cost unpaid")
    void jetsamDoesNotSkipBoneShardsAdditionalCost() {
        BoneShards shards = new BoneShards();
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setGraveyard(player2, List.of(shards));
        harness.setLibrary(player2, List.of());
        harness.setLibrary(player1, List.of(new Island(), new Island(), new Island()));
        harness.setHand(player1, List.of(new FlotsamJetsam()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castModalSorcery(player1, 0, 1, List.of());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(shards);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == shards);
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Jetsam casts Bone Shards from an opponent's graveyard by sacrificing its caster's creature")
    void jetsamCastsBoneShardsPayingTheSacrifice() {
        BoneShards shards = new BoneShards();
        Permanent fodder = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player2, List.of(shards));
        harness.setLibrary(player2, List.of());
        harness.setLibrary(player1, List.of(new Island(), new Island(), new Island()));
        harness.setHand(player1, List.of(new FlotsamJetsam()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castModalSorcery(player1, 0, 1, List.of());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, victim.getId());
        harness.handlePermanentChosen(player1, fodder.getId());

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == shards);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(fodder);
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(victim);
        assertThat(gd.findExiledCard(shards.getId())).isNotNull();
    }

    @Test
    @DisplayName("Jetsam casts a creature spell from an opponent's graveyard only after its caster pays its additional cost")
    void jetsamCastsDuskManglerPayingItsAdditionalCost() {
        DuskMangler mangler = new DuskMangler();
        GrizzlyBears discarded = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(mangler));
        harness.setLibrary(player2, List.of());
        harness.setLibrary(player1, List.of(new Island(), new Island(), new Island()));
        harness.setHand(player1, List.of(new FlotsamJetsam(), discarded));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castModalSorcery(player1, 0, 1, List.of());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Discard a card");
        // Grizzly Bears is the only card in hand, so it is discarded unasked.

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(discarded);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == mangler);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
    }
}
