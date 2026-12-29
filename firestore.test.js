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

function baseUserPayload(uid, name = "Alice", provider = "google") {
  const ts = new Date(Date.now() - 1000);
  return {
    uid,
    userId: uid,
    displayName: name,
    name,
    handle: `@${name.toLowerCase()}.box`,
    bio: "",
    authProvider: provider,
    coins: 10000,
    charm: 0,
    winPoints: 0,
    level: 0,
    vipLevel: 0,
    familyName: "",
    receivedGiftCount: 0,
    online: true,
    createdAt: ts,
    updatedAt: ts,
    lastSeen: ts,
  };
}

function baseRoomPayload(roomId, hostId) {
  const ts = new Date(Date.now() - 1000);
  return {
    roomId,
    title: "Live Room",
    hostId,
    hostName: "Alice",
    hostVip: 0,
    roomLevel: 0,
    roomXp: 0,
    category: "Online",
    gameType: "Parties",
    announcement: "Welcome!",
    themeStyle: "NEBULA_STAGE",
    onlineCount: 0,
    pkScoreLeft: 0,
    pkScoreRight: 0,
    pkActive: false,
    tags: ["Music"],
    seats: {},
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any Boxloop collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(baseUserPayload(ALICE_UID)));
  await assertFails(unauth.collection("rooms").doc("RM101").get());
  await assertFails(unauth.collection("games").doc("LUDO1").get());
});

test("User profile starts at level 0 / charm 0 with authProvider & lastSeen", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(baseUserPayload(ALICE_UID, "Alice", "phone")));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(baseUserPayload(BOB_UID, "Bob", "facebook")));

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Live",
      name: "Alice Live",
      photoUrl: "https://example.com/a.png",
      avatarUrl: "https://example.com/a.png",
      updatedAt: new Date(Date.now() - 500),
      lastSeen: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(aliceDb.collection("users").where("charm", ">=", 0).orderBy("charm", "desc").get());
  await assertFails(aliceDb.collection("users").get());

  // Reject hijacking another user's coins or name
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      coins: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Allow cross-user gift charm boost
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).update({
      charm: 500,
      receivedGiftCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Rooms start at level 0 / XP 0 with empty seats and real-time updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("rooms").doc("RM101").set(baseRoomPayload("RM101", ALICE_UID)));
  await assertSucceeds(aliceDb.collection("rooms").where("roomLevel", ">=", 0).get());

  // Bob takes seat 2 and contributes room XP
  await assertSucceeds(
    bobDb.collection("rooms").doc("RM101").update({
      seats: {
        "2": { userId: BOB_UID, name: "Bob", vipLevel: 0, muted: false, locked: false, speaking: true },
      },
      onlineCount: 1,
      roomXp: 500,
      roomLevel: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot hijack room title
  await assertFails(
    bobDb.collection("rooms").doc("RM101").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  const msgTs = new Date(Date.now() - 500);
  await assertSucceeds(
    bobDb.collection("rooms").doc("RM101").collection("messages").doc("m1").set({
      senderId: BOB_UID,
      senderName: "Bob",
      vipLevel: 0,
      text: "Hello!",
      kind: "CHAT",
      createdAt: msgTs,
    })
  );
  await assertFails(
    bobDb.collection("rooms").doc("RM101").collection("messages").doc("m2").set({
      senderId: ALICE_UID,
      senderName: "Alice",
      vipLevel: 0,
      text: "Spoofed!",
      kind: "CHAT",
      createdAt: msgTs,
    })
  );
});

test("Games: create, turn updates, and terminal FINISHED lock", async () => {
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

  await assertFails(
    aliceDb.collection("games").doc("ludo_main").update({
      turnNumber: 3,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});
