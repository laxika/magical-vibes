import assert from 'node:assert/strict';
import { Readable, Writable } from 'node:stream';
import test from 'node:test';
import { createRequestHandler, runStdioServer } from '../server.mjs';

test('MCP handler advertises the card and rulings lookups and returns compact JSON text', async () => {
  const requestedCard = { name: 'Tragic Slip', set: 'dka', collector_number: '76' };
  const calls = [];
  const handler = createRequestHandler({
    getCard: async (...args) => {
      calls.push(args);
      return requestedCard;
    },
  });

  const initialized = await handler({
    method: 'initialize',
    params: { protocolVersion: '2025-06-18' },
  });
  assert.equal(initialized.protocolVersion, '2025-06-18');
  assert.deepEqual(initialized.capabilities, { tools: { listChanged: false } });

  const listed = await handler({ method: 'tools/list' });
  assert.deepEqual(listed.tools.map((tool) => tool.name), ['get_card', 'get_rulings']);

  const result = await handler({
    method: 'tools/call',
    params: {
      name: 'get_card',
      arguments: { set_code: 'DKA', collector_number: '76' },
    },
  });
  assert.equal(result.isError, false);
  assert.deepEqual(JSON.parse(result.content[0].text), requestedCard);
  assert.deepEqual(calls[0], ['DKA', '76']);
});

test('lookups accept the argument shapes a model guesses without the schema', async () => {
  const calls = [];
  const handler = createRequestHandler({
    getCard: async (...args) => {
      calls.push(args);
      return { name: 'Tragic Slip' };
    },
    getRulings: async (...args) => {
      calls.push(args);
      return { name: 'Tragic Slip', rulings: [] };
    },
  });
  const shapes = [
    { setCode: 'DKA', collectorNumber: '76' },
    { set: 'DKA', number: 76 },
    { set: 'DKA', cn: '76' },
    { set_code: 'DKA 76' },
    { set: 'DKA/76' },
    { card: 'DKA #76' },
  ];

  for (const args of shapes) {
    calls.length = 0;
    for (const name of ['get_card', 'get_rulings']) {
      const result = await handler({ method: 'tools/call', params: { name, arguments: args } });
      assert.equal(result.isError, false, `${name} ${JSON.stringify(args)}`);
    }
    assert.deepEqual(
      calls.map(([setCode, collectorNumber]) => [setCode, String(collectorNumber)]),
      [['DKA', '76'], ['DKA', '76']],
      JSON.stringify(args),
    );
  }
});

test('a lookup without a collector number explains the call shape', async () => {
  const handler = createRequestHandler({ getCard: async () => assert.fail('should not look up') });
  const result = await handler({
    method: 'tools/call',
    params: { name: 'get_card', arguments: { set: 'DKA' } },
  });
  assert.equal(result.isError, true);
  assert.match(result.content[0].text, /"set_code": "DKA", "collector_number": "76"/);
});

test('stdio server speaks newline-delimited JSON-RPC without extra stdout output', async () => {
  let stdout = '';
  const input = Readable.from([
    [
      JSON.stringify({
        jsonrpc: '2.0',
        id: 1,
        method: 'initialize',
        params: { protocolVersion: '2025-11-25', capabilities: {}, clientInfo: {} },
      }),
      JSON.stringify({ jsonrpc: '2.0', method: 'notifications/initialized' }),
      JSON.stringify({ jsonrpc: '2.0', id: 2, method: 'tools/list', params: {} }),
    ].join('\n') + '\n',
  ]);
  const output = new Writable({
    write(chunk, _encoding, callback) {
      stdout += chunk.toString();
      callback();
    },
  });

  await runStdioServer({ input, output });
  const messages = stdout
    .trim()
    .split('\n')
    .map((line) => JSON.parse(line));
  assert.deepEqual(messages.map((message) => message.id), [1, 2]);
  assert.equal(messages[1].result.tools[0].name, 'get_card');
});
