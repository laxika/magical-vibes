package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.b.BogbrewWitch;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LodestoneGolem;
import com.github.laxika.magicalvibes.cards.s.SandstoneOracle;
import com.github.laxika.magicalvibes.cards.s.ScreamPuff;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({HogaakArisenNecropolis.class, GrizzlyBears.class, Shock.class, LodestoneGolem.class, ScreamPuff.class,
        BogbrewWitch.class, SandstoneOracle.class})
class HogaakArisenNecropolisTest extends BaseCardTest {

    @Test
    @DisplayName("Hogaak cannot be cast with mana alone")
    void cannotBeCastWithManaAlone() {
        harness.setHand(player1, List.of(new HogaakArisenNecropolis()));
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Hogaak can be cast from hand with Convoke and Delve")
    void castsFromHandWithConvokeAndDelve() {
        List<Card> graveyard = List.of(
                new Shock(), new Shock(), new Shock(), new Shock(), new Shock());
        harness.setGraveyard(player1, graveyard);
        Permanent firstCreature = addCreatureReady(player1, new GrizzlyBears());
        Permanent secondCreature = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new HogaakArisenNecropolis()));

        gs.playCard(gd, player1, CastRequest.forCard(0)
                .convokeCreatureIds(List.of(firstCreature.getId(), secondCreature.getId()))
                .pay(CostPayment.graveyardCards(CostKey.additional(0), List.of(0, 1, 2, 3, 4))).build());

        assertThat(firstCreature.isTapped()).isTrue();
        assertThat(secondCreature.isTapped()).isTrue();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() instanceof HogaakArisenNecropolis);
    }

    @Test
    @DisplayName("Hogaak can be cast from the graveyard with Convoke and Delve")
    void castsFromGraveyardWithConvokeAndDelve() {
        List<Card> graveyard = List.of(
                new HogaakArisenNecropolis(), new Shock(), new Shock(), new Shock(), new Shock(), new Shock());
        harness.setGraveyard(player1, graveyard);
        Permanent firstCreature = addCreatureReady(player1, new GrizzlyBears());
        Permanent secondCreature = addCreatureReady(player1, new GrizzlyBears());

        gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).damageAssignments(Map.of())
                .convokeCreatureIds(List.of(firstCreature.getId(), secondCreature.getId()))
                .pay(CostPayment.graveyardCards(CostKey.additional(0), List.of(1, 2, 3, 4, 5))).build());

        assertThat(firstCreature.isTapped()).isTrue();
        assertThat(secondCreature.isTapped()).isTrue();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .containsExactlyInAnyOrderElementsOf(graveyard.subList(1, 6));

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() instanceof HogaakArisenNecropolis);
    }

    @Test
    @DisplayName("Convoke and Delve together pay a Hogaak that Lodestone Golem makes cost more")
    void convokeAndDelvePayAnIncreasedCost() {
        harness.setGraveyard(player1, List.of(new Shock(), new Shock(), new Shock()));
        List<Permanent> creatures = List.of(addCreatureReady(player1, new LodestoneGolem()),
                addCreatureReady(player1, new GrizzlyBears()), addCreatureReady(player1, new ScreamPuff()),
                addCreatureReady(player1, new BogbrewWitch()), addCreatureReady(player1, new SandstoneOracle()));
        harness.setHand(player1, List.of(new HogaakArisenNecropolis()));

        gs.playCard(gd, player1, CastRequest.forCard(0)
                .convokeCreatureIds(creatures.stream().map(Permanent::getId).toList())
                .pay(CostPayment.graveyardCards(CostKey.additional(0), List.of(0, 1, 2))).build());

        assertThat(creatures).allMatch(Permanent::isTapped);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Hogaak, Arisen Necropolis");
    }

    @Test
    void cannotSpendManaAlongsideConvoke() {
        harness.setHand(player1, List.of(new HogaakArisenNecropolis()));
        Permanent first = addCreatureReady(player1, new GrizzlyBears());
        Permanent second = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0)
                .convokeCreatureIds(List.of(first.getId(), second.getId())).build()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void cannotUseFloatingManaForHybridSymbols() {
        harness.setHand(player1, List.of(new HogaakArisenNecropolis()));
        harness.setGraveyard(player1, List.of(new Shock(), new Shock(), new Shock(), new Shock(), new Shock()));
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0)
                .convokeCreatureIds(List.of(creature.getId()))
                .pay(CostPayment.graveyardCards(CostKey.additional(0), List.of(0, 1, 2, 3, 4)))
                .build()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void castsWithConvokeAloneUsingSummoningSickCreatures() {
        harness.setHand(player1, List.of(new HogaakArisenNecropolis()));
        List<Permanent> creatures = IntStream.range(0, 7)
                .mapToObj(i -> addCreatureReady(player1, new GrizzlyBears())).toList();
        creatures.forEach(creature -> creature.setSummoningSick(true));

        gs.playCard(gd, player1, CastRequest.forCard(0)
                .convokeCreatureIds(creatures.stream().map(Permanent::getId).toList()).build());
        assertThat(creatures).allMatch(Permanent::isTapped);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Hogaak, Arisen Necropolis");
    }

    @Test
    void floatingManaDoesNotPreventGraveyardConvoke() {
        harness.setGraveyard(player1, List.of(new HogaakArisenNecropolis()));
        List<Permanent> creatures = IntStream.range(0, 7)
                .mapToObj(i -> addCreatureReady(player1, new GrizzlyBears())).toList();
        harness.addMana(player1, ManaColor.GREEN, 7);

        gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).damageAssignments(Map.of())
                .convokeCreatureIds(creatures.stream().map(Permanent::getId).toList())
                .build());

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(7);
        assertThat(creatures).allMatch(Permanent::isTapped);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Hogaak, Arisen Necropolis");
    }

    @Test
    void cannotExileTheHogaakBeingCastForDelve() {
        harness.setGraveyard(player1, List.of(new HogaakArisenNecropolis(),
                new Shock(), new Shock(), new Shock(), new Shock()));
        Permanent first = addCreatureReady(player1, new GrizzlyBears());
        Permanent second = addCreatureReady(player1, new GrizzlyBears());

        assertThatThrownBy(() -> gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).damageAssignments(Map.of())
                .convokeCreatureIds(List.of(first.getId(), second.getId()))
                .pay(CostPayment.graveyardCards(CostKey.additional(0), List.of(0, 1, 2, 3, 4))).build()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void graveyardPermissionDoesNotGrantInstantTiming() {
        harness.setGraveyard(player1, List.of(new HogaakArisenNecropolis()));
        List<Permanent> creatures = IntStream.range(0, 7)
                .mapToObj(i -> addCreatureReady(player1, new GrizzlyBears())).toList();
        harness.forceStep(TurnStep.UPKEEP);

        assertThatThrownBy(() -> gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).damageAssignments(Map.of())
                .convokeCreatureIds(creatures.stream().map(Permanent::getId).toList())
                .build()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void tramplesOverABear() {
        addCreatureReady(player1, new HogaakArisenNecropolis());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();
        harness.handleCombatDamageAssigned(player1, 0, Map.of(blocker.getId(), 2, player2.getId(), 6));

        harness.assertLife(player2, 14);
        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(blocker);
        harness.assertOnBattlefield(player1, "Hogaak, Arisen Necropolis");
    }
}
