package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.InCopies.Treatment;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.TributeEffect;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StateCopierTest {

    @Nested
    @DisplayName("A copy of a game")
    class OfAGame {

        private final UUID playerId = UUID.randomUUID();
        private final GameData game = new GameData(UUID.randomUUID(), "game", playerId, "player");
        private final Permanent creature = new Permanent(new Card());
        private final StackEntry spell = new StackEntry(new Card(), playerId);

        @BeforeEach
        void startGame() {
            game.playerIds.add(playerId);
            game.playerBattlefields.put(playerId, game.newBattlefieldList());
            game.playerBattlefields.get(playerId).add(creature);
        }

        @Test
        @DisplayName("has one copy of a stack entry that is on the stack, resolving and set aside")
        void oneCopyOfAnEntryParkedInSeveralPlaces() {
            StackEntry outer = new StackEntry(new Card(), playerId);
            game.stack.add(spell);
            game.pendingEffectResolutionEntry = spell;
            game.parkedOuterResolutions.push(new GameData.ParkedResolution(outer, 1, spell));

            GameData copy = game.simulationCopy();

            StackEntry copied = copy.stack.getFirst();
            assertThat(copied).isNotSameAs(spell);
            assertThat(copy.pendingEffectResolutionEntry).isSameAs(copied);
            assertThat(copy.parkedOuterResolutions.getFirst().nested()).isSameAs(copied);
            assertThat(copy.parkedOuterResolutions.getFirst().entry()).isNotSameAs(outer).isNotSameAs(copied);
        }

        @Test
        @DisplayName("has one copy of a permanent that is on the battlefield and in the question being asked")
        void oneCopyOfAPermanentInAnInteraction() {
            Permanent entering = new Permanent(new Card());
            BattlefieldEntryRequest request = new BattlefieldEntryRequest(playerId, entering, Set.of(),
                    List.of(creature), 0, false, List.of());
            game.interaction.setPendingAuraEntryRequest(request);

            GameData copy = game.simulationCopy();

            BattlefieldEntryRequest copied = copy.interaction.consumePendingAuraEntryRequest();
            assertThat(copied.permanent()).isNotSameAs(entering);
            assertThat(copied.simultaneouslyEntered().getFirst())
                    .isNotSameAs(creature)
                    .isSameAs(copy.playerBattlefields.get(playerId).getFirst());
        }

        @Test
        @DisplayName("keeps a snapshot of a permanent apart from the permanent on the battlefield")
        void snapshotsStaySnapshots() {
            spell.setSourcePermanentSnapshot(new Permanent(creature));
            game.stack.add(spell);
            creature.tap();

            GameData copy = game.simulationCopy();

            Permanent copiedSnapshot = copy.stack.getFirst().getSourcePermanentSnapshot();
            assertThat(copiedSnapshot).isNotSameAs(copy.playerBattlefields.get(playerId).getFirst());
            assertThat(copiedSnapshot.isTapped()).isFalse();
            assertThat(copy.playerBattlefields.get(playerId).getFirst().isTapped()).isTrue();
        }

        @Test
        @DisplayName("keeps its stack as it is instead of putting the entries on it anew")
        void entriesAreNotPutOnTheStackAnew() {
            game.stack.add(spell);
            spell.setPutDuringResolution(true);

            assertThat(game.simulationCopy().stack.getFirst().isPutDuringResolution()).isTrue();
        }

        @Test
        @DisplayName("has battlefields of its own that still stamp the permanents entering them")
        void battlefieldsAreTheCopysOwn() {
            GameData copy = game.simulationCopy();
            Permanent entering = new Permanent(new Card());
            copy.playerBattlefields.get(playerId).add(entering);

            assertThat(entering.getTimestamp()).isEqualTo(copy.timestampCounter).isPositive();
            assertThat(game.playerBattlefields.get(playerId)).containsExactly(creature);
        }
    }

    @Nested
    @DisplayName("Values are copied by their type")
    class ByType {

        @Test
        @DisplayName("A collection is copied as the kind of collection it is")
        void collectionsKeepTheirKind() {
            Holder holder = new Holder(UUID.randomUUID());
            holder.names = Collections.synchronizedList(new ArrayList<>(List.of("a", "b")));
            holder.counters = new EnumMap<>(Map.of(CounterType.CHARGE, 2));
            holder.byObject = new IdentityHashMap<>();
            holder.concurrent = new ConcurrentHashMap<>(Map.of("a", 1));
            holder.queue.add("next");

            Holder copy = StateCopier.copyOf(holder);

            assertThat(copy).isNotSameAs(holder);
            assertThat(copy.id).isEqualTo(holder.id);
            assertThat(copy.names).isNotSameAs(holder.names).hasSameClassAs(holder.names).containsExactly("a", "b");
            assertThat(copy.counters).isNotSameAs(holder.counters).isInstanceOf(EnumMap.class).isEqualTo(holder.counters);
            assertThat(copy.byObject).isNotSameAs(holder.byObject).isInstanceOf(IdentityHashMap.class);
            assertThat(copy.concurrent).isNotSameAs(holder.concurrent).isInstanceOf(ConcurrentHashMap.class)
                    .isEqualTo(holder.concurrent);
            assertThat(copy.queue).isNotSameAs(holder.queue).containsExactly("next");
        }

        @Test
        @DisplayName("One collection reached twice is one collection in the copy")
        void collectionsKeepTheirIdentity() {
            Holder holder = new Holder(UUID.randomUUID());
            holder.names = new ArrayList<>(List.of("a"));
            holder.sameNames = holder.names;

            Holder copy = StateCopier.copyOf(holder);

            assertThat(copy.sameNames).isSameAs(copy.names).isNotSameAs(holder.names);
        }

        @Test
        @DisplayName("An unchangeable list or a record is shared unless something in it is copied")
        void unchangeableValuesAreShared() {
            Permanent permanent = new Permanent(new Card());
            Holder holder = new Holder(UUID.randomUUID());
            holder.names = List.of("a");
            holder.permanents = List.of(permanent);
            holder.nothingHeld = new Held(null, Optional.empty());
            holder.held = new Held(permanent, Optional.of(permanent));

            Holder copy = StateCopier.copyOf(holder);

            assertThat(copy.names).isSameAs(holder.names);
            assertThat(copy.nothingHeld).isSameAs(holder.nothingHeld);
            assertThat(copy.held.permanent()).isNotSameAs(permanent).isSameAs(copy.permanents.getFirst())
                    .isSameAs(copy.held.optional().orElseThrow());
        }

        @Test
        @DisplayName("A field is shared or left out where it says so")
        void fieldsSayOtherwise() {
            Holder holder = new Holder(UUID.randomUUID());
            holder.shared = new Permanent(new Card());
            holder.leftOut = "set";

            Holder copy = StateCopier.copyOf(holder);

            assertThat(copy.shared).isSameAs(holder.shared);
            assertThat(copy.leftOut).isEqualTo("as made");
        }

        @Test
        @DisplayName("An effect is shared, unless it says it holds state")
        void effectsAreShared() {
            DrawCardEffect plain = new DrawCardEffect(1);
            TributeEffect asking = new TributeEffect(2).forEntry(new BattlefieldEntryRequest(UUID.randomUUID(),
                    new Permanent(new Card()), Set.of(), List.of(), 0, false, List.of()));

            assertThat(StateCopier.copyOf(plain)).isSameAs(plain);
            assertThat(StateCopier.copyOf(asking).entryRequest().permanent())
                    .isNotSameAs(asking.entryRequest().permanent());
        }

        @Test
        @DisplayName("A class that doesn't say how it is copied is refused before any copy")
        void unclassifiedTypesAreRefused() {
            assertThatThrownBy(() -> StateCopier.prepare(HoldsUnclassified.class))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Unclassified").hasMessageContaining("HoldsUnclassified.value");
        }

        @Test
        @DisplayName("A class without a constructor for its final fields is refused before any copy")
        void unmakeableTypesAreRefused() {
            assertThatThrownBy(() -> StateCopier.prepare(Unmakeable.class))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Unmakeable").hasMessageContaining("[id]");
        }
    }

    private record Held(Permanent permanent, Optional<Permanent> optional) {}

    @InCopies(Treatment.COPIED)
    private static final class Holder {
        private final UUID id;
        private final Deque<String> queue = new ArrayDeque<>();
        private List<String> names;
        private List<String> sameNames;
        private List<Permanent> permanents;
        private Map<CounterType, Integer> counters;
        private Map<Permanent, String> byObject;
        private Map<String, Integer> concurrent;
        private Held held;
        private Held nothingHeld;
        @InCopies(value = Treatment.SHARED, why = "Under test.")
        private Permanent shared;
        @InCopies(value = Treatment.LEFT_OUT, why = "Under test.")
        private String leftOut = "as made";

        private Holder(UUID id) {
            this.id = id;
        }
    }

    private static final class Unclassified {
    }

    @InCopies(Treatment.COPIED)
    private static final class HoldsUnclassified {
        private Unclassified value;
    }

    @InCopies(Treatment.COPIED)
    private static final class Unmakeable {
        private final UUID id = UUID.randomUUID();
    }
}
