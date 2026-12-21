const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const HOST_UID = "host_alice_123";
const GUEST_UID = "guest_bob_456";
const STRANGER_UID = "stranger_eve_789";
const ROOM_CODE = "K7M9QX";
const START_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";
const AFTER_E4_FEN = "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function baseCreatePayload(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    hostId: HOST_UID,
    hostName: "Alice",
    whitePlayerId: HOST_UID,
    hostSide: "WHITE",
    timeControl: "RAPID_10_0",
    publicRoom: true,
    participantIds: [HOST_UID],
    status: "WAITING",
    endReason: "NONE",
    fen: START_FEN,
    movesUci: "",
    lastMoveUci: "",
    turn: "WHITE",
    moveCount: 0,
    whiteTimeMillis: 600000,
    blackTimeMillis: 600000,
    drawOfferBy: "",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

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

test("Unauthenticated users cannot read or write online matches", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("online_matches").doc(ROOM_CODE).get());
  await assertFails(unauthDb.collection("online_matches").get());
  await assertFails(unauthDb.collection("online_matches").doc(ROOM_CODE).set(baseCreatePayload()));
});

test("Host creates valid WAITING room; rejects spoofed hostId, bad code, ghost field, future timestamp", async () => {
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();

  await assertSucceeds(hostDb.collection("online_matches").doc(ROOM_CODE).set(baseCreatePayload()));
  await assertFails(hostDb.collection("online_matches").doc("abc123").set(baseCreatePayload()));
  await assertFails(hostDb.collection("online_matches").doc("ROOM02").set(baseCreatePayload({ hostId: STRANGER_UID })));
  await assertFails(hostDb.collection("online_matches").doc("ROOM03").set(baseCreatePayload({ isVerified: true })));
  await assertFails(
    hostDb.collection("online_matches").doc("ROOM04").set(baseCreatePayload({ createdAt: new Date(Date.now() + 60000) }))
  );
  await assertFails(hostDb.collection("online_matches").doc("ROOM05").set(baseCreatePayload({ roomCode: "ROOM05" })));
});

test("Scoped list queries succeed for owner and public lobby; unfiltered list fails", async () => {
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const guestDb = testEnv.authenticatedContext(GUEST_UID).firestore();

  await assertSucceeds(hostDb.collection("online_matches").doc(ROOM_CODE).set(baseCreatePayload({ publicRoom: true })));
  await assertSucceeds(hostDb.collection("online_matches").doc("PRIV01").set(baseCreatePayload({ publicRoom: false })));

  await assertSucceeds(
    hostDb.collection("online_matches").where("participantIds", "array-contains", HOST_UID).get()
  );
  await assertSucceeds(
    guestDb.collection("online_matches").where("status", "==", "WAITING").where("publicRoom", "==", true).get()
  );
  await assertFails(guestDb.collection("online_matches").get());
  await assertFails(
    guestDb.collection("online_matches").where("status", "==", "WAITING").where("publicRoom", "==", false).get()
  );
});

test("Guest joins room, players alternate turns, draw offer/accept works, stranger blocked", async () => {
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const guestDb = testEnv.authenticatedContext(GUEST_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();

  await assertSucceeds(hostDb.collection("online_matches").doc(ROOM_CODE).set(baseCreatePayload({ publicRoom: false })));

  // Host cannot join own room
  await assertFails(
    hostDb.collection("online_matches").doc(ROOM_CODE).update({
      guestId: HOST_UID,
      guestName: "Alice",
      blackPlayerId: HOST_UID,
      participantIds: [HOST_UID, HOST_UID],
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Guest joins
  await assertSucceeds(
    guestDb.collection("online_matches").doc(ROOM_CODE).update({
      guestId: GUEST_UID,
      guestName: "Bob",
      whitePlayerId: HOST_UID,
      blackPlayerId: GUEST_UID,
      participantIds: [HOST_UID, GUEST_UID],
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Stranger blocked
  await assertFails(strangerDb.collection("online_matches").doc(ROOM_CODE).get());

  // Black cannot move on White's turn
  await assertFails(
    guestDb.collection("online_matches").doc(ROOM_CODE).update({
      fen: AFTER_E4_FEN,
      movesUci: "e2e4",
      lastMoveUci: "e2e4",
      turn: "BLACK",
      moveCount: 1,
      whiteTimeMillis: 595000,
      blackTimeMillis: 600000,
      status: "ACTIVE",
      endReason: "NONE",
      drawOfferBy: "",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // White plays e2e4
  await assertSucceeds(
    hostDb.collection("online_matches").doc(ROOM_CODE).update({
      fen: AFTER_E4_FEN,
      movesUci: "e2e4",
      lastMoveUci: "e2e4",
      turn: "BLACK",
      moveCount: 1,
      whiteTimeMillis: 595000,
      blackTimeMillis: 600000,
      status: "ACTIVE",
      endReason: "NONE",
      drawOfferBy: "",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cannot mutate hostId
  await assertFails(
    guestDb.collection("online_matches").doc(ROOM_CODE).update({
      hostId: GUEST_UID,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Host offers draw; cannot accept own offer; guest accepts draw
  await assertSucceeds(
    hostDb.collection("online_matches").doc(ROOM_CODE).update({
      drawOfferBy: HOST_UID,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    hostDb.collection("online_matches").doc(ROOM_CODE).update({
      drawOfferBy: "",
      status: "DRAW",
      endReason: "AGREED_DRAW",
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertSucceeds(
    guestDb.collection("online_matches").doc(ROOM_CODE).update({
      drawOfferBy: "",
      status: "DRAW",
      endReason: "AGREED_DRAW",
      updatedAt: new Date(Date.now() - 250),
    })
  );

  // Terminal state permanently locked
  await assertFails(
    guestDb.collection("online_matches").doc(ROOM_CODE).update({
      drawOfferBy: GUEST_UID,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Resign and timeout claim enforce participant role and terminal lock", async () => {
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const guestDb = testEnv.authenticatedContext(GUEST_UID).firestore();

  await assertSucceeds(hostDb.collection("online_matches").doc(ROOM_CODE).set(baseCreatePayload()));
  await assertSucceeds(
    guestDb.collection("online_matches").doc(ROOM_CODE).update({
      guestId: GUEST_UID,
      guestName: "Bob",
      whitePlayerId: HOST_UID,
      blackPlayerId: GUEST_UID,
      participantIds: [HOST_UID, GUEST_UID],
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // White cannot claim timeout on own turn
  await assertFails(
    hostDb.collection("online_matches").doc(ROOM_CODE).update({
      status: "WHITE_WINS",
      endReason: "TIMEOUT",
      blackTimeMillis: 0,
      drawOfferBy: "",
      updatedAt: new Date(Date.now() - 600),
    })
  );

  // White resigns -> BLACK_WINS
  await assertSucceeds(
    hostDb.collection("online_matches").doc(ROOM_CODE).update({
      status: "BLACK_WINS",
      endReason: "RESIGNATION",
      drawOfferBy: "",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    guestDb.collection("online_matches").doc(ROOM_CODE).update({
      status: "WHITE_WINS",
      endReason: "RESIGNATION",
      drawOfferBy: "",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Host can cancel and delete WAITING room; guest cannot", async () => {
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const guestDb = testEnv.authenticatedContext(GUEST_UID).firestore();

  await assertSucceeds(hostDb.collection("online_matches").doc(ROOM_CODE).set(baseCreatePayload()));
  await assertFails(guestDb.collection("online_matches").doc(ROOM_CODE).delete());
  await assertSucceeds(
    hostDb.collection("online_matches").doc(ROOM_CODE).update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(hostDb.collection("online_matches").doc(ROOM_CODE).delete());
});
