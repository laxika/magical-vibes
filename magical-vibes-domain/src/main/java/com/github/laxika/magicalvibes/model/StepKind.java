package com.github.laxika.magicalvibes.model;

/**
 * The verb of a resolution step whose outcome a later step of the same resolution may read ("if you do", "that
 * many", "those creatures"). A step of each kind records a {@link StepOutcome} on the stack entry's
 * {@link ResolutionResults}, replacing the outcome of the previous step of that kind, even when nothing happened.
 *
 * <p>What each kind records ({@link StepOutcome#amount()} / {@link StepOutcome#objectIds()} /
 * {@link StepOutcome#playerIds()}):</p>
 * <ul>
 *   <li>{@link #DRAW}, {@link #DISCARD}, {@link #MILL}: the number of cards, those cards, the players they belonged to
 *       (a discard step also how many each player discarded, {@link StepOutcome#amountByPlayer()}; a card discarded
 *       into a library unrevealed counts, but isn't among those cards, CR 701.9c);</li>
 *   <li>{@link #EXILE}, {@link #DESTROY}, {@link #SACRIFICE}: the number of permanents, the permanents by their id as
 *       the step acted on them (a sacrifice made outside a departure: the card's
 *       id), their controllers as the step acted on them (CR 608.2h); a sacrifice step's and a destroy step's
 *       ({@code DestroyTargetPermanentEffect},
 *       {@code DestroyTargetPermanentsWithinTotalManaValueEffect}) {@code DepartureResult}s, those that stayed included,
 *       keep each one's last-known controller, power, toughness and mana value and where it went (whether it died); a
 *       removed permanent's {@link StepOutcome#movedCards()} name the card it became in the zone it went to; an
 *       {@link #EXILE} step that exiles cards from a graveyard, a library or a hand records those cards and their
 *       owners, and how many came from a hand ({@link StepOutcome#fromHand()}) where the step exiles from a hand among
 *       other zones;</li>
 *   <li>{@link #RETURN}: the number of permanents or cards returned, the permanents (to a hand: by their id as the step
 *       acted on them; to the battlefield: the permanent each card became, the exile-and-return-transformed of the
 *       source included; what {@code PutCardsOntoBattlefieldEffect} put there too) or cards (what
 *       {@code PutCardsIntoHandEffect} put into a hand too) or spells (a target spell a return took off the stack: by its
 *       id on the stack), their owners; what went to a hand has its
 *       {@link StepOutcome#movedCards()} there
 *       (read by perpetual riders and a delayed ability about those cards), and a permanent returned to a hand its last-known stats
 *       ({@link StepOutcome#lastKnownPermanents()});</li>
 *   <li>{@link #CREATE_TOKEN}: the number of tokens, the tokens, the players who got them;</li>
 *   <li>{@link #DEAL_DAMAGE}: the total damage dealt, the permanents dealt damage, the players dealt damage;</li>
 *   <li>{@link #GAIN_LIFE}, {@link #LOSE_LIFE}: the total life gained or lost, nothing, the players;</li>
 *   <li>{@link #PUT_COUNTERS}, {@link #REMOVE_COUNTERS}: the number of counters, the permanents, their controllers
 *       (a removal from players, {@code RemoveAllCountersFromTargetPermanentEffect}, adds the players that lost
 *       counters);</li>
 *   <li>{@link #COUNTER_SPELL}, {@link #COPY_SPELL}: 1 when the spell was countered or copied, else 0; a countered
 *       spell's {@link StepOutcome#movedCards()} name the card it became in its graveyard or in exile;</li>
 *   <li>{@link #MANIFEST}: the number of permanents manifested or cloaked, those permanents, their controllers;</li>
 *   <li>{@link #TRANSFORM}: the number of permanents that transformed (or converted), those permanents, their
 *       controllers;</li>
 *   <li>{@link #SEEK}: the number of cards sought ({@code SeekLibraryEffect}, its one card for each of several
 *       filters too, {@code SeekCardsToHandEffect}; a random
 *       library card {@code SeekLibraryEffect.randomWithoutSeeking} takes too), those cards, or the permanents they became
 *       on the battlefield, the seekers; each card's {@link StepOutcome#movedCards()} entry names the hand, graveyard or
 *       exile it went to (a replacement's zone, when one sent it elsewhere), so "it perpetually gets", "manifest it" and
 *       "choose one of them" find it there (digital only);</li>
 *   <li>{@link #CHOOSE}: the number of cards chosen without moving them ({@code ChooseCardEffect}, a revealed-hand
 *       choice that keeps the card in the hand), those cards, their owners, each one's {@link StepOutcome#movedCards()}
 *       entry naming the zone and stay it was chosen in; or of the cards a look-and-choose ({@code LookAtTopCardsEffect},
 *       begun as nothing) put into a hand, unasked or as its pick is answered, each one's entry naming that hand ("if
 *       you didn't put a card into your hand this way", "if it's legendary"); or of a player chosen at random
 *       ({@code ChoosePlayerAtRandomEffect}) or by the controller ({@code ChoosePlayerEffect}), that player; or of
 *       permanents ({@code ChoosePermanentsEffect}): the number chosen, those permanents, their controllers, and
 *       for several choices made one after another who chose what ({@link StepOutcome#choices()}), each made for a
 *       host or player naming it ({@link StepOutcome.Choice#forId()}); or of the
 *       chosen piles of a pile separation ({@code SeparateIntoPilesEffect}): those permanents and their controllers, or
 *       those cards, their owners and each one's {@link StepOutcome#movedCards()} entry;</li>
 *   <li>{@link #CHOOSE_OPTION}: the number of choices made of one of the options a step offered, each of several
 *       players choosing one ({@code ChooseOptionEffect}: "each opponent chooses money, friends, or secrets"), nothing,
 *       the choosers in the order they chose, and who chose which option ({@link StepOutcome#choices()}): "for each
 *       player who chose fame" ({@code Subjects.playersWhoChose(option)}). Its own kind, so a {@link #CHOOSE} of
 *       permanents between it and its readers ("gain control of a creature that player controls") doesn't replace
 *       it;</li>
 *   <li>{@link #CHOOSE_NUMBER}: how many players chose a number secretly ({@code SecretlyChooseNumberEffect}), nothing,
 *       those players, and the number each chose ({@link StepOutcome#amountByPlayer()}, 0 included): "their number"
 *       ({@code AmountThisWay.numberYouChose()}), "each player with the highest number"
 *       ({@code Subjects.playersWithGreatest(CHOOSE_NUMBER)});</li>
 *   <li>{@link #NAME}: the number of card names chosen ({@code ChooseCardNameAtResolutionEffect}, recording as its
 *       choice is answered), nothing, the choosers, and who chose which name ({@link StepOutcome#choices()}, each name
 *       an option): after a run for each player in which each names a card, every player's name, so a later step
 *       compares a card with the name its own player chose ("if the card a player revealed has the name they
 *       chose").</li>
 *   <li>{@link #CHOOSE_APART}: what a {@code ChoosePermanentsEffect} made {@code keptApart()} chose, recorded as its
 *       {@link #CHOOSE} outcome too: the first of two choices of one resolution that a later step reads together ("choose
 *       a creature you control and an opponent", "attach a Curse attached to you to one of your opponents"). Its own
 *       kind, so the second choice's {@link #CHOOSE} doesn't replace it: {@code Subjects.thisWay(CHOOSE_APART)} is the
 *       first choice and {@code thisWay(CHOOSE)} / {@code playersThisWay(CHOOSE)} the second. Also the cards named to
 *       discard for an "unless" ransom paid together, which leaves the {@link #CHOOSE} step to the branch;</li>
 *   <li>{@link #PUT_INTO_GRAVEYARD}: the number of exiled cards put into a graveyard ({@code
 *       PutExiledCardsIntoOwnersGraveyardEffect}; a card a replacement sent elsewhere is not counted), or the cards a
 *       surveil put into its graveyard ({@code SurveilEffect}, named by {@code cardsThisWay(PUT_INTO_GRAVEYARD)}),
 *       those cards, their owners;</li>
 *   <li>{@link #REVEAL}: the number of cards revealed from the top of libraries
 *       ({@code RevealTopCardOfLibraryEffect}, {@code RevealCardsFromTopUntilEffect}, the reveal form of
 *       {@code LookAtTopCardsAndMayCastEffect}, recorded before its cast choice) or shown from hands
 *       ({@code RevealCardsFromHandEffect}, a look included, CR 701.20e), those cards, their players, each one's
 *       {@link StepOutcome#movedCards()} entry naming its player's library or hand, which revealing doesn't make it
 *       leave (CR 701.20b);</li>
 *   <li>{@link #SHUFFLE_INTO_LIBRARY}: the number of cards and permanents shuffled into libraries
 *       ({@code EachPlayerShufflesZonesIntoLibraryEffect}; a token counts, though it ceases to exist there, CR 111.7),
 *       the permanents a {@code ShuffleTargetPermanentIntoLibraryEffect} shuffled in (else nothing), each with a
 *       {@link StepOutcome#movedCards()} entry per card of it that went into a library (none for a token), the players
 *       who shuffled some (for {@code ShuffleTargetPermanentIntoLibraryEffect} also an owner whose permanent went
 *       elsewhere instead), and how many were each player's ({@link StepOutcome#amountByPlayer()});</li>
 *   <li>{@link #PAY_MANA}: the total mana paid ({@code EachPlayerPaysAnyManaEffect}), nothing, the players who paid
 *       some, and how much each paid ({@link StepOutcome#amountByPlayer()});</li>
 *   <li>{@link #PAY_ENERGY}, {@link #PAY_LIFE}: the same for a payment of energy or life
 *       ({@code EachPlayerPaysAnyManaEffect} with that resource; a life ransom of {@code UnlessPaysEffect} records
 *       PAY_LIFE too);</li>
 *   <li>{@link #PUT_INTO_LIBRARY}: the number of cards put into libraries on top or on the bottom
 *       ({@code PutCardsIntoLibraryEffect}; the cards a surveil keeps on top, {@code SurveilEffect}, CR 701.25a), those
 *       cards, their owners; {@code PutCardsIntoLibraryEffect}'s cards each with a {@link StepOutcome#movedCards()}
 *       entry naming the library it went to, so "then they put it onto the battlefield" finds it there while it is
 *       still in that library (by its identity: a card that left it is not named, CR 400.7);</li>
 *   <li>{@link #LOOK}: the number of cards a player looked at in libraries
 *       ({@code LookAtTopCardsOfTargetLibraryEffect.lookingAt}, CR 701.20e), those cards, the players whose libraries
 *       they are in, each one's {@link StepOutcome#movedCards()} entry naming that library, which looking doesn't make
 *       it leave (CR 701.20b): "you may put that card on the bottom of that player's library". Only the looker saw
 *       them.</li>
 *   <li>{@link #NOTE}: the number noted ({@code NoteAmountEffect}: "note its power", "note that excess damage"),
 *       nothing, no player; a delayed ability the same resolution makes keeps it ("where X is the noted number",
 *       {@code TemporaryGlobalTriggeredAbility.keepingNotedAmount}).</li>
 *   <li>{@link #GAIN_CONTROL}: the number of permanents whose controller the step changed
 *       ({@code GainControlOfTargetEffect}; one the gaining player already controlled is not counted;
 *       {@code ExchangeControlOfPermanentAndSpellEffect}: the exchanged permanent), the permanents the gaining player
 *       now holds under it ({@code GainControlOfTargetEffect}: also one they already controlled, "untap those
 *       creatures"), the gaining player.</li>
 *   <li>{@link #VOTE}: the number of votes cast ({@code VoteEffect}: an additional vote counts, CR 701.38d), nothing,
 *       the voters in the order they voted, and each vote, who cast it and for what
 *       ({@link StepOutcome#votes()}): "for each [option] vote" ({@code VotesFor}), "if [option] gets more votes"
 *       ({@code VoteResult}).</li>
 *   <li>{@link #CONJURE}: the number of cards conjured into a hand, a library, a graveyard or exile
 *       ({@code ConjureCardsEffect}; a spellbook draft or choice, {@code DraftCardFromSpellbookEffect} and
 *       {@code ConjureCardFromSpellbookToHandEffect}, recording as it is answered), those cards, the player whose zone they went to, each one's
 *       {@link StepOutcome#movedCards()} entry naming the zone it is in after the step (a replacement's zone, when one
 *       sent it elsewhere), so "you may cast it" and "it perpetually gets" find it there (digital only).</li>
 *   <li>{@link #TAP}: the number of permanents the step tapped ({@code TapPermanentsEffect}; one already tapped, or
 *       one that can't become tapped, is not counted), those permanents, their controllers: "for each creature tapped
 *       this way", "each of those Vampires".</li>
 *   <li>{@link #GOAD}: the number of creatures the step goaded ({@code GoadTargetCreatureUntilNextTurnEffect}; one the
 *       same player already goaded doesn't count, CR 701.15d), those creatures, their controllers: "for each creature goaded this
 *       way".</li>
 *   <li>{@link #TURN_FACE_UP}: the number of face-down permanents the step turned face up
 *       ({@code TurnSourceFaceUpEffect}, never prompting; one that wasn't face down, couldn't be turned face up, or is
 *       an instant or sorcery card revealed and left face down is not counted), those permanents, their controllers:
 *       "turn this creature face up. If you can't" ({@code NotCondition(HappenedThisWay.turnedFaceUp())}).</li>
 *   <li>{@link #SUSPECT}: the number of creatures the step suspected ({@code SuspectEffect}, never prompting; one already
 *       suspected, which can't become suspected again (CR 701.60d), or one that can't become suspected is not counted),
 *       those creatures, their controllers: "you may suspect one of them. If you do"
 *       ({@code HappenedThisWay.suspected()}).</li>
 *   <li>{@link #SEARCH}: the number of cards a library search found ({@code SearchLibraryEffect},
 *       {@code SearchTargetLibraryEffect}, {@code IntuitionEffect}, {@code EachPlayerSearchesLibraryEffect}, the
 *       same-name searches of {@code SearchLibraryForSameNameAsEachPermanentEffect}), those cards, the searching player, each one's
 *       {@link StepOutcome#movedCards()} entry naming the zone the search left it in (a hand, a graveyard, exile, or the
 *       library for a search that keeps it there, revealed or not, CR 701.20b, or whose following step puts it onto the
 *       battlefield: {@code Subjects.returnedThisResolution()} names the permanent). A search that is prevented, finds
 *       nothing or searches an empty library records the searching player and nothing found (CR 701.23a, 701.23b); a card
 *       Opposition Agent exiled instead is not found this way.</li>
 *   <li>{@link #BID}: the high bid once it stands ({@code BidLifeEffect}), nothing, the high bidder: "the high bidder
 *       loses life equal to the high bid" ({@code AmountThisWay(BID)}, {@code playersThisWay(BID)}), "if you win the
 *       bidding" ({@code HappenedThisWay.toAPlayer(BID, SELF)}).</li>
 *   <li>{@link #ATTACH}: the number of Auras, Equipment and Fortifications the step attached to another object or
 *       player ({@code AttachSourceEquipmentToTargetCreatureEffect}, never prompting), those attachments, their
 *       controllers: "if you do" after "you may attach". One it couldn't attach, or one already attached to that
 *       object or player, is not attached this way (CR 701.3b).</li>
 *   <li>{@link #FLIP}: the number of flips the flipping player won, or of coins that came up heads where no player
 *       wins or loses the flips (CR 705.2) ({@code FlipUntilLoseEffect}), nothing, the flipping players: "put a +1/+1
 *       counter on this creature for each flip you won", "if you won five flips this way"; for coins flipped for each
 *       of several objects or players ({@code FlipUntilLoseEffect.forEach}, {@code eachFlips}) also each flip with what
 *       it was for ({@link StepOutcome#flips()}): "destroy each creature whose coin comes up tails"
 *       ({@code Subjects.flippedFor(false)}), "that player" of each lost flip ({@code Subjects.playersFlippedFor(false)}).</li>
 *   <li>{@link #CAST}: the number of spells cast during the resolution (CR 608.2g), those spells' cards, their casters:
 *       a {@code CastCardEffect} step records nothing as it begins, and every spell that becomes cast while the entry
 *       resolves or is paused mid-resolution (CR 601.2i) adds to it, its offer answered (a library cast's choice, an
 *       exile or graveyard offer, the targets and costs that follow) before the next step resolves: "if you don't
 *       cast it" is {@code NotCondition(HappenedThisWay(CAST))}.</li>
 *   <li>{@link #BEHOLD}: 1 when the player beheld (CR 701.4a: revealed a matching card from their hand or chose a
 *       matching permanent they control; {@code BeholdEffect}, recording as its choice is answered), else 0, that card
 *       or permanent's card, the beholder: "you may behold a Dragon. If you do", which counts the object as it was
 *       beheld, whatever happens to it after (CR 701.4b).</li>
 *   <li>{@link #COLLECT_EVIDENCE}: 1 when the player collected evidence (CR 701.59a; {@code CollectEvidenceEffect},
 *       recording as its graveyard choice is answered, or unasked for evidence 0), else 0, the cards exiled, the
 *       collector: "you may collect evidence N. If you do / When you do". Collect evidence 0 exiles nothing and is
 *       still collected; a player who can't reach N can't collect at all (CR 701.59b).</li>
 *   <li>{@link #FORAGE}: 1 when the player foraged (CR 701.61a: exiled three cards from their graveyard or sacrificed
 *       a Food; {@code ForageEffect}, recording once the chosen half is done), else 0, nothing, the forager: "you may
 *       forage. If you do / When you do". The exile or sacrifice it does is its own {@link #EXILE} or
 *       {@link #SACRIFICE} step.</li>
 *   <li>{@link #ABANDON}: 1 when a face-up ongoing scheme was abandoned (CR 701.33b; {@code SacrificeSelfEffect} of a
 *       scheme, never prompting), else 0, that scheme's card, the player who abandoned it: "you may abandon this
 *       scheme. If you do".
 *       A scheme no longer face up can't be abandoned (CR 701.33a).</li>
 * </ul>
 *
 * <p>A later step may read a step only if that step finishes before the next one starts (CR 608.2c): its handler never
 * prompts, pauses by resolving itself again before it changes anything, or pauses at the end of its step with its
 * result recorded by then. The recording handlers: draw, gain and lose life, exile a permanent (also until the source leaves) or each matching permanent
 * ({@code ExileTargetPermanentEffect.all}), exile the source's or
 * the triggering card or target cards from a graveyard ({@code ExileCardsEffect} except where its player
 * chooses at a prompt), exile the top card of a library, a hand or a spell ({@code ExileTargetPlayerHandEffect},
 * {@code ExileTargetSpellEffect}), exile the top cards with the source ({@code ExileTopCardsToSourceEffect}), search
 * for cards to exile with the source ({@code SearchLibraryForCardsToExileWithSourceEffect}: each pick adds to it as it
 * is answered), seek cards ({@code SeekLibraryEffect}, {@code SeekCardsToHandEffect}), conjure cards ({@code ConjureCardsEffect}), put exiled cards into a graveyard, put cards into a hand ({@code PutCardsIntoHandEffect}), note a number, destroy, copy, create a token (also attached to a permanent, {@code CreateTokenAttachedToTargetEffect}, whose choice among triggering creatures adds the token as it is answered), manifest ({@code ManifestDreadEffect}: as its choice is answered), mill and exile the
 * source and return it transformed ({@code ExileSelfAndReturnTransformedEffect}), transform the source
 * ({@code TransformSelfEffect}) (never prompt, or
 * rerun before any change); the self sacrifice ({@code departAsStep}), discard (a hand too, {@code DiscardHandEffect};
 * any number, {@code DiscardAnyNumberEffect}, whose number is chosen by a rerun before any change) and
 * gain control ({@code GainControlOfTargetEffect}, never prompting), sacrifice (their prompts add to the result as they are answered, through {@code GameData.discarded} and
 * {@code DestructionSupport.sacrificeTogether}), the chosen return to hand
 * ({@code ReturnPermanentControlledByPlayerToHandEffect}: its {@code BounceCreature} choice adds the returned
 * permanent; {@code ReturnChosenPermanentsToHandEffect}: its answer adds all of them), put counters (a replacement order answered later adds the rest; proliferate, {@code ProliferateEffect}: each answered
 * proliferate adds the permanents and players it gave counters to) and counter a spell; the chosen hand-card exile ({@code ExileCardFromHandEffect}), the
 * same-name exile ({@code ExileCardsWithSameNameEffect}), the card and random-player choices
 * ({@code ChooseCardEffect}, {@code ChoosePlayerAtRandomEffect}), the revealed-hand choice's exile and keep
 * ({@code ChooseCardsFromTargetHandEffect}), the reveal of
 * the top cards of libraries and from hands ({@code RevealTopCardOfLibraryEffect},
 * {@code RevealCardsFromTopUntilEffect}, {@code RevealCardsFromHandEffect}, never prompting), the look at the top cards
 * of libraries ({@code LookAtTopCardsOfTargetLibraryEffect.lookingAt}, never prompting), the put into libraries
 * ({@code PutCardsIntoLibraryEffect}: it records before its order prompt), the discard of named
 * cards ({@code DiscardCardsEffect}: a replacement's question ends it) and the any-amount payment
 * ({@code EachPlayerPaysAnyManaEffect}: it resolves again at its own index for each answer and adds each payment as it is made),
 * the coin flips ({@code FlipUntilLoseEffect}: it resolves again from its last checkpoint and records after
 * its last flip), the tap ({@code TapPermanentsEffect}: its up-to-N choice adds what it taps as it is answered), the surveil
 * ({@code SurveilEffect}: it records as its choice is answered), the looked-at cards distribution
 * ({@code LookAtTopCardsDistributeEffect}: its exile, begun as nothing, adds the card as its choice is answered), the goad
 * ({@code GoadTargetCreatureUntilNextTurnEffect}, never prompting), the suspect ({@code SuspectEffect}, never
 * prompting), the turn face up ({@code TurnSourceFaceUpEffect}, never
 * prompting before it records: a copy choice as a permanent turns is asked once it is face up), the shuffle of each player's zones into their library
 * ({@code EachPlayerShufflesZonesIntoLibraryEffect}, never prompting), the card name choice
 * ({@code ChooseCardNameAtResolutionEffect}: it records as its choice is answered), the vote ({@code VoteEffect}: it records as its last
 * vote is cast), the option choice ({@code ChooseOptionEffect}: it records as its last choice is made), the secret numbers ({@code SecretlyChooseNumberEffect}: it resolves again for each and records as they are revealed), the life bid ({@code BidLifeEffect}: it resolves again for each bid and records as the high bid stands), the library search ({@code SearchLibraryEffect}, {@code SearchTargetLibraryEffect}: nothing as it begins,
 * each card as its pick is answered; {@code IntuitionEffect}: as its answer ends it), the put onto the battlefield
 * ({@code PutCardsOntoBattlefieldEffect}: its entry choices come before
 * anything moves and it records as its batch enters), the keyword actions behold, collect evidence and forage
 * ({@code BeholdEffect}, {@code CollectEvidenceEffect}, {@code ForageEffect}: nothing as they begin, the result as
 * the choice is answered or the chosen half is done); deal damage, return a card from a graveyard,
 * remove counters and return to hand only on the paths that
 * don't prompt mid-step. A handler that pauses mid-step by rerunning itself after changes, or by a continuation of its
 * own, is never an earlier step. A damage, discard or sacrifice step records {@link StepOutcome#NONE} as it begins and the
 * engine adds to it as the damage is dealt, the cards discarded and the permanents sacrificed.</p>
 */
public enum StepKind {
    DRAW,
    DISCARD,
    MILL,
    EXILE,
    DESTROY,
    SACRIFICE,
    RETURN,
    CREATE_TOKEN,
    DEAL_DAMAGE,
    GAIN_LIFE,
    LOSE_LIFE,
    PUT_COUNTERS,
    REMOVE_COUNTERS,
    COUNTER_SPELL,
    COPY_SPELL,
    MANIFEST,
    TRANSFORM,
    PUT_INTO_GRAVEYARD,
    SEEK,
    CHOOSE,
    CHOOSE_OPTION,
    CHOOSE_NUMBER,
    NAME,
    CHOOSE_APART,
    REVEAL,
    PAY_MANA,
    PAY_ENERGY,
    PAY_LIFE,
    SHUFFLE_INTO_LIBRARY,
    PUT_INTO_LIBRARY,
    GAIN_CONTROL,
    NOTE,
    VOTE,
    CONJURE,
    TAP,
    GOAD,
    TURN_FACE_UP,
    SUSPECT,
    SEARCH,
    BID,
    ATTACH,
    FLIP,
    CAST,
    BEHOLD,
    COLLECT_EVIDENCE,
    FORAGE,
    ABANDON,
    LOOK
}
