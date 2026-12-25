const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function baseUserPayload(uid, name = "Aarav Void") {
  const ts = new Date(Date.now() - 1000);
  return {
    userId: uid,
    name,
    handle: "@aarav.box",
    bio: "Late-night beats",
    coins: 10000,
    charm: 0,
    winPoints: 0,
    level: 1,
    vipLevel: 1,
    familyName: "VOID REIGN",
    receivedGiftCount: 0,
    online: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function baseRoomPayload(roomId, hostId) {
  const ts = new Date(Date.now() - 1000);
  return {
    roomId,
    title: "Midnight Neon Lounge",
    hostId,
    hostName: "Aarav Void",
    hostVip: 8,
    roomLevel: 11,
    category: "Online",
    gameType: "Parties",
    announcement: "Welcome!",
    themeStyle: "NEBULA_STAGE",
    onlineCount: 1,
    pkScoreLeft: 0,
    pkScoreRight: 0,
    pkActive: true,
    tags: ["18+", "PK", "Music"],
    seats: {
      "0": { userId: hostId, name: "Aarav Void", vipLevel: 8, muted: false, locked: false, speaking: true },
    },
    createdAt: ts,
    updatedAt: ts,
  };
}

// 1. Unauthenticated bounds
test("Unauthenticated users cannot read or write any Boxloop collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(baseUserPayload(ALICE_UID)));
  await assertFails(unauth.collection("rooms").doc("ETJ8H").get());
  await assertFails(unauth.collection("games").doc("LUDO1").get());
});

// 2. User profiles, owner updates, cross-user gift charm boosts, and shadow-field rejection
test("User profile create/update/list & gift charm boost bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(baseUserPayload(ALICE_UID, "Alice")));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(baseUserPayload(BOB_UID, "Bob")));

  // Owner updates own profile and avatarUrl
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      name: "Alice Neon",
      avatarUrl: "https://example.com/a.png",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Live ranking query across users succeeds when signed in and aligned with rule predicate
  await assertSucceeds(aliceDb.collection("users").where("charm", ">=", 0).orderBy("charm", "desc").get());
  await assertFails(aliceDb.collection("users").get());

  // Bob CANNOT hijack Alice's name or coins
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      coins: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      name: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob CAN boost Alice's charm & receivedGiftCount when sending a gift
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).update({
      charm: 12000,
      receivedGiftCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost/shadow field (e.g. role)
  await assertFails(
    aliceDb.collection("users").doc("evil_id").set({
      ...baseUserPayload("evil_id"),
      role: "admin",
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

// 3. Rooms, seating updates, background URL updates, messages, and giftEvents
test("Rooms: create, host settings, participant seat toggle, chat messages, gift events", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("rooms").doc("ETJ8H").set(baseRoomPayload("ETJ8H", ALICE_UID)));

  // Host updates custom background URL & title
  await assertSucceeds(
    aliceDb.collection("rooms").doc("ETJ8H").update({
      title: "Midnight Lounge V2",
      backgroundUrl: "https://example.com/bg.jpg",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob (participant) can join/update seats and PK score
  await assertSucceeds(
    bobDb.collection("rooms").doc("ETJ8H").update({
      seats: {
        "0": { userId: ALICE_UID, name: "Aarav Void", vipLevel: 8, muted: false, locked: false, speaking: true },
        "2": { userId: BOB_UID, name: "Bob", vipLevel: 5, muted: false, locked: false, speaking: true },
      },
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob CANNOT change host's title or backgroundUrl
  await assertFails(
    bobDb.collection("rooms").doc("ETJ8H").update({
      title: "Hijacked Room",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Room messages: append-only, senderId must match auth UID
  const msgTs = new Date(Date.now() - 500);
  await assertSucceeds(
    bobDb.collection("rooms").doc("ETJ8H").collection("messages").doc("m1").set({
      senderId: BOB_UID,
      senderName: "Bob",
      vipLevel: 5,
      text: "Hello Boxloop!",
      kind: "CHAT",
      createdAt: msgTs,
    })
  );
  await assertFails(
    bobDb.collection("rooms").doc("ETJ8H").collection("messages").doc("m2").set({
      senderId: ALICE_UID,
      senderName: "Alice",
      vipLevel: 8,
      text: "Spoofed!",
      kind: "CHAT",
      createdAt: msgTs,
    })
  );
  await assertFails(bobDb.collection("rooms").doc("ETJ8H").collection("messages").doc("m1").delete());

  // Gift events: append-only, senderId must match auth UID
  await assertSucceeds(
    bobDb.collection("rooms").doc("ETJ8H").collection("giftEvents").doc("g1").set({
      senderId: BOB_UID,
      senderName: "Bob",
      recipientId: ALICE_UID,
      recipientName: "Alice",
      giftId: "g_frost",
      giftName: "Frost Potion",
      giftEmoji: "🧪",
      price: 10000,
      charmBoost: 12000,
      quantity: 1,
      selfGift: false,
      createdAt: msgTs,
    })
  );
});

// 4. Multiplayer game room state sync + terminal FINISHED lock
test("Games: create, turn updates, and terminal state lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("games").doc("ludo_main").set({
      gameId: "ludo_main",
      gameType: "LUDO",
      status: "PLAYING",
      turnUid: ALICE_UID,
      turnNumber: 1,
      lastDiceRoll: 4,
      playerUids: [ALICE_UID],
      playerNames: { [ALICE_UID]: "Alice" },
      scores: { [ALICE_UID]: 4 },
      lastAction: "Alice rolled a 4",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob joins & finishes game
  await assertSucceeds(
    bobDb.collection("games").doc("ludo_main").update({
      status: "FINISHED",
      turnUid: BOB_UID,
      turnNumber: 2,
      lastDiceRoll: 6,
      playerUids: [ALICE_UID, BOB_UID],
      playerNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      scores: { [ALICE_UID]: 4, [BOB_UID]: 12 },
      lastAction: "Bob won!",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal FINISHED lock prevents any further updates
  await assertFails(
    aliceDb.collection("games").doc("ludo_main").update({
      turnNumber: 3,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});
