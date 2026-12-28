import { CastChoiceService, castStepLabel, castVerb, MANA_COST_ALTERNATIVE_ID } from './cast-choice.service';
import { AlternativeCostView, Card, CastPermissionView, MessageType, WebsocketService } from './websocket.service';

function makeService(): { service: CastChoiceService; sent: any[] } {
  const sent: any[] = [];
  const ws = { currentUser: { userId: 'me' }, send: (m: any) => sent.push(m) } as unknown as WebsocketService;
  return { service: new CastChoiceService(ws), sent };
}

function card(overrides: Partial<Card> = {}): Card {
  return {
    id: 'card-1', name: 'Card', manaCost: '{1}{R}', keywords: [], hasAlternateCastingCost: false,
    ...overrides
  } as unknown as Card;
}

function alternativeCost(id: string, label: string, manaCost: string | null = null): AlternativeCostView {
  return {
    id, label, manaCost, lifePayment: 0, sacrificeCount: 0, tapCount: 0, returnCount: 0, exileHandCount: 0,
    exileHandLabel: null, discardsHandCard: false, revealsHandCard: false
  };
}

function plotCard(): Card {
  return card({ keywords: ['PLOT'], hasAlternateCastingCost: true, alternateCostManaCost: '{2}{R}' });
}

describe('CastChoiceService beginning a cast from hand', () => {
  it('begins the cast of a card with one way to cast it, naming only the card', () => {
    const { service, sent } = makeService();
    service.castFromHand(2, card());
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 2 }]);
    expect(service.wayChoice()).toBeNull();
  });

  it('plays a land with the same message, naming only the card', () => {
    const { service, sent } = makeService();
    service.castFromHand(1, card({ type: 'LAND', manaCost: null }));
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 1 }]);
  });

  it('offers a land with morph as a land beside its face-down cast', () => {
    const { service, sent } = makeService();
    service.castFromHand(0, card({
      type: 'LAND', manaCost: null, keywords: ['MORPH'], alternativeCosts: [alternativeCost('printed', 'Morph', '{3}')]
    }));
    const ways = service.wayChoice()!.ways;
    expect(ways.map(way => way.label)).toEqual(['Play it as a land', 'Morph, {3}']);
    service.chooseWay(ways[0]);
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 0 }]);
  });

  it('offers its mana cost beside each alternative cost and begins the cast naming the one chosen', () => {
    const { service, sent } = makeService();
    const evoke = alternativeCost('granted-evoke', 'Evoke', '{U}');
    service.castFromHand(0, card({ alternativeCosts: [evoke], hasAlternateCastingCost: true }));
    expect(sent).toEqual([]);
    const ways = service.wayChoice()!.ways;
    expect(ways.map(way => way.label)).toEqual(['Pay mana {1}{R}', 'Evoke, {U}']);
    service.chooseWay(ways[1]);
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 0, alternativeCostId: 'granted-evoke' }]);
    expect(service.wayChoice()).toBeNull();
  });

  it('begins the cast paying its mana cost when the player picks that way', () => {
    const { service, sent } = makeService();
    service.castFromHand(0, card({ alternativeCosts: [alternativeCost('printed', 'Dash', '{R}')] }));
    service.chooseWay(service.wayChoice()!.ways[0]);
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 0 }]);
  });

  it('asks whether to take a free cast and names the mana cost when it is declined', () => {
    const { service, sent } = makeService();
    service.castFromHand(1, card({ freeCastOffered: true }));
    const ways = service.wayChoice()!.ways;
    expect(ways.map(way => way.label)).toEqual(['Without paying its mana cost', 'Pay its mana cost {1}{R}']);
    service.chooseWay(ways[1]);
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 1, alternativeCostId: MANA_COST_ALTERNATIVE_ID }]);
  });

  it('takes a free cast by naming no cost', () => {
    const { service, sent } = makeService();
    service.castFromHand(1, card({ freeCastOffered: true }));
    service.chooseWay(service.wayChoice()!.ways[0]);
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 1 }]);
  });

  it('asks which of several permanents a free cast uses and names it', () => {
    const { service, sent } = makeService();
    service.castFromHand(1, card({
      freeCastOffered: true,
      freeCastSources: [
        { id: 'free-cast-a', label: 'As Foretold', manaCost: '{0}' },
        { id: 'free-cast-b', label: 'As Foretold', manaCost: '{0}' }
      ]
    }));
    expect(service.wayChoice()!.ways).toHaveLength(3);
    service.chooseWay(service.wayChoice()!.ways[1]);
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 1, alternativeCostId: 'free-cast-b' }]);
  });

  it('offers plotting beside the cast of a card that can be plotted now, sending a plot message', () => {
    const { service, sent } = makeService();
    service.useFromHand(3, plotCard(), { castable: true, foretellable: false, plottable: true });
    const ways = service.wayChoice()!.ways;
    expect(ways.map(way => way.label)).toEqual(['Pay mana {1}{R}', 'Plot {2}{R}']);
    service.chooseWay(ways[1]);
    expect(sent).toEqual([{ type: MessageType.PLOT, cardIndex: 3, fromLibraryTop: false }]);
    expect(service.wayChoice()).toBeNull();
  });

  it('begins the cast of a card with plot when that is chosen', () => {
    const { service, sent } = makeService();
    service.useFromHand(3, plotCard(), { castable: true, foretellable: false, plottable: true });
    service.chooseWay(service.wayChoice()!.ways[0]);
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 3 }]);
  });

  it('plots a card that can only be plotted now without a question', () => {
    const { service, sent } = makeService();
    service.useFromHand(1, plotCard(), { castable: false, foretellable: false, plottable: true });
    expect(service.wayChoice()).toBeNull();
    expect(sent).toEqual([{ type: MessageType.PLOT, cardIndex: 1, fromLibraryTop: false }]);
  });

  it('casts a card with plot that cannot be plotted now without offering it', () => {
    const { service, sent } = makeService();
    service.useFromHand(1, plotCard(), { castable: true, foretellable: false, plottable: false });
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 1 }]);
  });

  it('foretells a card that can only be foretold now without a question', () => {
    const { service, sent } = makeService();
    service.useFromHand(2, card(), { castable: false, foretellable: true, plottable: false });
    expect(service.wayChoice()).toBeNull();
    expect(sent).toEqual([{ type: MessageType.FORETELL, cardIndex: 2 }]);
  });

  it('offers foretelling beside the cast of a card that can be cast and foretold', () => {
    const { service, sent } = makeService();
    service.useFromHand(2, card(), { castable: true, foretellable: true, plottable: false });
    const ways = service.wayChoice()!.ways;
    expect(ways.map(way => way.label)).toEqual(['Pay mana {1}{R}', 'Foretell']);
    service.chooseWay(ways[1]);
    expect(sent).toEqual([{ type: MessageType.FORETELL, cardIndex: 2 }]);
  });

  it('does nothing with a card that has no use now', () => {
    const { service, sent } = makeService();
    service.useFromHand(2, card(), { castable: false, foretellable: false, plottable: false });
    expect(service.wayChoice()).toBeNull();
    expect(sent).toEqual([]);
  });

  it.each(['MORPH', 'DISGUISE'])('begins the face-down cast of a card with %s', keyword => {
    const { service, sent } = makeService();
    service.castFromHand(3, card({ keywords: [keyword], alternativeCosts: [alternativeCost('printed', 'Morph', '{3}')] }));
    service.chooseWay(service.wayChoice()!.ways[1]);
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 3, faceDown: true }]);
  });

  it('casts a land with morph that cannot be played now face down without a question', () => {
    const { service, sent } = makeService();
    service.castFromHand(0, card({
      type: 'LAND', manaCost: null, keywords: ['MORPH'], landOnlyFaceDown: true,
      alternativeCosts: [alternativeCost('printed', 'Morph', '{3}')]
    }));
    expect(service.wayChoice()).toBeNull();
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 0, faceDown: true }]);
  });

  it('plays a land with morph that cannot be cast now without a question', () => {
    const { service, sent } = makeService();
    service.castFromHand(0, card({ type: 'LAND', manaCost: null, keywords: ['MORPH'], alternativeCosts: [] }));
    expect(service.wayChoice()).toBeNull();
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 0 }]);
  });

  it('forces an alternative cost the card view lists no id for', () => {
    const { service, sent } = makeService();
    service.castFromHand(0, card({ hasAlternateCastingCost: true }));
    service.chooseWay(service.wayChoice()!.ways[1]);
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 0, alternateCost: true }]);
  });

  it('casts the card as its Adventure, which has only its mana cost, once that way is chosen', () => {
    const { service, sent } = makeService();
    const adventure = card({ name: 'Stomp', manaCost: '{1}{R}' });
    service.castFromHand(4, card({ name: 'Bonecrusher Giant', manaCost: '{2}{R}', adventure }));
    const ways = service.wayChoice()!.ways;
    expect(ways.map(way => way.label)).toEqual(['Pay mana {2}{R}', 'Cast Stomp (Adventure) {1}{R}']);
    service.chooseWay(ways[1]);
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 4, adventure: true }]);
    expect(service.wayChoice()).toBeNull();
  });

  it('offers the alternative costs of an Adventure once it is chosen', () => {
    const { service, sent } = makeService();
    const adventure = card({ name: 'Stomp', alternativeCosts: [alternativeCost('granted-free', 'Free')] });
    service.castFromHand(4, card({ adventure }));
    service.chooseWay(service.wayChoice()!.ways[1]);
    expect(sent).toEqual([]);
    expect(service.wayChoice()!.cardName).toBe('Stomp');
    service.chooseWay(service.wayChoice()!.ways[1]);
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 4, adventure: true, alternativeCostId: 'granted-free' }]);
  });

  it('names a granted Adventure as the one cast', () => {
    const { service, sent } = makeService();
    service.castFromHand(0, card({ grantedAdventure: card({ name: 'Granted' }) }));
    service.chooseWay(service.wayChoice()!.ways[1]);
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 0, adventure: true, grantedAdventure: true }]);
  });

  it('offers a card with prototype either way and names the one chosen', () => {
    const { service, sent } = makeService();
    const prototyped = card({ manaCost: '{1}{U}{U}' });
    service.castFromHand(2, card({ manaCost: '{7}', prototyped }));
    expect(service.wayChoice()!.ways.map(way => way.label)).toEqual(['Pay mana {7}', 'Cast prototyped {1}{U}{U}']);
    service.chooseWay(service.wayChoice()!.ways[1]);
    service.castFromHand(2, card({ manaCost: '{7}', prototyped }));
    service.chooseWay(service.wayChoice()!.ways[0]);
    expect(sent).toEqual([
      { type: MessageType.BEGIN_CAST, cardIndex: 2, prototyped: true },
      { type: MessageType.BEGIN_CAST, cardIndex: 2, prototyped: false }
    ]);
  });

  it('offers a free cast of a card with prototype either way', () => {
    const { service, sent } = makeService();
    const prototyped = card({ manaCost: '{1}{U}{U}', freeCastOffered: true });
    service.castFromHand(0, card({ manaCost: '{7}', freeCastOffered: true, prototyped }));
    service.chooseWay(service.wayChoice()!.ways[2]);
    expect(sent).toEqual([]);
    service.chooseWay(service.wayChoice()!.ways[0]);
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 0, prototyped: true }]);
  });

  it('sends nothing when the way choice is cancelled', () => {
    const { service, sent } = makeService();
    service.castFromHand(0, card({ freeCastOffered: true }));
    service.cancelWayChoice();
    expect(service.wayChoice()).toBeNull();
    expect(sent).toEqual([]);
  });
});

describe('CastChoiceService beginning a cast from another zone', () => {
  it('offers the permissions of a graveyard card with prototype for each way it is cast', () => {
    const { service, sent } = makeService();
    const permission: CastPermissionView = { id: 'permanent', label: 'Paragon', manaCost: null };
    const prototyped = card({ manaCost: '{1}{U}{U}', castPermissions: [permission] });
    service.castFromGraveyard(3, card({ manaCost: '{7}', prototyped }));
    expect(service.wayChoice()!.ways.map(way => way.label)).toEqual(['Pay mana {7}', 'Prototype: Paragon']);
    service.chooseWay(service.wayChoice()!.ways[1]);
    expect(sent).toEqual([{
      type: MessageType.BEGIN_CAST, cardIndex: 3, flashback: true, prototyped: true, castPermissionId: 'permanent'
    }]);
  });

  it('plays a land from the graveyard', () => {
    const { service, sent } = makeService();
    service.playLandFromGraveyard(6);
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 6, fromGraveyard: true }]);
  });

  it('offers the land play of a graveyard card beside its cast', () => {
    const { service, sent } = makeService();
    service.castFromGraveyard(2, card(), true);
    const ways = service.wayChoice()!.ways;
    expect(ways.map(way => way.label)).toEqual(['Play it as a land', 'Pay mana {1}{R}']);
    service.chooseWay(ways[0]);
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 2, fromGraveyard: true }]);
  });

  it('casts a graveyard card face down naming its permission', () => {
    const { service, sent } = makeService();
    const faceDown: CastPermissionView = { id: 'play', label: 'Agenda', manaCost: '{3}', faceDown: true };
    service.castFromGraveyard(4, card({ castPermissions: [faceDown] }));
    expect(service.wayChoice()).toBeNull();
    expect(sent).toEqual([{
      type: MessageType.BEGIN_CAST, cardIndex: 4, flashback: true, castPermissionId: 'play', faceDown: true
    }]);
  });

  it('casts a graveyard card through its only permission', () => {
    const { service, sent } = makeService();
    service.castFromGraveyard(5, card());
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 5, flashback: true }]);
  });

  it('offers the alternative costs of a graveyard card whose permission has its mana cost paid', () => {
    const { service, sent } = makeService();
    service.castFromGraveyard(5, card({ alternativeCosts: [alternativeCost('printed', 'Evoke', '{2}{U}')] }));
    expect(service.wayChoice()!.ways.map(way => way.label)).toEqual(['Pay mana {1}{R}', 'Evoke, {2}{U}']);
    service.chooseWay(service.wayChoice()!.ways[1]);
    expect(sent).toEqual([{
      type: MessageType.BEGIN_CAST, cardIndex: 5, flashback: true, alternativeCostId: 'printed'
    }]);
  });

  it('asks which of several graveyard permissions a cast uses and names it', () => {
    const { service, sent } = makeService();
    const permissions: CastPermissionView[] = [
      { id: 'flashback', label: 'Flashback', manaCost: '{3}{R}' },
      { id: 'escape', label: 'Escape', manaCost: null }
    ];
    service.castFromGraveyard(1, card({ castPermissions: permissions }));
    expect(service.wayChoice()!.ways.map(way => way.label)).toEqual(['Flashback {3}{R}', 'Escape']);
    service.chooseWay(service.wayChoice()!.ways[1]);
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 1, flashback: true, castPermissionId: 'escape' }]);
  });

  it('names the one graveyard permission listed without asking', () => {
    const { service, sent } = makeService();
    const permissions: CastPermissionView[] = [{ id: 'escape', label: 'Escape', manaCost: null }];
    service.castFromGraveyard(2, card({ castPermissions: permissions }));
    expect(service.wayChoice()).toBeNull();
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 2, flashback: true, castPermissionId: 'escape' }]);
  });

  it('casts an exiled card by its id, as its Adventure when the entry says so', () => {
    const { service, sent } = makeService();
    service.castFromExile(card({ id: 'exiled', castAsAdventure: true }));
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 0, fromExileCardId: 'exiled', adventure: true }]);
  });

  it('casts a card with flashforward from exile for its flashforward cost', () => {
    const { service, sent } = makeService();
    service.castFromExile(card({ id: 'exiled', hasFlashforward: true }));
    expect(sent).toEqual([
      { type: MessageType.BEGIN_CAST, cardIndex: 0, fromExileCardId: 'exiled', alternativeCostId: 'flashforward' }
    ]);
  });

  it('casts a warped card from exile only for its mana cost', () => {
    const { service, sent } = makeService();
    service.castFromExile(card({ id: 'exiled', keywords: ['WARP'], hasAlternateCastingCost: true }));
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 0, fromExileCardId: 'exiled' }]);
  });

  it('casts the top card of the library it names', () => {
    const { service, sent } = makeService();
    service.castFromLibraryTop(card({ libraryOwnerId: 'opp' }));
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 0, fromLibraryTop: true, libraryOwnerId: 'opp' }]);
  });

  it('asks which permission a library-top cast uses when several are listed', () => {
    const { service, sent } = makeService();
    service.castFromLibraryTop(card({ castPermissions: [
      { id: 'a', label: 'Assemble the Players', manaCost: null }, { id: 'b', label: 'The Fourth Doctor', manaCost: null }
    ] }));
    expect(service.wayChoice()!.ways.map(way => way.label)).toEqual(['Assemble the Players', 'The Fourth Doctor']);
    service.chooseWay(service.wayChoice()!.ways[0]);
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 0, fromLibraryTop: true, castPermissionId: 'a' }]);
  });

  it('begins the face-down cast of a library-top card', () => {
    const { service, sent } = makeService();
    service.castFromLibraryTop(card({ keywords: ['MORPH'], alternativeCosts: [alternativeCost('printed', 'Morph', '{3}')] }));
    service.chooseWay(service.wayChoice()!.ways[1]);
    expect(sent).toEqual([{
      type: MessageType.BEGIN_CAST, cardIndex: 0, fromLibraryTop: true, faceDown: true
    }]);
  });

  it('plots a library-top entry listed for plotting without asking a way', () => {
    const { service, sent } = makeService();
    service.castFromLibraryTop(card({ plotFromLibraryTop: true, libraryOwnerId: 'me' }));
    expect(service.wayChoice()).toBeNull();
    expect(sent).toEqual([{
      type: MessageType.PLOT, cardIndex: 0, fromLibraryTop: true
    }]);
  });

  it('offers no plotting beside the cast of a library-top card, whose plotting is an entry of its own', () => {
    const { service, sent } = makeService();
    service.castFromLibraryTop(plotCard());
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 0, fromLibraryTop: true }]);
  });

  it('casts a commander from the command zone by its id', () => {
    const { service, sent } = makeService();
    service.castFromCommandZone(card({ id: 'commander' }));
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 0, commandCardId: 'commander' }]);
  });

  it('casts a card from another player\'s revealed hand naming its owner', () => {
    const { service, sent } = makeService();
    service.castFromOpponentHand(2, 'opp', card());
    expect(sent).toEqual([{ type: MessageType.BEGIN_CAST, cardIndex: 2, handOwnerId: 'opp' }]);
  });
});

describe('CastChoiceService cast in progress', () => {
  it('cancels a cast its prompt says may be cancelled', () => {
    const { service, sent } = makeService();
    service.onPrompt({ card: card(), step: 'TARGETS', cancellable: true });
    expect(service.cancelCast()).toBe(true);
    expect(sent).toEqual([{ type: MessageType.CANCEL_CAST }]);
    expect(service.castInProgress()).toBeNull();
  });

  it('refuses to cancel a cast its prompt says can\'t be cancelled', () => {
    const { service, sent } = makeService();
    service.onPrompt({ card: card(), step: 'GRAVEYARD_TARGETS', cancellable: false });
    expect(service.cancelCast()).toBe(false);
    expect(sent).toEqual([]);
    expect(service.castInProgress()).not.toBeNull();
  });

  it('forgets the cast once its prompt is answered or a prompt asks of no cast', () => {
    const { service } = makeService();
    service.onPrompt({ card: card(), step: 'X', cancellable: true });
    service.onAnswered();
    expect(service.castInProgress()).toBeNull();
    service.onPrompt({ card: card(), step: 'X', cancellable: true });
    service.onPrompt(null);
    expect(service.castInProgress()).toBeNull();
  });

  it('marks the cast card and its payment step', () => {
    const { service } = makeService();
    service.onPrompt({ card: card({ id: 'spell' }), step: 'PAYMENT', cancellable: true });
    expect(service.isCastCard(card({ id: 'spell' }))).toBe(true);
    expect(service.isCastCard(card({ id: 'other' }))).toBe(false);
    expect(service.payingForCast).toBe(true);
  });

  it('says a land card asked for its face is played, and any other card cast', () => {
    const land = card({ type: 'LAND' });
    expect(castVerb({ card: land, step: 'FACE', cancellable: true })).toBe('Playing');
    expect(castVerb({ card: land, step: 'PAYMENT', cancellable: true })).toBe('Casting');
    expect(castVerb({ card: card({ type: 'CREATURE' }), step: 'FACE', cancellable: true })).toBe('Casting');
    expect(castVerb({ card: null, step: 'FACE', cancellable: true })).toBe('Casting');
  });

  it('labels each cast step', () => {
    expect(castStepLabel('PAYMENT')).toBe('activate mana abilities, then pay');
    expect(castStepLabel('TARGETS')).toBe('choose its targets');
    expect(castStepLabel('TARGET_GROUP')).toBe('choose what a target is chosen as');
    expect(castStepLabel('SOMETHING_NEW')).toBe('something new');
  });
});
