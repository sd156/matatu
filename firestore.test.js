const { test, before, after, beforeEach } = require('node:test');
const fs = require('node:fs');
const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds
} = require('@firebase/rules-unit-testing');

const PROJECT_ID = 'gen-lang-client-0644089116';
const RULES = fs.readFileSync('firestore.rules', 'utf8');

let testEnv;

function validRules() {
  return {
    enablePickTwo: true,
    enablePickThree: true,
    allowStacking: true,
    enableSkipCards: true,
    enableWildAce: true,
    enableAceSpadesShield: true,
    enableCutterSeven: true,
    enableJokers: true,
    jokerPower: 'PICK_FIVE',
    cutThreshold: 'CLASSIC',
    enableTableJokes: true
  };
}

function validRoomPayload(hostUid, overrides = {}) {
  return {
    hostUid,
    hostName: 'Host',
    memberUids: [hostUid],
    status: 'WAITING',
    roundNumber: 1,
    roundOver: false,
    turnSeat: 0,
    direction: 1,
    pendingPenalty: 0,
    activeSuit: 'HEARTS',
    topCard: 'FIVE:HEARTS:5_HEARTS',
    cutterCard: 'SEVEN:SPADES:7_SPADES',
    drawPileCount: 38,
    hostCardCount: 7,
    guestCardCount: 7,
    hostLastAction: '',
    guestLastAction: '',
    hostWins: 0,
    guestWins: 0,
    hasDrawnThisTurn: false,
    rules: validRules(),
    createdAt: new Date(Date.now() - 2000),
    updatedAt: new Date(Date.now() - 1000),
    ...overrides
  };
}

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: '127.0.0.1',
      port: 8085,
      rules: RULES
    }
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

test('1. Unauthenticated users are completely denied read and write', async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection('online_rooms').doc('KAMP01').get());
  await assertFails(unauth.collection('online_rooms').doc('KAMP01').set(validRoomPayload('hostA')));
  await assertFails(unauth.collection('online_rooms').where('status', '==', 'WAITING').get());
});

test('2. Host can create WAITING room with valid 6-char code and rules', async () => {
  const host = testEnv.authenticatedContext('hostA').firestore();
  await assertSucceeds(host.collection('online_rooms').doc('KAMP01').set(validRoomPayload('hostA')));
});

test('3. Reject invalid room code, future timestamp, shadow field, or host spoofing', async () => {
  const host = testEnv.authenticatedContext('hostA').firestore();

  // Invalid room code (lowercase / wrong length)
  await assertFails(host.collection('online_rooms').doc('kamp1').set(validRoomPayload('hostA')));

  // Future timestamp
  await assertFails(host.collection('online_rooms').doc('KAMP02').set(
    validRoomPayload('hostA', { createdAt: new Date(Date.now() + 600000) })
  ));

  // Shadow / ghost field
  await assertFails(host.collection('online_rooms').doc('KAMP03').set(
    validRoomPayload('hostA', { isAdmin: true })
  ));

  // Host UID spoof
  await assertFails(host.collection('online_rooms').doc('KAMP04').set(
    validRoomPayload('otherUid')
  ));
});

test('4. Guest can join open WAITING room; third player cannot hijack', async () => {
  const host = testEnv.authenticatedContext('hostA').firestore();
  const guest = testEnv.authenticatedContext('guestB').firestore();
  const intruder = testEnv.authenticatedContext('intruderC').firestore();

  await assertSucceeds(host.collection('online_rooms').doc('ROOM99').set(validRoomPayload('hostA')));

  // Guest joins room
  await assertSucceeds(guest.collection('online_rooms').doc('ROOM99').update({
    guestUid: 'guestB',
    guestName: 'Ssebo',
    memberUids: ['hostA', 'guestB'],
    updatedAt: new Date(Date.now() - 500)
  }));

  // Intruder cannot overwrite guestUid
  await assertFails(intruder.collection('online_rooms').doc('ROOM99').update({
    guestUid: 'intruderC',
    guestName: 'Hacker',
    memberUids: ['hostA', 'intruderC'],
    updatedAt: new Date(Date.now() - 200)
  }));

  // Intruder cannot read a PLAYING room they do not belong to
  await assertSucceeds(host.collection('online_rooms').doc('ROOM99').update({
    status: 'PLAYING',
    updatedAt: new Date(Date.now() - 100)
  }));
  await assertFails(intruder.collection('online_rooms').doc('ROOM99').get());
});

test('5. Private hands & host secret deck are strictly isolated', async () => {
  const host = testEnv.authenticatedContext('hostA').firestore();
  const guest = testEnv.authenticatedContext('guestB').firestore();
  const outsider = testEnv.authenticatedContext('outsiderC').firestore();

  await assertSucceeds(host.collection('online_rooms').doc('DECK01').set(validRoomPayload('hostA')));
  await assertSucceeds(guest.collection('online_rooms').doc('DECK01').update({
    guestUid: 'guestB',
    guestName: 'Kato',
    memberUids: ['hostA', 'guestB'],
    updatedAt: new Date(Date.now() - 500)
  }));

  // Host deals both hands and secret deck
  await assertSucceeds(host.collection('online_rooms').doc('DECK01').collection('private_hands').doc('hostA').set({
    hostUid: 'hostA',
    ownerUid: 'hostA',
    cards: ['ACE:SPADES:A_SPADES'],
    updatedAt: new Date(Date.now() - 400)
  }));
  await assertSucceeds(host.collection('online_rooms').doc('DECK01').collection('private_hands').doc('guestB').set({
    hostUid: 'hostA',
    ownerUid: 'guestB',
    cards: ['TWO:HEARTS:2_HEARTS'],
    updatedAt: new Date(Date.now() - 400)
  }));
  await assertSucceeds(host.collection('online_rooms').doc('DECK01').collection('host_secret').doc('deck').set({
    hostUid: 'hostA',
    drawPile: ['KING:CLUBS:K_CLUBS'],
    discardHistory: ['FIVE:HEARTS:5_HEARTS'],
    updatedAt: new Date(Date.now() - 400)
  }));

  // Guest can read OWN hand
  await assertSucceeds(guest.collection('online_rooms').doc('DECK01').collection('private_hands').doc('guestB').get());

  // Guest CANNOT read HOST hand or list hands or read secret deck
  await assertFails(guest.collection('online_rooms').doc('DECK01').collection('private_hands').doc('hostA').get());
  await assertFails(guest.collection('online_rooms').doc('DECK01').collection('private_hands').get());
  await assertFails(guest.collection('online_rooms').doc('DECK01').collection('host_secret').doc('deck').get());

  // Guest CANNOT tamper with their own hand
  await assertFails(guest.collection('online_rooms').doc('DECK01').collection('private_hands').doc('guestB').update({
    cards: [],
    updatedAt: new Date(Date.now() - 100)
  }));

  // Outsider denied everything
  await assertFails(outsider.collection('online_rooms').doc('DECK01').collection('private_hands').doc('guestB').get());
  await assertFails(outsider.collection('online_rooms').doc('DECK01').collection('host_secret').doc('deck').get());
});

test('5b. Guest can listen to own non-existent private hand before host deals; others cannot', async () => {
  const host = testEnv.authenticatedContext('hostA').firestore();
  const guest = testEnv.authenticatedContext('guestB').firestore();
  const outsider = testEnv.authenticatedContext('outsiderC').firestore();

  await assertSucceeds(host.collection('online_rooms').doc('WAIT01').set(validRoomPayload('hostA')));
  await assertSucceeds(guest.collection('online_rooms').doc('WAIT01').update({
    guestUid: 'guestB',
    guestName: 'Kato',
    memberUids: ['hostA', 'guestB'],
    updatedAt: new Date(Date.now() - 500)
  }));

  // Before host deals, guest can safely get/observe own missing private_hands doc (exists == false, no PERMISSION_DENIED)
  const missingSnap = await assertSucceeds(
    guest.collection('online_rooms').doc('WAIT01').collection('private_hands').doc('guestB').get()
  );
  if (missingSnap.exists) {
    throw new Error('Expected guest hand document to not exist yet');
  }

  // Guest still cannot read host's missing hand; outsider cannot read guest's missing hand
  await assertFails(guest.collection('online_rooms').doc('WAIT01').collection('private_hands').doc('hostA').get());
  await assertFails(outsider.collection('online_rooms').doc('WAIT01').collection('private_hands').doc('guestB').get());
});

test('6. Guest move intents work cleanly and lock after host processes them', async () => {
  const host = testEnv.authenticatedContext('hostA').firestore();
  const guest = testEnv.authenticatedContext('guestB').firestore();
  const outsider = testEnv.authenticatedContext('outsiderC').firestore();

  await assertSucceeds(host.collection('online_rooms').doc('MOVE01').set(validRoomPayload('hostA')));
  await assertSucceeds(guest.collection('online_rooms').doc('MOVE01').update({
    guestUid: 'guestB',
    guestName: 'Namukasa',
    memberUids: ['hostA', 'guestB'],
    updatedAt: new Date(Date.now() - 500)
  }));
  await assertSucceeds(host.collection('online_rooms').doc('MOVE01').update({
    status: 'PLAYING',
    updatedAt: new Date(Date.now() - 400)
  }));

  // Guest submits valid move
  const moveRef = guest.collection('online_rooms').doc('MOVE01').collection('moves').doc('m1');
  await assertSucceeds(moveRef.set({
    hostUid: 'hostA',
    actorUid: 'guestB',
    type: 'PLAY',
    cardId: '2_HEARTS',
    processed: false,
    createdAt: new Date(Date.now() - 300)
  }));

  // Outsider cannot submit moves
  await assertFails(outsider.collection('online_rooms').doc('MOVE01').collection('moves').doc('m2').set({
    hostUid: 'hostA',
    actorUid: 'outsiderC',
    type: 'DRAW',
    processed: false,
    createdAt: new Date(Date.now() - 200)
  }));

  // Host marks move processed
  const hostMoveRef = host.collection('online_rooms').doc('MOVE01').collection('moves').doc('m1');
  await assertSucceeds(hostMoveRef.update({ processed: true }));

  // Re-processing is denied
  await assertFails(hostMoveRef.update({ processed: true }));
});

test('7. Query alignment for waiting rooms & my rooms, plus terminal FINISHED lock', async () => {
  const host = testEnv.authenticatedContext('hostA').firestore();
  const guest = testEnv.authenticatedContext('guestB').firestore();

  await assertSucceeds(host.collection('online_rooms').doc('LIST01').set(validRoomPayload('hostA')));

  // Matching filtered queries succeed
  await assertSucceeds(guest.collection('online_rooms').where('status', '==', 'WAITING').get());
  await assertSucceeds(host.collection('online_rooms').where('memberUids', 'array-contains', 'hostA').get());

  // Unfiltered list fails
  await assertFails(guest.collection('online_rooms').get());

  // Host marks room FINISHED -> subsequent mutations are locked
  await assertSucceeds(host.collection('online_rooms').doc('LIST01').update({
    status: 'FINISHED',
    updatedAt: new Date(Date.now() - 100)
  }));
  await assertFails(host.collection('online_rooms').doc('LIST01').update({
    hostWins: 1,
    updatedAt: new Date(Date.now() - 50)
  }));
});

test('8. Global presence lets signed-in players update and delete only their own presence', async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv.authenticatedContext('alice').firestore();
  const bob = testEnv.authenticatedContext('bob').firestore();

  await assertFails(unauth.collection('global_presence').doc('alice').get());
  await assertSucceeds(alice.collection('global_presence').doc('alice').set({
    uid: 'alice',
    displayName: 'Alice',
    lastSeen: new Date(Date.now() - 500)
  }));
  await assertSucceeds(bob.collection('global_presence').orderBy('lastSeen', 'desc').limit(30).get());

  // Spoofed UID / cross-user edit or delete denied
  await assertFails(bob.collection('global_presence').doc('alice').set({
    uid: 'bob',
    displayName: 'Bob',
    lastSeen: new Date(Date.now() - 200)
  }));
  await assertFails(bob.collection('global_presence').doc('alice').delete());

  // Overlong displayName denied
  await assertFails(alice.collection('global_presence').doc('alice').set({
    uid: 'alice',
    displayName: 'A'.repeat(25),
    lastSeen: new Date(Date.now() - 100)
  }));

  await assertSucceeds(alice.collection('global_presence').doc('alice').delete());
});

test('9. Global lobby chat is signed-in read/append-only with senderUid and length validation', async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv.authenticatedContext('alice').firestore();
  const bob = testEnv.authenticatedContext('bob').firestore();

  await assertFails(unauth.collection('global_lobby_chat').get());
  await assertSucceeds(alice.collection('global_lobby_chat').doc('msg_1').set({
    senderUid: 'alice',
    senderName: 'Alice',
    text: 'Anyone ready for Matatu? Room KMP742!',
    createdAt: new Date(Date.now() - 400)
  }));
  await assertSucceeds(bob.collection('global_lobby_chat').orderBy('createdAt', 'desc').limit(50).get());

  // Sender spoof denied
  await assertFails(bob.collection('global_lobby_chat').doc('msg_2').set({
    senderUid: 'alice',
    senderName: 'Alice',
    text: 'Spoofed message',
    createdAt: new Date(Date.now() - 200)
  }));

  // Overlong message denied (>300 chars)
  await assertFails(bob.collection('global_lobby_chat').doc('msg_3').set({
    senderUid: 'bob',
    senderName: 'Bob',
    text: 'x'.repeat(301),
    createdAt: new Date(Date.now() - 200)
  }));

  // Immutable: update & delete denied
  await assertFails(alice.collection('global_lobby_chat').doc('msg_1').update({ text: 'Edited' }));
  await assertFails(alice.collection('global_lobby_chat').doc('msg_1').delete());
});

test('10. Online room stakeCoins accepts allowed tiers only and locks after creation', async () => {
  const host = testEnv.authenticatedContext('hostA').firestore();

  // Allowed stake tier succeeds
  await assertSucceeds(host.collection('online_rooms').doc('STAK01').set(
    validRoomPayload('hostA', { stakeCoins: 500 })
  ));

  // Invalid / arbitrary / negative stake tiers fail
  await assertFails(host.collection('online_rooms').doc('STAK02').set(
    validRoomPayload('hostA', { stakeCoins: 99999 })
  ));
  await assertFails(host.collection('online_rooms').doc('STAK03').set(
    validRoomPayload('hostA', { stakeCoins: -100 })
  ));

  // Host cannot tamper with stakeCoins after creation
  await assertFails(host.collection('online_rooms').doc('STAK01').update({
    stakeCoins: 2500,
    updatedAt: new Date(Date.now() - 100)
  }));
});

test('11. Room voice_clips & chat messages restrict access to room members and validate payloads', async () => {
  const host = testEnv.authenticatedContext('hostA').firestore();
  const guest = testEnv.authenticatedContext('guestB').firestore();
  const outsider = testEnv.authenticatedContext('outsiderC').firestore();

  await assertSucceeds(host.collection('online_rooms').doc('VOIC01').set(validRoomPayload('hostA')));
  await assertSucceeds(guest.collection('online_rooms').doc('VOIC01').update({
    guestUid: 'guestB',
    guestName: 'Ssebo',
    memberUids: ['hostA', 'guestB'],
    updatedAt: new Date(Date.now() - 500)
  }));

  const clipsCol = host.collection('online_rooms').doc('VOIC01').collection('voice_clips');
  await assertSucceeds(clipsCol.doc('v_1').set({
    kind: 'VOICE',
    senderUid: 'hostA',
    senderName: 'Host',
    memberUids: ['hostA', 'guestB'],
    audioBase64: 'ABCDEFGHIJKLMNOPQRSTUV==',
    durationMs: 2400,
    createdAt: new Date(Date.now() - 300)
  }));

  await assertSucceeds(guest.collection('online_rooms').doc('VOIC01').collection('voice_clips').doc('t_1').set({
    kind: 'TEXT',
    senderUid: 'guestB',
    senderName: 'Ssebo',
    memberUids: ['hostA', 'guestB'],
    text: 'Sawa! Nice cut!',
    createdAt: new Date(Date.now() - 200)
  }));

  // Guest can list conversation scoped to memberUids
  await assertSucceeds(
    guest.collection('online_rooms').doc('VOIC01').collection('voice_clips')
      .where('memberUids', 'array-contains', 'guestB').get()
  );

  // Outsider cannot read or create
  await assertFails(outsider.collection('online_rooms').doc('VOIC01').collection('voice_clips').doc('v_1').get());
  await assertFails(outsider.collection('online_rooms').doc('VOIC01').collection('voice_clips').doc('t_2').set({
    kind: 'TEXT',
    senderUid: 'outsiderC',
    senderName: 'Intruder',
    memberUids: ['hostA', 'outsiderC'],
    text: 'Sneaking in',
    createdAt: new Date(Date.now() - 100)
  }));

  // Oversized audio clip rejected
  await assertFails(clipsCol.doc('v_big').set({
    kind: 'VOICE',
    senderUid: 'hostA',
    senderName: 'Host',
    memberUids: ['hostA', 'guestB'],
    audioBase64: 'A'.repeat(60001),
    durationMs: 14000,
    createdAt: new Date(Date.now() - 100)
  }));

  // Immutable: update & delete denied
  await assertFails(clipsCol.doc('v_1').update({ durationMs: 5000 }));
  await assertFails(clipsCol.doc('v_1').delete());
});
