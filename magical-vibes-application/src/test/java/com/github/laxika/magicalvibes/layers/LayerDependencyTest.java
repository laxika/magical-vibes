package com.github.laxika.magicalvibes.layers;

import com.github.laxika.magicalvibes.cards.a.AccordersShield;
import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.a.AshayaSoulOfTheWild;
import com.github.laxika.magicalvibes.cards.b.BlanketOfNight;
import com.github.laxika.magicalvibes.cards.b.BloodMoon;
import com.github.laxika.magicalvibes.cards.e.EnchantedEvening;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MarchOfTheMachines;
import com.github.laxika.magicalvibes.cards.n.NaturesRevolt;
import com.github.laxika.magicalvibes.cards.o.Opalescence;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.SongOfTheDryads;
import com.github.laxika.magicalvibes.cards.s.StarfieldOfNyx;
import com.github.laxika.magicalvibes.cards.x.Xenograft;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.LosesAllAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * CR 613.8 dependency: within one layer, an effect applies after the effects it depends on,
 * regardless of timestamps; the effects of a dependency loop apply in timestamp order (CR 613.8b).
 * Companion acceptance suite to {@code SevenLayerTest}, whose within-layer ordering tests are
 * timestamp-based and must all stay green alongside these.
 *
 * <p>Setups follow the SevenLayerTest timestamp convention: a permanent's timestamp is its
 * battlefield insertion order; floating effects are stamped on insertion. Synthetic ad-hoc
 * {@link Card}s stand in for effect combinations the card pool cannot produce (an Urborg-style
 * ability-granting land).
 */
@CardUsed({AccordersShield.class, BloodMoon.class, Forest.class, GrizzlyBears.class, MarchOfTheMachines.class,
        NaturesRevolt.class, Ornithopter.class, SongOfTheDryads.class, Xenograft.class})
class LayerDependencyTest extends BaseCardTest {

    private Permanent addPermanent(Player player, Card card) {
        card.setOwnerId(player.getId());
        Permanent perm = new Permanent(card);
        gd.playerBattlefields.get(player.getId()).add(perm);
        return perm;
    }

    private static Card creature(String name, int power, int toughness, CardSubtype... subtypes) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost("{1}");
        card.setColor(CardColor.GREEN);
        card.setPower(power);
        card.setToughness(toughness);
        card.setSubtypes(List.of(subtypes));
        return card;
    }

    private static Card artifact(String name, String manaCost) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ARTIFACT);
        card.setManaCost(manaCost);
        return card;
    }

    /** Urborg-style nonbasic land: "Each land is a Swamp in addition to its other land types." */
    private static Card swampGrantingLand(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.LAND);
        card.addStaticEffect(new GrantSubtypeEffect(CardSubtype.SWAMP,
                Subjects.otherPermanents(), false, new PermanentIsLandPredicate()));
        return card;
    }

    /** Nonbasic land lord: "Creatures you control get +1/+1 and have flying." */
    private static Card boostGrantingLand(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.LAND);
        card.addStaticEffect(new StaticBoostEffect(1, 1, Set.of(Keyword.FLYING),
                Subjects.otherCreaturesYouControl()));
        return card;
    }

    private void addLoseAllFloatingEffect(Player controller, Permanent target) {
        gd.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(), "Test Lose All",
                null, controller.getId(),
                new LosesAllAbilitiesEffect(Subjects.target(), Duration.UNTIL_END_OF_TURN),
                target.getId(), null, null, Duration.UNTIL_END_OF_TURN, 0));
    }

    // ===== layer 4: applicability dependency (what the effect applies to) =====

    @Test
    @DisplayName("Xenograft's earlier-timestamp type grant applies to an artifact a later March of the Machines animates")
    void xenograftGrantDependsOnLaterMarchAnimation() {
        Permanent xenograft = addPermanent(player1, new Xenograft());
        xenograft.setChosenSubtype(CardSubtype.GOBLIN);
        Permanent relic = addPermanent(player1, artifact("Test Relic", "{3}"));
        addPermanent(player1, new MarchOfTheMachines());

        // Xenograft's "creatures you control" set depends on March making the artifact a
        // creature in the same layer (CR 613.8) — the earlier timestamp does not matter.
        var bonus = gqs.computeStaticBonus(gd, relic);
        assertThat(bonus.grantedSubtypes()).contains(CardSubtype.GOBLIN);
        assertThat(gqs.getEffectivePower(gd, relic)).isEqualTo(3); // MV base P/T, sanity
    }

    @Test
    @DisplayName("Starfield of Nyx's enchantment count waits for a later Enchanted Evening that makes other permanents enchantments")
    @CardUsed({StarfieldOfNyx.class, EnchantedEvening.class, AirElemental.class})
    void starfieldCountDependsOnLaterEnchantedEvening() {
        addPermanent(player1, new StarfieldOfNyx());
        Permanent elemental = addPermanent(player1, new AirElemental());
        addPermanent(player1, new AirElemental());
        addPermanent(player1, new AirElemental());
        Permanent evening = addPermanent(player1, new EnchantedEvening());

        // Enchanted Evening changes what Starfield's ability applies to, so it applies first in layer 4 (CR 613.8):
        // Starfield, Evening and three Air Elementals are five enchantments, each with mana value 5.
        assertThat(gqs.isCreature(gd, evening)).isTrue();
        assertThat(gqs.getEffectivePower(gd, evening)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, elemental)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, elemental)).isEqualTo(5);
    }

    @Test
    @DisplayName("Sanity: with Enchanted Evening making only four enchantments, Starfield of Nyx animates nothing")
    @CardUsed({StarfieldOfNyx.class, EnchantedEvening.class, AirElemental.class})
    void starfieldBelowCountWithEnchantedEvening() {
        addPermanent(player1, new StarfieldOfNyx());
        Permanent elemental = addPermanent(player1, new AirElemental());
        addPermanent(player1, new AirElemental());
        Permanent evening = addPermanent(player1, new EnchantedEvening());

        assertThat(gqs.isCreature(gd, evening)).isFalse();
        assertThat(gqs.getEffectivePower(gd, elemental)).isEqualTo(4);
    }

    @Test
    @DisplayName("Sanity: Xenograft entering after March grants the type in plain timestamp order")
    void xenograftAfterMarchGrantsType() {
        Permanent relic = addPermanent(player1, artifact("Test Relic", "{3}"));
        addPermanent(player1, new MarchOfTheMachines());
        Permanent xenograft = addPermanent(player1, new Xenograft());
        xenograft.setChosenSubtype(CardSubtype.GOBLIN);

        assertThat(gqs.computeStaticBonus(gd, relic).grantedSubtypes()).contains(CardSubtype.GOBLIN);
    }

    // ===== layer 4: existence dependency (Blood Moon vs an Urborg-style land) =====

    @Test
    @DisplayName("Sanity: the Urborg-style land grants Swamp to other lands without Blood Moon")
    void swampGrantingLandGrantsWithoutBloodMoon() {
        addPermanent(player1, swampGrantingLand("Test Tomb"));
        Permanent forest = addPermanent(player1, new Forest());

        assertThat(gqs.computeStaticBonus(gd, forest).grantedSubtypes()).contains(CardSubtype.SWAMP);
    }

    @Test
    @DisplayName("A later Blood Moon strips the Urborg-style land's grant: no land is a Swamp (existence dependency)")
    void swampGrantDependsOnLaterBloodMoon() {
        addPermanent(player1, swampGrantingLand("Test Tomb"));
        Permanent forest = addPermanent(player1, new Forest());
        addPermanent(player2, new BloodMoon());

        // The grant exists only while its source keeps its printed abilities; Blood Moon's
        // land-type set removes them (CR 305.7) as part of layer 4, so the grant depends on
        // Blood Moon and applies after it — when it no longer exists. The basic Forest
        // (untouched by Blood Moon) must not become a Swamp either.
        assertThat(gqs.computeStaticBonus(gd, forest).grantedSubtypes()).doesNotContain(CardSubtype.SWAMP);
    }

    @Test
    @DisplayName("An Urborg-style land entering after Blood Moon grants nothing either")
    void swampGrantingLandEnteringAfterBloodMoonIsStripped() {
        addPermanent(player2, new BloodMoon());
        addPermanent(player1, swampGrantingLand("Test Tomb"));
        Permanent forest = addPermanent(player1, new Forest());

        assertThat(gqs.computeStaticBonus(gd, forest).grantedSubtypes()).doesNotContain(CardSubtype.SWAMP);
    }

    // ===== CR 305.7 across layers: a Blood Mooned land's later-layer statics stop existing =====

    @Test
    @DisplayName("A land granting +1/+1 and flying stops granting once Blood Moon sets its land type")
    void bloodMoonedLandStopsGrantingBoostAndKeyword() {
        addPermanent(player1, boostGrantingLand("Test Aerie"));
        Permanent bears = addPermanent(player1, new GrizzlyBears());
        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isTrue(); // sanity
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3); // sanity

        addPermanent(player2, new BloodMoon());

        // The land's printed ability is removed in layer 4 (CR 305.7): its layer-6 keyword
        // grant and its layer-7c boost both stop applying.
        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isFalse();
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("The granting land entering after Blood Moon grants nothing either")
    void boostGrantingLandEnteringAfterBloodMoonIsStripped() {
        addPermanent(player2, new BloodMoon());
        addPermanent(player1, boostGrantingLand("Test Aerie"));
        Permanent bears = addPermanent(player1, new GrizzlyBears());

        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isFalse();
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
    }

    // ===== layer 6: existence dependency (lose-all on a lord kills its grant) =====

    @Test
    @DisplayName("A lose-all on a lord strips its grant from other creatures even with a later timestamp")
    void loseAllOnLordStripsGrantRegardlessOfTimestamps() {
        Card lordCard = creature("Test Lord", 2, 2, CardSubtype.HUMAN);
        lordCard.addStaticEffect(new StaticBoostEffect(1, 1, Set.of(Keyword.FLYING),
                Subjects.otherCreaturesYouControl()));
        Permanent lord = addPermanent(player1, lordCard);
        Permanent bears = addPermanent(player1, new GrizzlyBears());
        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isTrue(); // sanity

        addLoseAllFloatingEffect(player2, lord);

        // The lord's grant exists only while the lord has the ability; the lose-all removes it
        // in the same layer, so the grant depends on the lose-all and applies after it (when it
        // no longer exists) even though the lose-all has the LATER timestamp — unlike a grant
        // TO the stripped creature, which is timestamp-ordered (Humility doctrine, pinned by
        // SevenLayerTest's keywordGrantAfterLoseAllApplies).
        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isFalse();
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2); // the 7c boost is gone too
        assertThat(gqs.computeStaticBonus(gd, lord).losesAllAbilities()).isTrue(); // sanity
    }

    @Test
    @DisplayName("Mutually dependent subtype grants fall back to timestamp order and terminate")
    void dependencyLoopFallsBackToTimestampOrder() {
        Permanent goblin = addPermanent(player1, creature("Test Goblin", 1, 1, CardSubtype.GOBLIN));
        Permanent elf = addPermanent(player1, creature("Test Elf", 1, 1, CardSubtype.ELF));

        Card goblinsAreElves = new Card();
        goblinsAreElves.setName("Goblins Are Elves");
        goblinsAreElves.setType(CardType.ENCHANTMENT);
        goblinsAreElves.addStaticEffect(new GrantSubtypeEffect(CardSubtype.ELF,
                Subjects.otherCreatures(), false, new PermanentHasAnySubtypePredicate(Set.of(CardSubtype.GOBLIN))));
        addPermanent(player1, goblinsAreElves);

        Card elvesAreGoblins = new Card();
        elvesAreGoblins.setName("Elves Are Goblins");
        elvesAreGoblins.setType(CardType.ENCHANTMENT);
        elvesAreGoblins.addStaticEffect(new GrantSubtypeEffect(CardSubtype.GOBLIN,
                Subjects.otherCreatures(), false, new PermanentHasAnySubtypePredicate(Set.of(CardSubtype.ELF))));
        addPermanent(player1, elvesAreGoblins);

        // Each grant changes what the other applies to — a dependency loop. CR 613.8b ignores
        // the dependencies: timestamp order applies "Goblins are Elves" first (the Goblin
        // gains ELF), then "Elves are Goblins" hits both.
        assertThat(gqs.computeStaticBonus(gd, goblin).grantedSubtypes()).contains(CardSubtype.ELF);
        assertThat(gqs.computeStaticBonus(gd, elf).grantedSubtypes()).contains(CardSubtype.GOBLIN);
    }

    @Test
    @DisplayName("An earlier effect that waits for a dependency loop applies after the whole loop")
    void effectWaitingForALoopAppliesAfterIt() {
        Permanent goblin = addPermanent(player1, creature("Test Goblin", 1, 1, CardSubtype.GOBLIN));
        Permanent elf = addPermanent(player1, creature("Test Elf", 1, 1, CardSubtype.ELF));

        Card goblinsAreMerfolk = new Card();
        goblinsAreMerfolk.setName("Goblins Are Merfolk");
        goblinsAreMerfolk.setType(CardType.ENCHANTMENT);
        goblinsAreMerfolk.addStaticEffect(new GrantSubtypeEffect(CardSubtype.MERFOLK,
                Subjects.otherCreatures(), false, new PermanentHasAnySubtypePredicate(Set.of(CardSubtype.GOBLIN))));
        addPermanent(player1, goblinsAreMerfolk);

        Card goblinsAreElves = new Card();
        goblinsAreElves.setName("Goblins Are Elves");
        goblinsAreElves.setType(CardType.ENCHANTMENT);
        goblinsAreElves.addStaticEffect(new GrantSubtypeEffect(CardSubtype.ELF,
                Subjects.otherCreatures(), false, new PermanentHasAnySubtypePredicate(Set.of(CardSubtype.GOBLIN))));
        addPermanent(player1, goblinsAreElves);

        Card elvesAreGoblins = new Card();
        elvesAreGoblins.setName("Elves Are Goblins");
        elvesAreGoblins.setType(CardType.ENCHANTMENT);
        elvesAreGoblins.addStaticEffect(new GrantSubtypeEffect(CardSubtype.GOBLIN,
                Subjects.otherCreatures(), false, new PermanentHasAnySubtypePredicate(Set.of(CardSubtype.ELF))));
        addPermanent(player1, elvesAreGoblins);

        // The two later grants form a loop. "Goblins are Merfolk" depends on "Elves are Goblins" (it would make the
        // Elf a Goblin), but neither loop member depends on it: it is not in the loop, and although it has the
        // earliest timestamp it waits until the loop has applied (CR 613.8b), so the Elf is a Merfolk too.
        assertThat(gqs.computeStaticBonus(gd, goblin).grantedSubtypes()).contains(CardSubtype.MERFOLK);
        assertThat(gqs.computeStaticBonus(gd, elf).grantedSubtypes()).contains(CardSubtype.MERFOLK);
    }

    @Test
    @DisplayName("Every Equipment attached to one creature grants its keyword and boost")
    void severalEquipmentOnOneCreatureAllApply() {
        Permanent bears = addPermanent(player1, new GrizzlyBears());
        for (int i = 0; i < 4; i++) {
            addPermanent(player1, new AccordersShield()).setAttachedTo(bears.getId());
        }

        assertThat(gqs.hasKeyword(gd, bears, Keyword.VIGILANCE)).isTrue();
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(14);
    }

    @Test
    @DisplayName("A later lose-all on one of several Equipment strips that Equipment's grant only (existence dependency)")
    void loseAllOnOneOfSeveralEquipmentStripsOnlyItsGrant() {
        Permanent bears = addPermanent(player1, new GrizzlyBears());
        addPermanent(player1, new AccordersShield()).setAttachedTo(bears.getId());
        Card wings = artifact("Test Wings", "{1}");
        wings.addStaticEffect(new GrantKeywordEffect(Keyword.FLYING, Subjects.attachedCreature()));
        Permanent wingsPermanent = addPermanent(player1, wings);
        wingsPermanent.setAttachedTo(bears.getId());
        addPermanent(player1, new AccordersShield()).setAttachedTo(bears.getId());
        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isTrue(); // sanity

        addLoseAllFloatingEffect(player2, wingsPermanent);

        // The flying grant exists only while the Equipment has the ability, so it applies after
        // the later lose-all and grants nothing; the Shields' grants are independent of it.
        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.VIGILANCE)).isTrue();
    }

    /** An Equipment with no abilities of its own. */
    private static Card plainEquipment() {
        Card card = artifact("Test Gear", "{1}");
        card.setSubtypes(List.of(CardSubtype.EQUIPMENT));
        return card;
    }

    /** Rune-style Aura: "As long as enchanted permanent is an Equipment, it has 'Equipped creature gets +1/+1 and has trample.'" */
    private static Card equipmentAbilityGrantingAura() {
        Card card = new Card();
        card.setName("Test Rune");
        card.setType(CardType.ENCHANTMENT);
        card.setSubtypes(List.of(CardSubtype.AURA));
        card.addStaticEffect(new GrantEffectEffect(
                new StaticBoostEffect(1, 1, Set.of(Keyword.TRAMPLE), Subjects.attachedCreature()),
                Subjects.attached(), new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT)));
        return card;
    }

    @Test
    @DisplayName("An ability an Aura grants an Equipment boosts and grants trample to the equipped creature")
    void grantedEquipmentAbilityAppliesToEquippedCreature() {
        Permanent bears = addPermanent(player1, new GrizzlyBears());
        Permanent gear = addPermanent(player1, plainEquipment());
        gear.setAttachedTo(bears.getId());
        addPermanent(player1, equipmentAbilityGrantingAura()).setAttachedTo(gear.getId());

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("A later lose-all on the Equipment removes the granted ability's boost and its trample (existence dependency)")
    void laterLoseAllOnEquipmentRemovesGrantedAbilityEntirely() {
        Permanent bears = addPermanent(player1, new GrizzlyBears());
        Permanent gear = addPermanent(player1, plainEquipment());
        gear.setAttachedTo(bears.getId());
        addPermanent(player1, equipmentAbilityGrantingAura()).setAttachedTo(gear.getId());

        addLoseAllFloatingEffect(player2, gear);

        // The Equipment gained the ability, then lost it (CR 613.7). The ability's own layer-6
        // trample grant exists only while the Equipment has it, so it waits for the removal
        // (CR 613.8a) and grants nothing, just as its 7c boost does.
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("An Equipment that lost all abilities before the Aura's grant still gains the ability")
    void earlierLoseAllOnEquipmentKeepsLaterGrantedAbility() {
        Permanent bears = addPermanent(player1, new GrizzlyBears());
        Permanent gear = addPermanent(player1, plainEquipment());
        gear.setAttachedTo(bears.getId());
        addLoseAllFloatingEffect(player2, gear);
        addPermanent(player1, equipmentAbilityGrantingAura()).setAttachedTo(gear.getId());

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("A later lose-all on the equipped creature removes the granted trample but not the boost")
    void laterLoseAllOnEquippedCreatureRemovesOnlyTrample() {
        Permanent bears = addPermanent(player1, new GrizzlyBears());
        Permanent gear = addPermanent(player1, plainEquipment());
        gear.setAttachedTo(bears.getId());
        addPermanent(player1, equipmentAbilityGrantingAura()).setAttachedTo(gear.getId());

        addLoseAllFloatingEffect(player2, bears);

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.TRAMPLE)).isFalse();
    }

    /**
     * Applying Ashaya's land grant makes Ashaya a land, so "each land is a Swamp" depends on it from the start, and the
     * grant depends on Opalescence, which adds creatures to it (CR 613.8a): Opalescence, Ashaya, Blanket of Night.
     */
    @Test
    @DisplayName("A chain of layer-4 dependencies applies in dependency order whatever the timestamps")
    void chainOfTypeDependenciesIgnoresTimestamps() {
        for (List<Integer> order : List.of(List.of(0, 1, 2), List.of(0, 2, 1), List.of(1, 0, 2),
                List.of(1, 2, 0), List.of(2, 0, 1), List.of(2, 1, 0))) {
            gd.playerBattlefields.get(player1.getId()).clear();
            List<Card> cards = List.of(new BlanketOfNight(), new Opalescence(), new AshayaSoulOfTheWild());
            Permanent blanket = null;
            for (int index : order) {
                Permanent added = harness.addToBattlefieldAndReturn(player1, cards.get(index));
                blanket = index == 0 ? added : blanket;
            }

            assertThat(gqs.effectiveBasicLandTypes(gd, blanket)).as("entry order %s", order)
                    .containsExactlyInAnyOrder(CardSubtype.FOREST, CardSubtype.SWAMP);
        }
    }

    @Test
    @DisplayName("An earlier effect on all lands is lost with its permanent becoming a Forest land: no land is a creature")
    void becomingABasicLandTakesTheAbilityBeforeItApplies() {
        Permanent revolt = addPermanent(player1, new NaturesRevolt());
        Permanent forest = addPermanent(player1, new Forest());
        addPermanent(player1, new SongOfTheDryads()).setAttachedTo(revolt.getId());

        assertThat(gqs.getEffectiveSubtypes(gd, revolt)).contains(CardSubtype.FOREST);
        assertThat(gqs.isCreature(gd, forest)).isFalse();
        assertThat(gqs.isCreature(gd, revolt)).isFalse();
    }

    @Test
    @DisplayName("Another permanent becoming a Forest land leaves an earlier effect on all lands alone, which animates it too")
    void becomingABasicLandLeavesOtherAbilitiesAlone() {
        addPermanent(player1, new NaturesRevolt());
        Permanent forest = addPermanent(player1, new Forest());
        Permanent ornithopter = addPermanent(player1, new Ornithopter());
        addPermanent(player1, new SongOfTheDryads()).setAttachedTo(ornithopter.getId());

        assertThat(gqs.isCreature(gd, forest)).isTrue();
        assertThat(gqs.isCreature(gd, ornithopter)).isTrue();
        assertThat(gqs.getEffectivePower(gd, ornithopter)).isEqualTo(2);
    }
}
